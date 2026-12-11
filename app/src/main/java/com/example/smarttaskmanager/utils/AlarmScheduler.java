package com.example.smarttaskmanager.utils;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.example.smarttaskmanager.database.DatabaseHelper;
import com.example.smarttaskmanager.model.Task;
import com.example.smarttaskmanager.model.TaskReminder;
import com.example.smarttaskmanager.receiver.ReminderReceiver;

import java.util.List;

/**
 * Schedules, cancels, and reschedules local task reminders via AlarmManager.
 * Handles Android 12+ exact alarm restrictions gracefully.
 */
public final class AlarmScheduler {

    private AlarmScheduler() {
    }

    public static void scheduleTaskReminder(Context context, Task task) {
        if (task == null || task.getTaskId() <= 0) {
            return;
        }
        cancelReminder(context, task.getTaskId());

        if (task.isCompleted()) {
            return;
        }

        DatabaseHelper db = DatabaseHelper.getInstance(context);
        if (!db.getBooleanSetting(DatabaseHelper.SETTING_NOTIFICATIONS_ENABLED, true)) {
            return;
        }

        String remStr = task.getReminderDatetime();
        if (remStr == null || remStr.trim().isEmpty()) {
            return;
        }

        long triggerAtMillis = DateUtils.parseDateTimeMillis(remStr);
        if (triggerAtMillis <= System.currentTimeMillis()) {
            return;
        }

        scheduleExactOrInexact(context, task.getTaskId(), triggerAtMillis);
    }

    public static void scheduleSnooze(Context context, long taskId, int snoozeMinutes) {
        cancelReminder(context, taskId);
        long triggerAtMillis = System.currentTimeMillis() + (snoozeMinutes * 60_000L);
        String newRemStr = DateUtils.formatMillisToDateTime(triggerAtMillis);
        DatabaseHelper.getInstance(context).updateReminderDatetime(taskId, newRemStr);
        scheduleExactOrInexact(context, taskId, triggerAtMillis);
    }

    public static void cancelReminder(Context context, long taskId) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        PendingIntent pi = buildReminderPendingIntent(context, taskId);
        alarmManager.cancel(pi);
        pi.cancel();
        NotificationHelper.cancelNotification(context, taskId);
    }

    public static void rescheduleAllPendingReminders(Context context) {
        DatabaseHelper db = DatabaseHelper.getInstance(context);
        if (!db.getBooleanSetting(DatabaseHelper.SETTING_NOTIFICATIONS_ENABLED, true)) {
            return;
        }
        List<TaskReminder> reminders = db.getEnabledPendingReminders();
        for (TaskReminder reminder : reminders) {
            Task task = db.getTaskById(reminder.getTaskId());
            if (task != null && !task.isCompleted()) {
                scheduleTaskReminder(context, task);
            }
        }
    }

    private static void scheduleExactOrInexact(Context context, long taskId, long triggerAtMillis) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        PendingIntent pendingIntent = buildReminderPendingIntent(context, taskId);

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            }
        } catch (SecurityException e) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
        }
    }

    private static PendingIntent buildReminderPendingIntent(Context context, long taskId) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.putExtra(ReminderReceiver.EXTRA_TASK_ID, taskId);
        return PendingIntent.getBroadcast(
                context,
                NotificationHelper.getNotificationId(taskId),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }
}
