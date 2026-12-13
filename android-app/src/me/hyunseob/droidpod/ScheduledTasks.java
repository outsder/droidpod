package me.hyunseob.droidpod;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Log;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Built-in daily tasks: open a chosen app at a chosen time (the daily
 * sign-in scenario) and post a notification with the result. Tasks live in
 * SharedPreferences as JSON; each is armed with AlarmManager and re-armed
 * after firing, on boot and on service start. Exact alarms are used when
 * the system allows them, otherwise an inexact allow-while-idle alarm.
 */
final class ScheduledTasks {
    private static final String TAG = "DroidPod";
    static final String EXTRA_TASK_ID = "task_id";

    static final class Task {
        long id;
        String app = "";
        int hour;
        int minute;
        boolean enabled = true;
        String lastResult = "";
    }

    private ScheduledTasks() {
    }

    static List<Task> list(Context ctx) {
        List<Task> out = new ArrayList<>();
        try {
            String raw = ctx.getSharedPreferences(Prefs.PREFS, Context.MODE_PRIVATE)
                    .getString(Prefs.KEY_SCHEDULED_TASKS, "[]");
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                Task t = new Task();
                t.id = o.optLong("id");
                t.app = o.optString("app", "");
                t.hour = o.optInt("hour");
                t.minute = o.optInt("minute");
                t.enabled = o.optBoolean("enabled", true);
                t.lastResult = o.optString("last_result", "");
                if (!t.app.isEmpty()) out.add(t);
            }
        } catch (Exception e) {
            Log.w(TAG, "scheduled tasks unreadable: " + e.getClass().getSimpleName());
        }
        return out;
    }

    private static void save(Context ctx, List<Task> tasks) {
        try {
            JSONArray arr = new JSONArray();
            for (Task t : tasks) {
                arr.put(new JSONObject()
                        .put("id", t.id).put("app", t.app)
                        .put("hour", t.hour).put("minute", t.minute)
                        .put("enabled", t.enabled).put("last_result", t.lastResult));
            }
            ctx.getSharedPreferences(Prefs.PREFS, Context.MODE_PRIVATE).edit()
                    .putString(Prefs.KEY_SCHEDULED_TASKS, arr.toString()).apply();
        } catch (Exception e) {
            Log.w(TAG, "scheduled tasks unsavable: " + e.getClass().getSimpleName());
        }
    }

    static Task add(Context ctx, String app, int hour, int minute) {
        List<Task> tasks = list(ctx);
        Task t = new Task();
        t.id = System.currentTimeMillis();
        t.app = app.trim();
        t.hour = hour;
        t.minute = minute;
        tasks.add(t);
        save(ctx, tasks);
        arm(ctx, t);
        return t;
    }

    static void clearAll(Context ctx) {
        for (Task t : list(ctx)) disarm(ctx, t);
        save(ctx, new ArrayList<>());
    }

    static void rescheduleAll(Context ctx) {
        for (Task t : list(ctx)) {
            if (t.enabled) arm(ctx, t);
        }
    }

    private static PendingIntent pendingIntent(Context ctx, Task t) {
        Intent intent = new Intent(ctx, ScheduledTaskReceiver.class);
        intent.putExtra(EXTRA_TASK_ID, t.id);
        return PendingIntent.getBroadcast(ctx, (int) (t.id & 0x7fffffff), intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    /** Next occurrence of hour:minute, today if still ahead, else tomorrow. */
    static long nextTriggerMillis(int hour, int minute, long nowMillis) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(nowMillis);
        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, minute);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= nowMillis) cal.add(Calendar.DAY_OF_YEAR, 1);
        return cal.getTimeInMillis();
    }

    private static void arm(Context ctx, Task t) {
        try {
            AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            long at = nextTriggerMillis(t.hour, t.minute, System.currentTimeMillis());
            PendingIntent pi = pendingIntent(ctx, t);
            if (Build.VERSION.SDK_INT >= 31 && am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            }
            Log.i(TAG, "scheduled task armed app=" + t.app + " at=" + t.hour + ":" + t.minute);
        } catch (Exception e) {
            Log.w(TAG, "arm scheduled task failed: " + e.getClass().getSimpleName());
        }
    }

    private static void disarm(Context ctx, Task t) {
        try {
            AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
            if (am != null) am.cancel(pendingIntent(ctx, t));
        } catch (Exception ignored) {
        }
    }

    /**
     * Runs one task on a background thread: opens the app through the same
     * guarded path as phone_open_app (paused and Sensitive App Guard apply),
     * notifies the result, then re-arms for tomorrow.
     */
    static void run(Context ctx, long taskId) {
        Context app = ctx.getApplicationContext();
        new Thread(() -> {
            Lang.init(Prefs.language(app));
            Task task = null;
            for (Task t : list(app)) {
                if (t.id == taskId) task = t;
            }
            if (task == null || !task.enabled) return;
            String result;
            boolean ok;
            if (Prefs.isPaused(app)) {
                ok = false;
                result = Lang.t("DroidPod 已暂停，定时任务跳过。");
            } else {
                try {
                    JSONObject out = new RpcDispatcher(app).openAppForTask(task.app);
                    ok = out.optBoolean("launched", true);
                    result = Lang.t("已打开 ") + task.app;
                } catch (BridgeException e) {
                    ok = false;
                    result = e.getMessage() == null ? e.errorCode : e.getMessage();
                } catch (Exception e) {
                    ok = false;
                    result = String.valueOf(e.getMessage());
                }
            }
            BridgeService.postHeadsUp(app, 4,
                    Lang.t(ok ? "定时任务已执行" : "定时任务执行失败"), result);
            List<Task> tasks = list(app);
            for (Task t : tasks) {
                if (t.id == taskId) t.lastResult = result;
            }
            save(app, tasks);
            arm(app, task);
        }, "droidpod-scheduled-task").start();
    }
}
