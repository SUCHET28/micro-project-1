package com.example.smarttaskmanager.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.example.smarttaskmanager.utils.AlarmScheduler;

/**
 * Reschedules all pending task reminders after device reboot, time change, or timezone change.
 */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
            PendingResult pendingResult = goAsync();
            new Thread(() -> {
                try {
                    AlarmScheduler.rescheduleAllPendingReminders(context);
                } finally {
                    pendingResult.finish();
                }
            }).start();
        }
    }
}
