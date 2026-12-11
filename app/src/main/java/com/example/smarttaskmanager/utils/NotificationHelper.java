package com.example.smarttaskmanager.utils;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.example.smarttaskmanager.R;
import com.example.smarttaskmanager.TaskDetailsActivity;
import com.example.smarttaskmanager.database.DatabaseHelper;
import com.example.smarttaskmanager.model.Task;
import com.example.smarttaskmanager.receiver.ReminderActionReceiver;

/**
 * Manages notification channel creation, notification rendering,
 * and dismissal with Snooze / Dismiss / Complete actions.
 */
public final class NotificationHelper {

    public static final String CHANNEL_ID = "smart_task_reminders";

    private NotificationHelper() {
    }

    public static void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription(context.getString(R.string.notification_channel_desc));
            channel.enableVibration(true);

            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    public static void showTaskReminder(Context context, Task task) {
        if (task == null || task.isCompleted()) {
            return;
        }
        DatabaseHelper db = DatabaseHelper.getInstance(context);
        if (!db.getBooleanSetting(DatabaseHelper.SETTING_NOTIFICATIONS_ENABLED, true)) {
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                return;
            }
        }

        createNotificationChannel(context);

        boolean use24h = db.getBooleanSetting(DatabaseHelper.SETTING_USE_24H_FORMAT, false);
        String deadlineText = task.getDueDate() != null ? task.getDueDate() : "";
        if (task.getDueTime() != null && !task.getDueTime().trim().isEmpty()) {
            deadlineText += " at " + DateUtils.formatDisplayTime(task.getDueTime(), use24h);
        }

        int notificationId = getNotificationId(task.getTaskId());

        Intent openIntent = new Intent(context, TaskDetailsActivity.class);
        openIntent.putExtra(TaskDetailsActivity.EXTRA_TASK_ID, task.getTaskId());
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentPendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        PendingIntent snoozePendingIntent = buildActionIntent(
                context, ReminderActionReceiver.ACTION_SNOOZE, task.getTaskId(), notificationId + 10000);
        PendingIntent dismissPendingIntent = buildActionIntent(
                context, ReminderActionReceiver.ACTION_DISMISS, task.getTaskId(), notificationId + 20000);
        PendingIntent completePendingIntent = buildActionIntent(
                context, ReminderActionReceiver.ACTION_COMPLETE, task.getTaskId(), notificationId + 30000);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_alarm)
                .setContentTitle(task.getTitle())
                .setContentText("Due: " + deadlineText + " • " + task.getPriority() + " Priority")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(contentPendingIntent)
                .addAction(0, context.getString(R.string.action_snooze), snoozePendingIntent)
                .addAction(0, context.getString(R.string.action_complete), completePendingIntent)
                .addAction(0, context.getString(R.string.action_dismiss), dismissPendingIntent);

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(notificationId, builder.build());
        }
    }

    public static void cancelNotification(Context context, long taskId) {
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.cancel(getNotificationId(taskId));
        }
    }

    public static int getNotificationId(long taskId) {
        return (int) (taskId % Integer.MAX_VALUE);
    }

    private static PendingIntent buildActionIntent(Context context, String action, long taskId, int requestCode) {
        Intent intent = new Intent(context, ReminderActionReceiver.class);
        intent.setAction(action);
        intent.putExtra(ReminderActionReceiver.EXTRA_TASK_ID, taskId);
        return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }
}
