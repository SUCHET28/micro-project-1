package com.example.smarttaskmanager;

import com.example.smarttaskmanager.model.Task;
import com.example.smarttaskmanager.utils.DateUtils;
import com.example.smarttaskmanager.utils.TaskStatistics;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class TaskStatisticsTest {

    @Test
    public void compute_emptyList_returnsZeros() {
        TaskStatistics stats = TaskStatistics.compute(new ArrayList<>());
        assertEquals(0, stats.totalTasks);
        assertEquals(0, stats.completedTasks);
        assertEquals(0, stats.pendingTasks);
        assertEquals(0, stats.overdueTasks);
        assertEquals(0, stats.completionPercentage);
    }

    @Test
    public void compute_mixedTasks_calculatesPercentageOverdueAndCategories() {
        String today = DateUtils.todayDate();
        String yesterday = DateUtils.addDays(today, -1);
        String tomorrow = DateUtils.addDays(today, 1);

        List<Task> tasks = new ArrayList<>();

        Task t1 = new Task();
        t1.setTitle("Submit report");
        t1.setCategoryName("Work");
        t1.setDueDate(today);
        t1.setStatus(Task.STATUS_COMPLETED);
        tasks.add(t1);

        Task t2 = new Task();
        t2.setTitle("Overdue bill");
        t2.setCategoryName("Personal");
        t2.setDueDate(yesterday);
        t2.setStatus(Task.STATUS_PENDING);
        tasks.add(t2);

        Task t3 = new Task();
        t3.setTitle("Study algorithms");
        t3.setCategoryName("Education");
        t3.setDueDate(tomorrow);
        t3.setStatus(Task.STATUS_IN_PROGRESS);
        tasks.add(t3);

        Task t4 = new Task();
        t4.setTitle("Team sync");
        t4.setCategoryName("Work");
        t4.setDueDate(today);
        t4.setStatus(Task.STATUS_COMPLETED);
        tasks.add(t4);

        TaskStatistics stats = TaskStatistics.compute(tasks);

        assertEquals(4, stats.totalTasks);
        assertEquals(2, stats.completedTasks);
        assertEquals(2, stats.pendingTasks);
        assertEquals(1, stats.inProgressTasks);
        assertEquals(1, stats.overdueTasks);
        assertEquals(50, stats.completionPercentage);

        assertEquals(2, stats.dailyTotal);
        assertEquals(2, stats.dailyCompleted);
        assertEquals(Integer.valueOf(2), stats.categoryCounts.get("Work"));
        assertEquals(Integer.valueOf(1), stats.categoryCounts.get("Personal"));
        assertEquals(Integer.valueOf(1), stats.categoryCounts.get("Education"));
    }
}
