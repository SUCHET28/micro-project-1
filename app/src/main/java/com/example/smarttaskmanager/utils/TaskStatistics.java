package com.example.smarttaskmanager.utils;

import com.example.smarttaskmanager.model.Task;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Computes productivity metrics and category breakdowns from a list of tasks.
 */
public class TaskStatistics {
    public int totalTasks;
    public int pendingTasks;
    public int inProgressTasks;
    public int completedTasks;
    public int overdueTasks;
    public int completionPercentage;

    public int dailyTotal;
    public int dailyCompleted;
    public int weeklyTotal;
    public int weeklyCompleted;
    public int monthlyTotal;
    public int monthlyCompleted;

    public final Map<String, Integer> categoryCounts = new LinkedHashMap<>();

    public static TaskStatistics compute(List<Task> tasks) {
        TaskStatistics stats = new TaskStatistics();
        if (tasks == null || tasks.isEmpty()) {
            return stats;
        }

        String today = DateUtils.todayDate();
        String weekStart = DateUtils.addDays(today, -6);
        String monthPrefix = DateUtils.currentMonthPrefix();

        stats.totalTasks = tasks.size();

        for (Task task : tasks) {
            boolean completed = task.isCompleted();
            if (completed) {
                stats.completedTasks++;
            } else {
                stats.pendingTasks++;
                if (Task.STATUS_IN_PROGRESS.equals(task.getStatus())) {
                    stats.inProgressTasks++;
                }
                if (DateUtils.isOverdue(task)) {
                    stats.overdueTasks++;
                }
            }

            String dueDate = task.getDueDate();
            if (dueDate != null) {
                if (dueDate.equals(today)) {
                    stats.dailyTotal++;
                    if (completed) stats.dailyCompleted++;
                }
                if (dueDate.compareTo(weekStart) >= 0 && dueDate.compareTo(today) <= 0) {
                    stats.weeklyTotal++;
                    if (completed) stats.weeklyCompleted++;
                }
                if (dueDate.startsWith(monthPrefix)) {
                    stats.monthlyTotal++;
                    if (completed) stats.monthlyCompleted++;
                }
            }

            String cat = task.getCategoryName() != null ? task.getCategoryName() : "Other";
            Integer existing = stats.categoryCounts.get(cat);
            stats.categoryCounts.put(cat, (existing != null ? existing : 0) + 1);
        }

        stats.completionPercentage = Math.round((stats.completedTasks * 100f) / stats.totalTasks);
        return stats;
    }

    public static int percent(int part, int whole) {
        if (whole <= 0) return 0;
        return Math.round((part * 100f) / whole);
    }
}
