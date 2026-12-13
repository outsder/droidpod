package me.hyunseob.droidpod;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What the main screen shows for one state of the app, worked out without
 * touching a view. MainActivity reads the inputs, asks {@link #of}, and
 * draws the answer; nothing here reads a preference, the clock or a view.
 */
final class MainUi {
    static final int DONE = 0;
    static final int TODO = 1;
    static final int WAITING = 2;

    static final int TAB_HOME = 0;
    static final int TAB_SETTINGS = 1;

    /** Where MagicDNS and HTTPS certificates are switched on; also the fallback when control gave no Funnel link. */
    static final String DNS_SETTINGS_URL = "https://login.tailscale.com/admin/dns";
    /** Where node key expiry can be disabled in the Tailscale admin console. */
    static final String MACHINES_SETTINGS_URL = "https://login.tailscale.com/admin/machines";

    /** A colour by its role. MainActivity owns the palette. */
    enum Tone { GREEN, AMBER, PLAIN, DIM }

    /** What a tap does. */
    enum Act {
        /** Pause or resume. */
        TOGGLE_PAUSE,
        /** Open {@link Action#url}, a link that came from tsfunnel, after the check every such link gets. */
        OPEN_TAILSCALE,
        /** Open {@link Action#url}, a link written into the app. */
        OPEN_WEB,
        /** Go to Settings with the system checks unfolded. */
        SHOW_CHECKS,
        /** Clear the notice that Android stopped the app in the background. */
        DISMISS_KILL_NOTICE
    }

    static final class Action {
        final Act act;
        final String url;

        Action(Act act, String url) {
            this.act = act;
            this.url = url;
        }

        Action(Act act) {
            this(act, null);
        }
    }

    /** Everything one pass over the screen depends on, read once by MainActivity. */
    static final class Inputs {
        /** One snapshot for the whole pass, so the screen never mixes two states. */
        BridgeState st;
        boolean tailnetOnly;
        boolean paused;
        boolean notifOk;
        boolean accessOk;
        boolean listenerOk;
        boolean batteryOk;
        boolean setupCompletedOnce;
        int activeTab;
        int manualSetupStep;
        boolean checksExpanded;
        int sdk;
        /** SystemClock.elapsedRealtime() at the start of the pass. */
        long elapsedNow;
        /** System.currentTimeMillis() / 1000 at the start of the pass. */
        long nowSeconds;
        String pairingCode;
        boolean guardOn;
        boolean overlayOn;
        boolean webhookConfigured;
        boolean webhookTesting;
    }

    // ---- What the pass changes, besides the views

    /** The first-run setup has now been finished once: remember it. */
    boolean markSetupCompleted;
    /** The step the user unfolded by hand, after this pass: -1 once setup is complete. */
    int manualSetupStep;

    // ---- Tabs and the first-run setup

    int activeTab;
    boolean showFirstRunSetup;
    boolean tailnetOnly;
    boolean live;
    boolean paused;
    boolean notifOk;
    boolean accessOk;
    boolean listenerOk;
    boolean batteryOk;
    int done;
    int activeSetupIdx;
    boolean needRestricted;

    // ---- The Tailscale step, shown by the first-run setup and by the system checks

    String tsTitle;
    int tsState;
    String tsDesc;
    String tsAction;
    boolean tsPrimary;
    Action tsRun;
    String tsSubDone;
    String tsSubProgress;

    // ---- Home: the status banner

    Tone bannerTone;
    boolean spinning;
    Tone indicatorTone;
    Tone titleTone;
    String statusTitle;
    String statusDetail;
    String statusAction;
    boolean statusPrimary;
    Action statusRun;

    // ---- Home: the warning under the banner

    boolean warningVisible;
    String warningText;
    String warningAction;
    Action warningRun;

    // ---- Home: pairing, address and clients

    String codeText;
    /** Null while pairing is not locked. */
    String pairingLockText;
    String urlText;
    // Match only addresses the desktop helper can reproduce exactly.
    private static final String LABEL = "([a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)";
    private static final Pattern MCP_ADDRESS = Pattern.compile(
            "https://" + LABEL + "\\." + LABEL + "\\.ts\\.net/mcp");
    String connectionNames;
    boolean hasUrl;
    String agentHint;
    String setupPrompt;
    String firstPrompt;
    String clientsText;
    boolean canRevoke;
    List<BridgeState.ConnectedClient> clientList;
    boolean guardOn;
    boolean overlayOn;

    // ---- Settings

    String webhookBadge;
    Tone webhookBadgeTone;
    String webhookLine;
    Tone webhookLineTone;
    boolean webhookTestEnabled;
    boolean showChecks;
    String checksSummary;
    Tone checksTone;

    private MainUi() {
    }

    static MainUi of(Inputs in) {
        MainUi ui = new MainUi();
        BridgeState st = in.st;
        String authUrl = st.authUrl;
        String setupError = st.setupError;
        boolean tailnetOnly = in.tailnetOnly;
        boolean live = st.funnelReady;
        boolean needsLogin = !live && !authUrl.isEmpty();
        boolean needsFunnel = !live && !needsLogin && !setupError.isEmpty();
        boolean paused = in.paused;

        boolean notifOk = in.notifOk;
        boolean accessOk = in.accessOk;
        boolean listenerOk = in.listenerOk;
        boolean batteryOk = in.batteryOk;

        boolean[] flags = {notifOk, accessOk, listenerOk, batteryOk, live};
        int done = 0;
        int firstTodo = -1;
        for (int i = 0; i < flags.length; i++) {
            if (flags[i]) done++;
            else if (firstTodo < 0) firstTodo = i;
        }

        boolean setupCompletedOnce = in.setupCompletedOnce;
        int manualSetupStep = in.manualSetupStep;
        if (done == 5 && !setupCompletedOnce) {
            ui.markSetupCompleted = true;
            setupCompletedOnce = true;
            manualSetupStep = -1;
        }
        // If already live on an upgraded install, treat setup as completed once.
        if (live && !setupCompletedOnce) {
            ui.markSetupCompleted = true;
            setupCompletedOnce = true;
        }
        ui.manualSetupStep = manualSetupStep;

        ui.activeTab = in.activeTab;
        ui.showFirstRunSetup = in.activeTab == TAB_HOME && !setupCompletedOnce && done < 5;
        ui.tailnetOnly = tailnetOnly;
        ui.live = live;
        ui.paused = paused;
        ui.notifOk = notifOk;
        ui.accessOk = accessOk;
        ui.listenerOk = listenerOk;
        ui.batteryOk = batteryOk;
        ui.done = done;

        // ---- The Tailscale step (used by both First-Run Setup and Settings System Checks)
        ui.tsTitle = tailnetOnly ? "Tailscale（仅 Tailnet）" : "Tailscale 与 Funnel";
        if (live) {
            ui.tsState = DONE;
        } else if (needsLogin) {
            ui.tsState = TODO;
            ui.tsDesc = "登录以将此设备加入你的 Tailscale tailnet。";
            ui.tsAction = "打开 Tailscale 登录";
            ui.tsPrimary = true;
            ui.tsRun = new Action(Act.OPEN_TAILSCALE, authUrl);
        } else if (needsFunnel && tailnetOnly) {
            ui.tsState = TODO;
            ui.tsDesc = "在 Tailscale 管理控制台开启 MagicDNS 和 HTTPS 证书。";
            ui.tsAction = "打开 DNS 设置";
            ui.tsPrimary = true;
            ui.tsRun = new Action(Act.OPEN_WEB, DNS_SETTINGS_URL);
        } else if (needsFunnel) {
            String helpUrl = st.funnelHelpUrl;
            String target = helpUrl.isEmpty() ? DNS_SETTINGS_URL : helpUrl;
            ui.tsState = TODO;
            ui.tsDesc = setupError.contains("HTTPS")
                    ? "HTTPS 证书未开启。请在 Tailscale 管理控制台开启 HTTPS 和 Funnel。"
                    : "此节点尚未开启 Funnel。请在 Tailscale 管理控制台允许。";
            ui.tsAction = "打开 Funnel 设置";
            ui.tsPrimary = true;
            ui.tsRun = new Action(Act.OPEN_TAILSCALE, target);
        } else {
            ui.tsState = WAITING;
            if (st.certProvisioning) {
                ui.tsSubDone = "Tailscale 已连接";
                ui.tsSubProgress = certWait("正在通过 Let's Encrypt 签发 HTTPS 证书",
                        st.certProvisioningSince, in.elapsedNow);
            } else if (!st.mcpUrl.isEmpty()) {
                ui.tsSubDone = "Tailscale 已连接";
                ui.tsSubProgress = tailnetOnly ? "正在启动仅 Tailnet 的 HTTPS 监听…" : "正在开启 Tailscale Funnel…";
            } else {
                ui.tsSubProgress = "正在连接 Tailscale…";
            }
        }

        // First-Run Setup focus step
        ui.activeSetupIdx = (manualSetupStep >= 0 && manualSetupStep < 5 && !flags[manualSetupStep])
                ? manualSetupStep : firstTodo;
        ui.needRestricted = in.sdk >= 33 && (!accessOk || !listenerOk);

        // ---- Home Hero Banner
        int clients = st.clientCount;
        String names = st.clientNames;
        String modeLabel = tailnetOnly ? "仅 Tailnet" : "公开 Funnel";
        if (paused && !needsLogin && !needsFunnel) {
            ui.banner(Tone.AMBER, false, Tone.AMBER, Tone.AMBER);
            ui.statusTitle = "已暂停";
            ui.statusDetail = "恢复前，远程访问和 Webhook 均关闭。";
            ui.statusButton("恢复", true, new Action(Act.TOGGLE_PAUSE));
        } else if (live && !st.tsOnline) {
            ui.banner(Tone.AMBER, true, Tone.AMBER, Tone.AMBER);
            ui.statusTitle = "重新连接中…";
            ui.statusDetail = "Tailscale 连接中断，正在自动重连。";
            ui.statusButton("暂停", false, new Action(Act.TOGGLE_PAUSE));
        } else if (live) {
            ui.banner(Tone.GREEN, false, Tone.GREEN, Tone.GREEN);
            ui.statusTitle = "运行中 · " + modeLabel;
            String clientSummary = clients < 0 ? "正在检查客户端…"
                    : (clients == 0 ? "尚无客户端配对" : clients + (clients == 1 ? " 个客户端" : " 个客户端"));
            ui.statusDetail = clientSummary + " · TLS 已启用";
            ui.statusButton("暂停", false, new Action(Act.TOGGLE_PAUSE));
        } else if (needsLogin) {
            ui.banner(Tone.AMBER, false, Tone.AMBER, Tone.AMBER);
            ui.statusTitle = st.tsKeyExpired ? "Tailscale 密钥已过期" : "需要登录 Tailscale";
            ui.statusDetail = st.tsKeyExpired
                    ? "请重新登录，并在 Tailscale 管理控制台关闭密钥过期。"
                    : "登录以将此设备连接到你的 tailnet。";
            ui.statusButton("登录", true, new Action(Act.OPEN_TAILSCALE, authUrl));
        } else if (needsFunnel) {
            String helpUrl = st.funnelHelpUrl;
            String target = helpUrl.isEmpty() ? DNS_SETTINGS_URL : helpUrl;
            ui.banner(Tone.AMBER, false, Tone.AMBER, Tone.AMBER);
            ui.statusTitle = tailnetOnly ? "需要设置 HTTPS" : "需要设置 Funnel";
            ui.statusDetail = st.lastStatus;
            ui.statusButton("去设置", true, new Action(Act.OPEN_TAILSCALE, target));
        } else if (st.certProvisioning) {
            ui.banner(Tone.PLAIN, true, Tone.GREEN, Tone.PLAIN);
            ui.statusTitle = "正在签发 HTTPS 证书…";
            ui.statusDetail = "Tailscale 已连接 · "
                    + certWait("Let's Encrypt", st.certProvisioningSince, in.elapsedNow);
            ui.statusButton(paused ? "恢复" : "暂停", paused, new Action(Act.TOGGLE_PAUSE));
        } else {
            ui.banner(Tone.PLAIN, true, Tone.DIM, Tone.PLAIN);
            ui.statusTitle = !st.mcpUrl.isEmpty() ? "正在启动监听…" : "正在连接 Tailscale…";
            ui.statusDetail = st.lastStatus;
            ui.statusButton(paused ? "恢复" : "暂停", paused, new Action(Act.TOGGLE_PAUSE));
        }

        // Home warning banner when a permission drops, Tailscale key expiry is
        // close, or Android killed the app.
        int missingLocal = (notifOk ? 0 : 1) + (accessOk ? 0 : 1) + (listenerOk ? 0 : 1) + (batteryOk ? 0 : 1);
        if (missingLocal > 0) {
            ui.warningVisible = true;
            ui.warningText = !accessOk ? "无障碍服务已关闭。"
                    : !listenerOk ? "通知访问已关闭。"
                    : !notifOk ? "通知已禁用。"
                    : "电池优化正在限制后台运行。";
            ui.warningAction = "去修复";
            ui.warningRun = new Action(Act.SHOW_CHECKS);
        } else if (!st.tsKeyExpired && st.tsKeyExpiringSoon && st.tsKeyExpiryAt > 0L) {
            int days = Alerts.daysUntilKeyExpiry(st.tsKeyExpiryAt, in.nowSeconds);
            ui.warningVisible = true;
            ui.warningText = (days <= 1 ? "Tailscale 密钥将在 24 小时内过期。"
                    : "Tailscale 密钥将在 " + days + " 天后过期。")
                    + "请在管理控制台关闭密钥过期。";
            ui.warningAction = "控制台";
            ui.warningRun = new Action(Act.OPEN_WEB, MACHINES_SETTINGS_URL);
        } else if (!st.recentBackgroundKillNotice.isEmpty()) {
            ui.warningVisible = true;
            ui.warningText = st.recentBackgroundKillNotice;
            ui.warningAction = "忽略";
            ui.warningRun = new Action(Act.DISMISS_KILL_NOTICE);
        }

        // Home Connect & Access cards
        String code = in.pairingCode;
        ui.codeText = code.substring(0, 3) + " " + code.substring(3);
        long lockMs = st.pairingLockedUntilElapsed <= 0L ? 0L
                : Math.max(0L, st.pairingLockedUntilElapsed - in.elapsedNow);
        if (lockMs > 0) {
            long minutes = (lockMs + 59_999L) / 60_000L;
            String left = lockMs < 60_000L ? "不到 1 分钟" : minutes == 1 ? "1 分钟" : minutes + " 分钟";
            ui.pairingLockText = "因配对码多次输错，配对已锁定 " + left
                    + "。如果不是你操作的，说明有人在猜测配对码。";
        }

        String url = st.mcpUrl;
        ui.hasUrl = !url.isEmpty();
        ui.urlText = ui.hasUrl ? url : "Tailscale 连接后显示";

        if (live && st.tsOnline && !paused && ui.hasUrl) {
            Matcher address = MCP_ADDRESS.matcher(url);
            if (address.matches()) {
                ui.connectionNames = "设备   " + address.group(1) + "\nTailnet  " + address.group(2);
            }
            if (lockMs == 0) {
                ui.setupPrompt = "请帮我通过 DroidPod 连接我的安卓手机，地址是 " + url
                        + "，使用 Streamable HTTP 和 OAuth。"
                        + (tailnetOnly ? "MCP 客户端必须在我的 tailnet 内。" : "")
                        + "如果你直接处理 OAuth，在服务端公布时请使用 RFC 8628 Device Flow。用 urn:ietf:params:oauth:grant-type:device_code 注册，并请求 phone:read，不要用 localhost 回调。"
                        + "把请求码和验证链接给我看，令牌保密，并轮询等待批准。"
                        + "如果无法添加远程 MCP 服务器，请指导我通过连接器设置添加。"
                        + "我只会在 DroidPod 同意页面输入配对码。"
                        + "授权后调用 phone_status，并报告任何设置问题。";
            }
            if (clients > 0) {
                ui.firstPrompt = "调用 phone_status 检查我的安卓手机。根据我的目标，建议"
                        + "三件你能用它做的有用任务。可以提议一个计算器演示。等我选择后再动手。";
            }
            ui.agentHint = clients > 0
                    ? "把首条提示词粘贴到已配对的智能体，检查连接并获取使用灵感。"
                    : tailnetOnly ? "请使用 tailnet 内的客户端。云端智能体需要在设置中改用公开 Funnel。"
                    : "把连接提示词粘贴到 Muse、Grok Bot 或其他智能体。如有需要，在连接器设置中添加 MCP URL。";
        }

        List<BridgeState.ConnectedClient> clientList = st.connectedClients;
        if (clients < 0) {
            ui.clientsText = "检查中…";
        } else if (clients == 0) {
            ui.clientsText = "尚无配对";
        } else if (!clientList.isEmpty()) {
            ui.clientsText = clients + " 个已连接";
        } else {
            ui.clientsText = clients + " 个已连接" + (names.isEmpty() ? "" : " · " + names);
        }
        ui.canRevoke = clients > 0;
        ui.clientList = clientList;
        ui.guardOn = in.guardOn;
        ui.overlayOn = in.overlayOn;

        // ---- Settings views
        ui.webhook(in.webhookConfigured, paused, in.webhookTesting, st.webhookLast, st.webhookLastOk);

        ui.showChecks = in.checksExpanded || done < 5;
        ui.checksSummary = (done == 5 ? "5/5 已就绪" : done + "/5 已就绪") + (ui.showChecks ? " · 隐藏" : " · 展开");
        ui.checksTone = done == 5 ? Tone.GREEN : Tone.AMBER;
        return ui;
    }

    private void banner(Tone banner, boolean spinning, Tone indicator, Tone title) {
        this.bannerTone = banner;
        this.spinning = spinning;
        this.indicatorTone = indicator;
        this.titleTone = title;
    }

    private void statusButton(String label, boolean primary, Action run) {
        this.statusAction = label;
        this.statusPrimary = primary;
        this.statusRun = run;
    }

    private void webhook(boolean configured, boolean paused, boolean testing, String last, boolean lastOk) {
        webhookBadge = !configured ? "关闭" : (paused ? "已暂停" : "开启");
        webhookBadgeTone = !configured ? Tone.DIM : (paused ? Tone.AMBER : Tone.GREEN);

        webhookLineTone = Tone.DIM;
        if (testing) {
            webhookLine = "正在发送测试…";
        } else if (!configured) {
            webhookLine = "已关闭。添加地址后，新通知到达即推送。";
        } else if (last.isEmpty()) {
            webhookLine = paused ? "已暂停。恢复前不会推送通知。"
                    : "运行中。尚未发送通知。";
        } else {
            webhookLine = paused ? "已暂停 · " + last : last;
            webhookLineTone = lastOk ? Tone.GREEN : Tone.AMBER;
        }
        webhookTestEnabled = !testing;
    }

    /** How long the certificate has been on its way, for a line that starts with prefix. */
    static String certWait(String prefix, long since, long elapsedNow) {
        long sec = since > 0L ? Math.max(0L, (elapsedNow - since) / 1000L) : 0L;
        if (sec >= 60L) {
            return prefix + "（仍在处理 · " + sec + " 秒）";
        }
        return sec > 0L
                ? prefix + "（通常 20–45 秒 · " + sec + " 秒）"
                : prefix + "（通常 20–45 秒）…";
    }
}
