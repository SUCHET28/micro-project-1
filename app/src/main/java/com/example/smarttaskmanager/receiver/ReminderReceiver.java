package com.example.smarttaskmanager.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.example.smarttaskmanager.database.DatabaseHelper;
import com.example.smarttaskmanager.model.Task;
import com.example.smarttaskmanager.utils.NotificationHelper;

/**
 * Receives AlarmManager broadcasts for scheduled task reminders and displays notifications.
 */
public class ReminderReceiver extends BroadcastReceiver {

    public static final String EXTRA_TASK_ID = "extra_task_id";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        long taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L);
        if (taskId <= 0) return;

        PendingResult pendingResult = goAsync();
        new Thread(() -> {
            try {
                Task task = DatabaseHelper.getInstance(context).getTaskById(taskId);
                if (task != null && !task.isCompleted()) {
                    NotificationHelper.showTaskReminder(context, task);
                }
            } finally {
                pendingResult.finish();
            }
        }).start();
    }
}
