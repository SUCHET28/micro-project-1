package com.example.smarttaskmanager;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttaskmanager.adapter.TaskAdapter;
import com.example.smarttaskmanager.database.DatabaseHelper;
import com.example.smarttaskmanager.model.Task;
import com.example.smarttaskmanager.utils.AlarmScheduler;
import com.example.smarttaskmanager.utils.BottomNavHelper;
import com.example.smarttaskmanager.utils.DateUtils;
import com.example.smarttaskmanager.utils.NotificationHelper;
import com.example.smarttaskmanager.utils.TaskStatistics;
import com.example.smarttaskmanager.utils.ThemeUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Dashboard screen displaying task summary metrics, completion rate,
 * today's tasks, upcoming deadlines, quick add action, and bottom navigation.
 */
public class MainActivity extends AppCompatActivity implements TaskAdapter.OnTaskInteractionListener {

    private DatabaseHelper db;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private TextView tvTotalTasks;
    private TextView tvPendingTasks;
    private TextView tvCompletedTasks;
    private TextView tvOverdueTasks;
    private TextView tvCompletionPercent;
    private LinearProgressIndicator progressCompletion;
    private TextView tvEmptyToday;
    private TextView tvEmptyUpcoming;

    private TaskAdapter todayAdapter;
    private TaskAdapter upcomingAdapter;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                // Permission result handled gracefully; app continues working either way.
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtils.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = DatabaseHelper.getInstance(this);
        NotificationHelper.createNotificationChannel(this);
        requestNotificationPermissionIfNeeded();

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_settings) {
                startActivity(new Intent(this, SettingsActivity.class));
                return true;
            }
            return false;
        });

        tvTotalTasks = findViewById(R.id.tvTotalTasks);
        tvPendingTasks = findViewById(R.id.tvPendingTasks);
        tvCompletedTasks = findViewById(R.id.tvCompletedTasks);
        tvOverdueTasks = findViewById(R.id.tvOverdueTasks);
        tvCompletionPercent = findViewById(R.id.tvCompletionPercent);
        progressCompletion = findViewById(R.id.progressCompletion);
        tvEmptyToday = findViewById(R.id.tvEmptyToday);
        tvEmptyUpcoming = findViewById(R.id.tvEmptyUpcoming);

        boolean use24h = db.getBooleanSetting(DatabaseHelper.SETTING_USE_24H_FORMAT, false);

        RecyclerView rvTodayTasks = findViewById(R.id.rvTodayTasks);
        rvTodayTasks.setLayoutManager(new LinearLayoutManager(this));
        todayAdapter = new TaskAdapter(this, use24h);
        rvTodayTasks.setAdapter(todayAdapter);

        RecyclerView rvUpcomingTasks = findViewById(R.id.rvUpcomingTasks);
        rvUpcomingTasks.setLayoutManager(new LinearLayoutManager(this));
        upcomingAdapter = new TaskAdapter(this, use24h);
        rvUpcomingTasks.setAdapter(upcomingAdapter);

        MaterialButton btnQuickAdd = findViewById(R.id.btnQuickAdd);
        btnQuickAdd.setOnClickListener(v ->
                startActivity(new Intent(this, AddTaskActivity.class)));

        findViewById(R.id.tvViewAllToday).setOnClickListener(v ->
                startActivity(new Intent(this, TaskListActivity.class)));

        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        BottomNavHelper.setup(this, bottomNav, R.id.nav_dashboard);
    }

    @Override
    protected void onResume() {
        super.onResume();
        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setSelectedItemId(R.id.nav_dashboard);
        loadDashboardData();
    }

    private void loadDashboardData() {
        executor.execute(() -> {
            List<Task> allTasks = db.getAllTasks();
            TaskStatistics stats = TaskStatistics.compute(allTasks);
            boolean use24h = db.getBooleanSetting(DatabaseHelper.SETTING_USE_24H_FORMAT, false);

            String today = DateUtils.todayDate();
            List<Task> todayList = new ArrayList<>();
            List<Task> upcomingList = new ArrayList<>();

            for (Task t : allTasks) {
                if (t.getDueDate() == null) continue;
                if (t.getDueDate().equals(today)) {
                    todayList.add(t);
                } else if (t.getDueDate().compareTo(today) > 0 && !t.isCompleted()) {
                    if (upcomingList.size() < 5) {
                        upcomingList.add(t);
                    }
                }
            }

            runOnUiThread(() -> {
                tvTotalTasks.setText(String.valueOf(stats.totalTasks));
                tvPendingTasks.setText(String.valueOf(stats.pendingTasks));
                tvCompletedTasks.setText(String.valueOf(stats.completedTasks));
                tvOverdueTasks.setText(String.valueOf(stats.overdueTasks));
                tvCompletionPercent.setText(stats.completionPercentage + "%");
                progressCompletion.setProgressCompat(stats.completionPercentage, true);

                todayAdapter.setUse24HourFormat(use24h);
                upcomingAdapter.setUse24HourFormat(use24h);

                todayAdapter.setTasks(todayList);
                upcomingAdapter.setTasks(upcomingList);

                tvEmptyToday.setVisibility(todayList.isEmpty() ? View.VISIBLE : View.GONE);
                tvEmptyUpcoming.setVisibility(upcomingList.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }

    @Override
    public void onTaskClicked(Task task) {
        Intent intent = new Intent(this, TaskDetailsActivity.class);
        intent.putExtra(TaskDetailsActivity.EXTRA_TASK_ID, task.getTaskId());
        startActivity(intent);
    }

    @Override
    public void onTaskCompletionToggled(Task task, boolean isCompleted) {
        String newStatus = isCompleted ? Task.STATUS_COMPLETED : Task.STATUS_PENDING;
        executor.execute(() -> {
            db.updateTaskStatus(task.getTaskId(), newStatus);
            if (isCompleted) {
                AlarmScheduler.cancelReminder(this, task.getTaskId());
            } else {
                Task updated = db.getTaskById(task.getTaskId());
                if (updated != null) {
                    AlarmScheduler.scheduleTaskReminder(this, updated);
                }
            }
            loadDashboardData();
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
