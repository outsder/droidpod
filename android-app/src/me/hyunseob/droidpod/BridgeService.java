package me.hyunseob.droidpod;

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.net.ConnectivityManager;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.Log;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;

public class BridgeService extends Service {
    private static final String TAG = "DroidPod";
    public static final String PACKAGE = "me.hyunseob.droidpod";
    /** Restart tsfunnel even when hostname and auth key are unchanged (the UI's explicit restart). */
    public static final String EXTRA_FORCE_RESTART = "force_restart";
    public static final String CHANNEL_ID = "droidpod_channel";
    public static final String ALERT_CHANNEL_ID = "droidpod_alerts";
    private static final int ALERT_NOTIFICATION_ID = 2;
    static final int LOCAL_RPC_PORT = 18787;
    /** tsfunnel's loopback control API (connected clients, revoke, pause). */
    static final int LOCAL_CONTROL_PORT = 18788;
    private static String pausedStatus() {
        return Lang.t("已暂停。恢复之前远程访问关闭。");
    }

    // What the activity and the accessibility service read about this service
    // lives in BridgeState, as one value that is replaced as a whole.

    /** Tracks the last posted alert key so we don't re-buzz the user for the same condition. */
    private static volatile String lastAlertKey = "";
    /** True once a connection-lost alert has fired, so recovery can be announced once. */
    private static volatile boolean connectionLostAlerted = false;
    private static volatile BridgeService instance;
    /**
     * Shared by this process and the tsfunnel child it launches, and new on
     * every app start. It keys both directions of the loopback link and is
     * never sent over it: see {@link LocalLink}.
     */
    static final String localSecret = randomHex(24);
    static final LocalLink localLink = new LocalLink(localSecret);

