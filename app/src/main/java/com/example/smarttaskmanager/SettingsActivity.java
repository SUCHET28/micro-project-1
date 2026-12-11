package com.example.smarttaskmanager;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.smarttaskmanager.database.DatabaseHelper;
import com.example.smarttaskmanager.model.Task;
import com.example.smarttaskmanager.utils.AlarmScheduler;
import com.example.smarttaskmanager.utils.ThemeUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Application preferences screen: notifications, default reminder lead time,
 * snooze duration, 12h/24h format, Light/Dark theme, and clear all data.
 */
public class SettingsActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final int[] reminderOptionsMinutes = {5, 10, 15, 30, 60};
    private final String[] reminderLabels = {"5 minutes before", "10 minutes before", "15 minutes before", "30 minutes before", "1 hour before"};

    private final int[] snoozeOptionsMinutes = {5, 10, 15, 30};
    private final String[] snoozeLabels = {"5 minutes", "10 minutes", "15 minutes", "30 minutes"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtils.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        db = DatabaseHelper.getInstance(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        MaterialSwitch switchNotifications = findViewById(R.id.switchNotifications);
        Spinner spinnerDefaultReminder = findViewById(R.id.spinnerDefaultReminder);
        Spinner spinnerSnoozeDuration = findViewById(R.id.spinnerSnoozeDuration);
        MaterialSwitch switch24Hour = findViewById(R.id.switch24Hour);
        MaterialSwitch switchDarkTheme = findViewById(R.id.switchDarkTheme);

        // Notifications toggle
        boolean notifEnabled = db.getBooleanSetting(DatabaseHelper.SETTING_NOTIFICATIONS_ENABLED, true);
        switchNotifications.setChecked(notifEnabled);
        switchNotifications.setOnCheckedChangeListener((buttonView, isChecked) -> {
            db.setSetting(DatabaseHelper.SETTING_NOTIFICATIONS_ENABLED, String.valueOf(isChecked));
            executor.execute(() -> {
                if (isChecked) {
                    AlarmScheduler.rescheduleAllPendingReminders(this);
                } else {
                    List<Task> tasks = db.getAllTasks();
                    for (Task t : tasks) {
                        AlarmScheduler.cancelReminder(this, t.getTaskId());
                    }
                }
            });
        });

        // Default reminder lead time
        spinnerDefaultReminder.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, reminderLabels));
        int savedLead = db.getIntSetting(DatabaseHelper.SETTING_DEFAULT_REMINDER_MINUTES, 15);
        for (int i = 0; i < reminderOptionsMinutes.length; i++) {
            if (reminderOptionsMinutes[i] == savedLead) {
                spinnerDefaultReminder.setSelection(i);
                break;
            }
        }
        spinnerDefaultReminder.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                db.setSetting(DatabaseHelper.SETTING_DEFAULT_REMINDER_MINUTES,
                        String.valueOf(reminderOptionsMinutes[position]));
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        // Snooze duration
        spinnerSnoozeDuration.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, snoozeLabels));
        int savedSnooze = db.getIntSetting(DatabaseHelper.SETTING_SNOOZE_MINUTES, 10);
        for (int i = 0; i < snoozeOptionsMinutes.length; i++) {
            if (snoozeOptionsMinutes[i] == savedSnooze) {
                spinnerSnoozeDuration.setSelection(i);
                break;
            }
        }
        spinnerSnoozeDuration.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                db.setSetting(DatabaseHelper.SETTING_SNOOZE_MINUTES,
                        String.valueOf(snoozeOptionsMinutes[position]));
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        // 24-hour format toggle
        boolean use24h = db.getBooleanSetting(DatabaseHelper.SETTING_USE_24H_FORMAT, false);
        switch24Hour.setChecked(use24h);
        switch24Hour.setOnCheckedChangeListener((buttonView, isChecked) ->
                db.setSetting(DatabaseHelper.SETTING_USE_24H_FORMAT, String.valueOf(isChecked)));

        // Dark theme toggle
        boolean darkTheme = db.getBooleanSetting(DatabaseHelper.SETTING_DARK_THEME, false);
        switchDarkTheme.setChecked(darkTheme);
        switchDarkTheme.setOnCheckedChangeListener((buttonView, isChecked) -> {
            db.setSetting(DatabaseHelper.SETTING_DARK_THEME, String.valueOf(isChecked));
            ThemeUtils.applySavedTheme(this);
        });

        // Clear all task data
        findViewById(R.id.btnClearData).setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle(R.string.clear_data_confirm_title)
                        .setMessage(R.string.clear_data_confirm_msg)
                        .setPositiveButton(R.string.confirm, (d, w) -> executor.execute(() -> {
                            List<Task> tasks = db.getAllTasks();
                            for (Task t : tasks) {
                                AlarmScheduler.cancelReminder(this, t.getTaskId());
                            }
                            db.clearAllTaskData();
                            runOnUiThread(() ->
                                    Toast.makeText(this, R.string.data_cleared, Toast.LENGTH_SHORT).show());
                        }))
                        .setNegativeButton(R.string.cancel, null)
                        .show());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
