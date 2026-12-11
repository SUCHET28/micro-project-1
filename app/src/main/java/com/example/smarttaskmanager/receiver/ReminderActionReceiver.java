package com.example.smarttaskmanager.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.example.smarttaskmanager.database.DatabaseHelper;
import com.example.smarttaskmanager.model.Task;
import com.example.smarttaskmanager.utils.AlarmScheduler;
import com.example.smarttaskmanager.utils.NotificationHelper;

/**
 * Handles notification action buttons: Snooze, Dismiss, and Mark Completed.
 */
public class ReminderActionReceiver extends BroadcastReceiver {

    public static final String ACTION_SNOOZE = "com.example.smarttaskmanager.ACTION_SNOOZE";
    public static final String ACTION_DISMISS = "com.example.smarttaskmanager.ACTION_DISMISS";
    public static final String ACTION_COMPLETE = "com.example.smarttaskmanager.ACTION_COMPLETE";
    public static final String EXTRA_TASK_ID = "extra_task_id";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        long taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L);
        if (taskId <= 0) return;

        String action = intent.getAction();
        NotificationHelper.cancelNotification(context, taskId);

        if (ACTION_DISMISS.equals(action)) {
            return;
        }

        PendingResult pendingResult = goAsync();
        new Thread(() -> {
            try {
                DatabaseHelper db = DatabaseHelper.getInstance(context);
                if (ACTION_SNOOZE.equals(action)) {
                    int snoozeMins = db.getIntSetting(DatabaseHelper.SETTING_SNOOZE_MINUTES, 10);
                    AlarmScheduler.scheduleSnooze(context, taskId, snoozeMins);
                } else if (ACTION_COMPLETE.equals(action)) {
                    db.updateTaskStatus(taskId, Task.STATUS_COMPLETED);
                    AlarmScheduler.cancelReminder(context, taskId);
                }
            } finally {
                pendingResult.finish();
            }
        }).start();
    }
}