    volatile boolean running = false;
    private volatile ServerSocket rpcServer;
    private final ExecutorService rpcPool = Executors.newCachedThreadPool();
    final ScheduledExecutorService monitorScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "droidpod-monitor");
        t.setDaemon(true);
        return t;
    });
    private BroadcastReceiver powerReceiver;
    /** Launches tsfunnel, reads what it prints and tells it when the network changes. */
    final TsSupervisor supervisor = new TsSupervisor(this);
    /** Runs what tsfunnel asks for over the local RPC link. */
    final RpcDispatcher rpc = new RpcDispatcher(this);

    /** Longest a single RPC may run. tsfunnel's HTTP timeout is this plus 5 seconds. */
    private static final long MAX_BUDGET_MS = 15000;

    /** Starts the service if needed. Safe to call repeatedly; a running bridge is left untouched. */
    public static void ensureStarted(Context ctx) {
        start(ctx, null, null);
    }

    public static void start(Context ctx, String hostname, String authKey) {
        Intent svc = new Intent(ctx, BridgeService.class);
        if (hostname != null && !hostname.isEmpty()) svc.putExtra(Prefs.KEY_HOSTNAME, hostname);
        if (authKey != null && !authKey.isEmpty()) svc.putExtra(Prefs.KEY_AUTHKEY, authKey);
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                ctx.startForegroundService(svc);
            } else {
                ctx.startService(svc);
            }
        } catch (RuntimeException e) {
            // Background-start restrictions; the next foreground entry point retries.
            Log.w(TAG, "Could not start BridgeService: " + e);
        }
    }

    /**
     * Switches between Public Funnel and Tailnet Only. The preference is read
     * on every launch of tsfunnel, so the restart is what applies it.
     */
    public static void setNetworkMode(Context ctx, String mode) {
        Context app = ctx.getApplicationContext();
        String want = Prefs.MODE_TAILNET.equals(mode) ? Prefs.MODE_TAILNET : Prefs.MODE_FUNNEL;
        if (want.equals(Prefs.networkMode(app))) return;
        app.getSharedPreferences(Prefs.PREFS, MODE_PRIVATE).edit().putString(Prefs.KEY_NETWORK_MODE, want).commit();
        Log.i(TAG, "network_mode=" + want);
        BridgeService svc = instance;
        if (svc != null) {
            BridgeState.update(bs -> bs.funnelReady = false);
            svc.updateStatus(Prefs.MODE_TAILNET.equals(want) ? Lang.t("正在切换到仅 Tailnet…") : Lang.t("正在切换到 Public Funnel…"));
            svc.supervisor.restartTsProcess();
        } else {
            ensureStarted(app);
        }
    }

    /**
     * Flips the kill switch. The preference is the source of truth: it gates
     * the local RPC at once, is pushed to the running tsfunnel, and is handed
     * to every tsfunnel started later.
     */
    public static void setPaused(Context ctx, boolean paused) {
        Context app = ctx.getApplicationContext();
        app.getSharedPreferences(Prefs.PREFS, MODE_PRIVATE).edit().putBoolean(Prefs.KEY_PAUSED, paused).commit();
        Log.i(TAG, "paused=" + paused);
        if (paused) PhoneAccessibilityService.hideOverlayNow();
        BridgeService svc = instance;
        if (svc != null) svc.postStatus();
        ControlClient.controlPool.execute(() -> ControlClient.syncControl(app));
    }

    /** Whole days remaining before the Tailscale node key expires, or -1 if expiry is disabled. */
    public static int daysUntilKeyExpiry() {
        return Alerts.daysUntilKeyExpiry(BridgeState.get().tsKeyExpiryAt, System.currentTimeMillis() / 1000L);
    }

    /** Clears the background-kill notice after the user acknowledges it in the UI. */
    public static void dismissBackgroundKillNotice(Context ctx) {
        BridgeState.update(bs -> bs.recentBackgroundKillNotice = "");
        refreshAlertNotification(ctx);
    }

    /**
     * Reads Android's current Battery Saver and Data Saver flags. They are
     * reported in phone_status for reference only: a foreground service is
     * exempt from Data Saver, and the battery optimization exemption also keeps
     * Battery Saver's network restriction off DroidPod (verified on device), so
     * neither one raises an alert. A missing battery exemption has its own.
     */
    public static void refreshPowerAndDataState(Context ctx) {
        if (ctx == null) return;
        try {
            PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
            boolean saving = pm != null && pm.isPowerSaveMode();
            BridgeState.update(bs -> bs.powerSaveMode = saving);
        } catch (Exception ignored) {
        }
        try {
            ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
            boolean restricted = cm != null
                    && cm.getRestrictBackgroundStatus() == ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED;
            BridgeState.update(bs -> bs.backgroundDataRestricted = restricted);
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        Lang.init(Prefs.language(this));
        createChannel();
        Notification notif = buildNotification(Lang.t("DroidPod 正在启动…"));
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, notif);
        }
        running = true;
        BridgeState.update(bs -> bs.serviceRunning = true);
        instance = this;
        Prefs.getPairingCode(this);
        Prefs.webhookUrl(this);
        refreshPowerAndDataState(this);
        checkRecentBackgroundKill();
        if (Prefs.isPaused(this)) postStatus();
        supervisor.registerNetworkCallback();
        registerPowerReceivers();
        startLocalRpcServer();
        supervisor.startTsFunnelSupervisor();
        // Periodically sync Tailscale health & battery/data restrictions in the
        // background so alerts surface even when the user hasn't opened the app.
        monitorScheduler.scheduleWithFixedDelay(() -> {
            if (!running) return;
            ControlClient.syncControl(getApplicationContext());
            checkConnectionHealth();
        }, 1, 1, TimeUnit.MINUTES);
        ScheduledTasks.rescheduleAll(this);
        refreshAlertNotification(this);
    }

    private void registerPowerReceivers() {
        try {
            powerReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    refreshPowerAndDataState(context);
                    refreshAlertNotification(context);
                }
            };
            IntentFilter filter = new IntentFilter();
            filter.addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED);
            filter.addAction(ConnectivityManager.ACTION_RESTRICT_BACKGROUND_CHANGED);
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(powerReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(powerReceiver, filter);
            }
        } catch (Exception e) {
            Log.w(TAG, "Could not register power receiver: " + e);
            powerReceiver = null;
        }
    }

    /**
     * Checks Android's process exit history (API 30+) to detect when the OS or
     * OEM battery manager killed DroidPod in the background.
     */
    private void checkRecentBackgroundKill() {
        if (Build.VERSION.SDK_INT < 30) return;
        try {
            ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
            if (am == null) return;
            List<ApplicationExitInfo> exits = am.getHistoricalProcessExitReasons(getPackageName(), 0, 5);
            if (exits == null || exits.isEmpty()) return;
            ApplicationExitInfo latest = exits.get(0);
            long ts = latest.getTimestamp();
            SharedPreferences sp = getSharedPreferences(Prefs.PREFS, MODE_PRIVATE);
            long seen = sp.getLong(Prefs.KEY_LAST_EXIT_TS, 0L);
            if (ts <= seen) return;
            sp.edit().putLong(Prefs.KEY_LAST_EXIT_TS, ts).apply();
            // Do not warn before the user has finished initial setup once.
            if (!sp.getBoolean(Prefs.KEY_SETUP_COMPLETED, false)) return;

            int reason = latest.getReason();
            if (reason == ApplicationExitInfo.REASON_LOW_MEMORY) {
                BridgeState.update(bs -> bs.recentBackgroundKillNotice = Lang.t("内存不足，系统停掉了 DroidPod。请把电池用量保持为「不限制」。"));
            } else if (reason == ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE
                    || reason == ApplicationExitInfo.REASON_FREEZER
                    || reason == ApplicationExitInfo.REASON_OTHER) {
                BridgeState.update(bs -> bs.recentBackgroundKillNotice = Lang.t("系统之前在后台停掉了 DroidPod。检查电池和自启动设置。"));
            }
        } catch (Exception e) {
            Log.w(TAG, "checkRecentBackgroundKill failed: " + e.getClass().getSimpleName());
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            SharedPreferences sp = getSharedPreferences(Prefs.PREFS, MODE_PRIVATE);
            boolean changed = intent.getBooleanExtra(EXTRA_FORCE_RESTART, false);
            if (intent.hasExtra(Prefs.KEY_HOSTNAME)) {
                String h = intent.getStringExtra(Prefs.KEY_HOSTNAME);
                if (h != null && !h.trim().isEmpty() && !h.trim().equals(sp.getString(Prefs.KEY_HOSTNAME, Prefs.DEFAULT_HOSTNAME))) {
                    sp.edit().putString(Prefs.KEY_HOSTNAME, h.trim()).apply();
                    changed = true;
                }
            }
            if (intent.hasExtra(Prefs.KEY_AUTHKEY)) {
                String k = intent.getStringExtra(Prefs.KEY_AUTHKEY);
                if (k != null && !k.trim().isEmpty() && !k.trim().equals(sp.getString(Prefs.KEY_AUTHKEY, ""))) {
                    sp.edit().putString(Prefs.KEY_AUTHKEY, k.trim()).apply();
                    changed = true;
                }
            }
            if (changed) {
                BridgeState.update(bs -> bs.mcpUrl = "");
                supervisor.restartTsProcess();
            }
        }
        return START_STICKY;
    }

    /**
     * Keeps the RPC server up for the life of the service. Another app can
     * hold the port, by accident or to pose as this server, so a failed bind
     * is retried until the port is free again; tsfunnel sends nothing to a
     * listener that cannot prove it holds this launch's secret.
     */
    private void startLocalRpcServer() {
        Thread t = new Thread(() -> {
            boolean reported = false;
            while (running) {
                try (ServerSocket server = new ServerSocket(LOCAL_RPC_PORT, 16, InetAddress.getByName("127.0.0.1"))) {
                    rpcServer = server;
                    reported = false;
                    Log.i(TAG, "Local RPC server listening on 127.0.0.1:" + LOCAL_RPC_PORT);
                    while (running) {
                        Socket sock = server.accept();
                        try {
                            rpcPool.execute(() -> handleLocalHttp(sock));
                        } catch (RuntimeException e) {
                            try {
                                sock.close();
                            } catch (IOException ignored) {
                            }
                        }
                    }
                } catch (Exception e) {
                    if (!running) break;
                    if (!reported) {
                        reported = true;
                        Log.e(TAG, "Local RPC server cannot listen on 127.0.0.1:" + LOCAL_RPC_PORT
                                + " (is another app using the port?); retrying", e);
                    }
                    sleepMs(2000);
                }
            }
        }, "droidpod-rpc");
        t.setDaemon(true);
        t.start();
    }

    private void handleLocalHttp(Socket sock) {
        try {
            sock.setSoTimeout(15000);
            localLink.serve(sock, (method, path, body) -> {
                if (!"POST".equals(method) || !"/rpc".equals(path)) {
                    return new LocalLink.Answer(404, "{\"ok\":false,\"error\":\"not_found\"}".getBytes(StandardCharsets.UTF_8));
                }
                JSONObject resp = new JSONObject();
                try {
                    JSONObject req = new JSONObject(new String(body, StandardCharsets.UTF_8));
                    String action = req.optString("action", "");
                    JSONObject params = req.optJSONObject("params");
                    if (params == null) params = new JSONObject();
                    long budget = Math.max(1000, Math.min(req.optLong("deadline_ms", MAX_BUDGET_MS), MAX_BUDGET_MS));
                    String callerName = req.optString("caller_name", "");
                    // Set here on every request, so a client cannot name another one in its arguments.
                    params.put(RpcDispatcher.PARAM_CALLER_ID, req.optString("caller_id", ""));
                    long leaseTtlMs = Math.max(0L, req.optLong("lease_ttl_ms", 0L));
                    JSONObject result = rpc.dispatch(action, params, SystemClock.uptimeMillis() + budget, callerName, leaseTtlMs);
                    resp.put("ok", true);
                    resp.put("result", result);
                } catch (Exception e) {
                    resp.put("ok", false);
                    resp.put("error_code", "bad_request");
                    resp.put("error", e.getMessage() != null ? e.getMessage() : e.toString());
                }
                return new LocalLink.Answer(200, resp.toString().getBytes(StandardCharsets.UTF_8));
            });
        } catch (Exception e) {
            // The class name only: the message could quote the request.
            Log.e(TAG, "handleLocalHttp error: " + e.getClass().getSimpleName());
            try {
                sock.close();
            } catch (IOException ignored) {
            }
        }
    }

    /**
     * Applies one of tsfunnel's events: {@link TsEvents} says what it does to
     * the state, and the status and the alert follow from that.
     */
    void handleTsEvent(String event) {
        boolean tailnetOnly = Prefs.MODE_TAILNET.equals(Prefs.networkMode(this));
        long elapsedNow = SystemClock.elapsedRealtime();
        TsEvents.Outcome[] out = new TsEvents.Outcome[1];
        BridgeState.update(bs -> out[0] = TsEvents.apply(bs, event, tailnetOnly, elapsedNow));
        if (out[0].status != null) updateStatus(out[0].status);
        if (out[0].refreshAlert) refreshAlertNotification(this);
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "DroidPod", NotificationManager.IMPORTANCE_LOW);
            nm.createNotificationChannel(ch);
            NotificationChannel alerts = new NotificationChannel(
                    ALERT_CHANNEL_ID, Lang.t("DroidPod 提醒"), NotificationManager.IMPORTANCE_DEFAULT);
            alerts.setDescription(Lang.t("连接、电池限制和 Tailscale 密钥过期提醒"));
            nm.createNotificationChannel(alerts);
        }
    }

    private static PendingIntent launchMainIntent(Context ctx) {
        Intent open = new Intent(ctx, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(ctx, 0, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private Notification buildNotification(String text) {
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        return b.setContentTitle("DroidPod")
                .setContentText(text)
                .setSmallIcon(R.drawable.ic_stat_droidpod)
                .setContentIntent(launchMainIntent(this))
                .setOngoing(true)
                .build();
    }

    /**
     * Tracks sustained connectivity loss (Tailscale offline, or Funnel not
     * ready with no login pending) so Alerts can warn after 5 minutes, and
     * announces recovery once. Transient startup states do not count: setup
     * must be done and the service unpaused.
     */
    private void checkConnectionHealth() {
        try {
            SharedPreferences sp = getSharedPreferences(Prefs.PREFS, MODE_PRIVATE);
            boolean setupDone = sp.getBoolean(Prefs.KEY_SETUP_COMPLETED, false);
            BridgeState st = BridgeState.get();
            boolean lost = setupDone && !Prefs.isPaused(this)
                    && (!st.tsOnline || (!st.funnelReady && st.authUrl.isEmpty() && !st.tsKeyExpired));
            long now = SystemClock.elapsedRealtime();
            if (lost) {
                if (st.connectionLostSinceElapsed == 0L) {
                    BridgeState.update(bs -> bs.connectionLostSinceElapsed = now);
                } else if (now - st.connectionLostSinceElapsed >= 5L * 60L * 1000L) {
                    connectionLostAlerted = true;
                }
            } else if (st.connectionLostSinceElapsed != 0L) {
                BridgeState.update(bs -> bs.connectionLostSinceElapsed = 0L);
                if (connectionLostAlerted) {
                    connectionLostAlerted = false;
                    postHeadsUp(this, 3, Lang.t("连接已恢复"), Lang.t("DroidPod 已重新上线。"));
                }
            }
            refreshAlertNotification(this);
        } catch (Exception e) {
            Log.w(TAG, "checkConnectionHealth failed: " + e.getClass().getSimpleName());
        }
    }

    /** One-off heads-up notification on the alerts channel (recovery, scheduled tasks). */
    static void postHeadsUp(Context ctx, int id, String title, String body) {
        try {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(ctx, ALERT_CHANNEL_ID)
                    : new Notification.Builder(ctx);
            nm.notify(id, b.setContentTitle(title)
                    .setContentText(body)
                    .setStyle(new Notification.BigTextStyle().bigText(body))
                    .setSmallIcon(R.drawable.ic_stat_droidpod)
                    .setContentIntent(launchMainIntent(ctx))
                    .setAutoCancel(true)
                    .build());
        } catch (Exception e) {
            Log.w(TAG, "postHeadsUp failed: " + e.getClass().getSimpleName());
        }
    }

    /**
     * Posts or clears a heads-up alert notification when a condition can cut
     * off DroidPod while the app is not open on screen.
     */
    public static void refreshAlertNotification(Context ctx) {
        if (ctx == null) return;
        try {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;

            SharedPreferences sp = ctx.getSharedPreferences(Prefs.PREFS, MODE_PRIVATE);
            boolean setupDone = sp.getBoolean(Prefs.KEY_SETUP_COMPLETED, false);
            PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
            boolean batteryOk = pm != null && pm.isIgnoringBatteryOptimizations(ctx.getPackageName());

            BridgeState st = BridgeState.get();
            long offlineForMs = st.connectionLostSinceElapsed == 0L ? 0L
                    : Math.max(0L, SystemClock.elapsedRealtime() - st.connectionLostSinceElapsed);
            Alerts.Alert alert = Alerts.pick(st, setupDone, batteryOk, System.currentTimeMillis() / 1000L,
                    PhoneAccessibilityService.instance != null,
                    NotificationBridgeService.instance != null, offlineForMs);
            if (alert == null) {
                if (!lastAlertKey.isEmpty()) {
                    lastAlertKey = "";
                    nm.cancel(ALERT_NOTIFICATION_ID);
                }
                return;
            }
            if (alert.key.equals(lastAlertKey)) return;
            lastAlertKey = alert.key;

            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(ctx, ALERT_CHANNEL_ID)
                    : new Notification.Builder(ctx);
            Notification notification = b.setContentTitle(alert.title)
                    .setContentText(alert.body)
                    .setStyle(new Notification.BigTextStyle().bigText(alert.body))
                    .setSmallIcon(R.drawable.ic_stat_droidpod)
                    .setContentIntent(launchMainIntent(ctx))
                    .setAutoCancel(true)
                    .build();
            nm.notify(ALERT_NOTIFICATION_ID, notification);
        } catch (Exception e) {
            Log.w(TAG, "refreshAlertNotification failed: " + e.getClass().getSimpleName());
        }
    }

    void updateStatus(String status) {
        if (status.equals(BridgeState.get().lastStatus)) return;
        BridgeState.update(bs -> bs.lastStatus = status);
        postStatus();
    }

    /** Shows the current status, or the pause notice while paused, in the ongoing notification. */
    private void postStatus() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(1, buildNotification(Prefs.isPaused(this) ? pausedStatus() : BridgeState.get().lastStatus));
        }
    }

    private static String randomHex(int bytes) {
        byte[] b = new byte[bytes];
        new SecureRandom().nextBytes(b);
        StringBuilder sb = new StringBuilder(bytes * 2);
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }

    static void sleepMs(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {
        }
    }

    @Override
    public void onDestroy() {
        running = false;
        if (instance == this) instance = null;
        BridgeState.update(bs -> {
            bs.serviceRunning = false;
            bs.clientCount = -1;
            bs.funnelReady = false;
        });
        supervisor.unregisterNetworkCallback();
        if (powerReceiver != null) {
            try {
                unregisterReceiver(powerReceiver);
            } catch (Exception ignored) {
            }
            powerReceiver = null;
        }
        monitorScheduler.shutdownNow();
        supervisor.restartTsProcess();
        try {
            if (rpcServer != null) rpcServer.close();
        } catch (Exception ignored) {
        }
        rpcPool.shutdownNow();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
