package com.example.smarttaskmanager;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.smarttaskmanager.database.DatabaseHelper;
import com.example.smarttaskmanager.model.Task;
import com.example.smarttaskmanager.utils.AlarmScheduler;
import com.example.smarttaskmanager.utils.DateUtils;
import com.example.smarttaskmanager.utils.ThemeUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Displays full details for a single task with Complete/Reopen, Edit, and Delete actions.
 */
public class TaskDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_TASK_ID = "extra_task_id";

    private DatabaseHelper db;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private long taskId;
    private Task currentTask;

    private TextView tvPriorityBadge;
    private TextView tvCategoryBadge;
    private TextView tvStatusBadge;
    private TextView tvDetailTitle;
    private TextView tvDetailDescription;
    private TextView tvDetailDates;
    private TextView tvDetailReminder;
    private TextView tvDetailNotes;
    private MaterialButton btnToggleComplete;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtils.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_task_details);

        db = DatabaseHelper.getInstance(this);
        taskId = getIntent().getLongExtra(EXTRA_TASK_ID, -1L);
        if (taskId <= 0) {
            finish();
            return;
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvPriorityBadge = findViewById(R.id.tvPriorityBadge);
        tvCategoryBadge = findViewById(R.id.tvCategoryBadge);
        tvStatusBadge = findViewById(R.id.tvStatusBadge);
        tvDetailTitle = findViewById(R.id.tvDetailTitle);
        tvDetailDescription = findViewById(R.id.tvDetailDescription);
        tvDetailDates = findViewById(R.id.tvDetailDates);
        tvDetailReminder = findViewById(R.id.tvDetailReminder);
        tvDetailNotes = findViewById(R.id.tvDetailNotes);
        btnToggleComplete = findViewById(R.id.btnToggleComplete);

        btnToggleComplete.setOnClickListener(v -> toggleTaskCompletion());

        findViewById(R.id.btnEditTask).setOnClickListener(v -> {
            Intent intent = new Intent(this, AddTaskActivity.class);
            intent.putExtra(AddTaskActivity.EXTRA_TASK_ID, taskId);
            startActivity(intent);
        });

        findViewById(R.id.btnDeleteTask).setOnClickListener(v -> confirmDelete());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadTask();
    }

    private void loadTask() {
        executor.execute(() -> {
            Task task = db.getTaskById(taskId);
            boolean use24h = db.getBooleanSetting(DatabaseHelper.SETTING_USE_24H_FORMAT, false);
            runOnUiThread(() -> {
                if (task == null) {
                    finish();
                    return;
                }
                currentTask = task;
                bindTask(task, use24h);
            });
        });
    }

    private void bindTask(Task task, boolean use24h) {
        tvDetailTitle.setText(task.getTitle());
        tvDetailDescription.setText(
                task.getDescription() != null && !task.getDescription().isEmpty()
                        ? task.getDescription()
                        : "No description provided.");
        tvCategoryBadge.setText(task.getCategoryName() != null ? task.getCategoryName() : "Other");

        String priority = task.getPriority() != null ? task.getPriority() : Task.PRIORITY_MEDIUM;
        tvPriorityBadge.setText(priority + " Priority");
        int priorityColor = R.color.priority_medium;
        if (Task.PRIORITY_HIGH.equals(priority)) priorityColor = R.color.priority_high;
        else if (Task.PRIORITY_LOW.equals(priority)) priorityColor = R.color.priority_low;
        tvPriorityBadge.setTextColor(ContextCompat.getColor(this, priorityColor));

        String status = task.getStatus() != null ? task.getStatus() : Task.STATUS_PENDING;
        tvStatusBadge.setText(status);
        int statusColor = task.isCompleted() ? R.color.status_completed
                : (DateUtils.isOverdue(task) ? R.color.status_overdue : R.color.status_in_progress);
        tvStatusBadge.setTextColor(ContextCompat.getColor(this, statusColor));

        StringBuilder dates = new StringBuilder();
        if (task.getStartDate() != null && !task.getStartDate().isEmpty()) {
            dates.append("Start: ").append(task.getStartDate()).append("\n");
        }
        dates.append("Due: ").append(task.getDueDate());
        if (task.getDueTime() != null && !task.getDueTime().isEmpty()) {
            dates.append(" at ").append(DateUtils.formatDisplayTime(task.getDueTime(), use24h));
        }
        tvDetailDates.setText(dates.toString());

        if (task.getReminderDatetime() != null && !task.getReminderDatetime().trim().isEmpty()) {
            tvDetailReminder.setText("Reminder: "
                    + DateUtils.formatDisplayDateTime(task.getReminderDatetime(), use24h));
        } else {
            tvDetailReminder.setText("Reminder: None");
        }

        if (task.getNotes() != null && !task.getNotes().trim().isEmpty()) {
            tvDetailNotes.setVisibility(View.VISIBLE);
            tvDetailNotes.setText("Notes:\n" + task.getNotes());
        } else {
            tvDetailNotes.setVisibility(View.GONE);
        }

        btnToggleComplete.setText(task.isCompleted() ? R.string.reopen_task : R.string.mark_completed);
    }

    private void toggleTaskCompletion() {
        if (currentTask == null) return;
        boolean newCompleted = !currentTask.isCompleted();
        String newStatus = newCompleted ? Task.STATUS_COMPLETED : Task.STATUS_PENDING;
        executor.execute(() -> {
            db.updateTaskStatus(taskId, newStatus);
            if (newCompleted) {
                AlarmScheduler.cancelReminder(this, taskId);
            } else {
                Task refreshed = db.getTaskById(taskId);
                if (refreshed != null) {
                    AlarmScheduler.scheduleTaskReminder(this, refreshed);
                }
            }
            loadTask();
        });
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_confirm_title)
                .setMessage(R.string.delete_confirm_msg)
                .setPositiveButton(R.string.delete_task, (d, w) ->
                        executor.execute(() -> {
                            AlarmScheduler.cancelReminder(this, taskId);
                            db.deleteTask(taskId);
                            runOnUiThread(() -> {
                                Toast.makeText(this, "Task deleted", Toast.LENGTH_SHORT).show();
                                finish();
                            });
                        }))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
