package me.hyunseob.droidpod;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Alarm entry point for built-in daily scheduled tasks. */
public class ScheduledTaskReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        long id = intent == null ? 0L : intent.getLongExtra(ScheduledTasks.EXTRA_TASK_ID, 0L);
        if (id != 0L) ScheduledTasks.run(context, id);
    }
}
