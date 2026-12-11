package com.example.smarttaskmanager;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.smarttaskmanager.database.DatabaseHelper;
import com.example.smarttaskmanager.model.Task;
import com.example.smarttaskmanager.utils.BottomNavHelper;
import com.example.smarttaskmanager.utils.TaskStatistics;
import com.example.smarttaskmanager.utils.ThemeUtils;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Productivity statistics screen displaying completion rates,
 * daily/weekly/monthly summaries, and category breakdown.
 */
public class StatisticsActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private TextView tvStatsPercent;
    private LinearProgressIndicator progressOverall;
    private TextView tvStatsCompleted;
    private TextView tvStatsPending;
    private TextView tvStatsOverdue;
    private TextView tvDailySummary;
    private LinearProgressIndicator progressDaily;
    private TextView tvWeeklySummary;
    private LinearProgressIndicator progressWeekly;
    private TextView tvMonthlySummary;
    private LinearProgressIndicator progressMonthly;
    private LinearLayout layoutCategoryBreakdown;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtils.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_statistics);

        db = DatabaseHelper.getInstance(this);

        tvStatsPercent = findViewById(R.id.tvStatsPercent);
        progressOverall = findViewById(R.id.progressOverall);
        tvStatsCompleted = findViewById(R.id.tvStatsCompleted);
        tvStatsPending = findViewById(R.id.tvStatsPending);
        tvStatsOverdue = findViewById(R.id.tvStatsOverdue);
        tvDailySummary = findViewById(R.id.tvDailySummary);
        progressDaily = findViewById(R.id.progressDaily);
        tvWeeklySummary = findViewById(R.id.tvWeeklySummary);
        progressWeekly = findViewById(R.id.progressWeekly);
        tvMonthlySummary = findViewById(R.id.tvMonthlySummary);
        progressMonthly = findViewById(R.id.progressMonthly);
        layoutCategoryBreakdown = findViewById(R.id.layoutCategoryBreakdown);

        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        BottomNavHelper.setup(this, bottomNav, R.id.nav_stats);
    }

    @Override
    protected void onResume() {
        super.onResume();
        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setSelectedItemId(R.id.nav_stats);
        loadStats();
    }

    private void loadStats() {
        executor.execute(() -> {
            List<Task> tasks = db.getAllTasks();
            TaskStatistics stats = TaskStatistics.compute(tasks);

            runOnUiThread(() -> {
                tvStatsPercent.setText(stats.completionPercentage + "%");
                progressOverall.setProgressCompat(stats.completionPercentage, true);
                tvStatsCompleted.setText(String.valueOf(stats.completedTasks));
                tvStatsPending.setText(String.valueOf(stats.pendingTasks));
                tvStatsOverdue.setText(String.valueOf(stats.overdueTasks));

                int dailyPct = TaskStatistics.percent(stats.dailyCompleted, stats.dailyTotal);
                tvDailySummary.setText(stats.dailyCompleted + " of " + stats.dailyTotal + " completed today (" + dailyPct + "%)");
                progressDaily.setProgressCompat(dailyPct, true);

                int weeklyPct = TaskStatistics.percent(stats.weeklyCompleted, stats.weeklyTotal);
                tvWeeklySummary.setText(stats.weeklyCompleted + " of " + stats.weeklyTotal + " completed in last 7 days (" + weeklyPct + "%)");
                progressWeekly.setProgressCompat(weeklyPct, true);

                int monthlyPct = TaskStatistics.percent(stats.monthlyCompleted, stats.monthlyTotal);
                tvMonthlySummary.setText(stats.monthlyCompleted + " of " + stats.monthlyTotal + " completed this month (" + monthlyPct + "%)");
                progressMonthly.setProgressCompat(monthlyPct, true);

                renderCategoryBreakdown(stats);
            });
        });
    }

    private void renderCategoryBreakdown(TaskStatistics stats) {
        layoutCategoryBreakdown.removeAllViews();
        if (stats.categoryCounts.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("No tasks recorded yet.");
            empty.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            layoutCategoryBreakdown.addView(empty);
            return;
        }

        for (Map.Entry<String, Integer> entry : stats.categoryCounts.entrySet()) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(0, 8, 0, 8);

            TextView label = new TextView(this);
            label.setText(entry.getKey() + ": " + entry.getValue() + " task(s)");
            label.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            label.setTextSize(14f);
            row.addView(label);

            LinearProgressIndicator bar = new LinearProgressIndicator(this);
            bar.setMax(100);
            bar.setProgress(TaskStatistics.percent(entry.getValue(), stats.totalTasks));
            bar.setTrackThickness(12);
            bar.setTrackCornerRadius(6);
            bar.setIndicatorColor(ContextCompat.getColor(this, R.color.color_primary));
            bar.setTrackColor(ContextCompat.getColor(this, R.color.bg_chip));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            lp.topMargin = 6;
            row.addView(bar, lp);

            layoutCategoryBreakdown.addView(row);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
