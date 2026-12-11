package com.example.smarttaskmanager;

import com.example.smarttaskmanager.model.Task;
import com.example.smarttaskmanager.utils.DateUtils;
import com.example.smarttaskmanager.utils.TaskFilterSortHelper;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class TaskFilterSortHelperTest {

    private List<Task> sampleTasks;
    private String today;
    private String yesterday;
    private String tomorrow;

    @Before
    public void setUp() {
        today = DateUtils.todayDate();
        yesterday = DateUtils.addDays(today, -1);
        tomorrow = DateUtils.addDays(today, 1);

        sampleTasks = new ArrayList<>();

        Task t1 = new Task();
        t1.setTaskId(1);
        t1.setTitle("Buy groceries");
        t1.setCategoryId(4);
        t1.setPriority(Task.PRIORITY_LOW);
        t1.setStatus(Task.STATUS_PENDING);
        t1.setDueDate(tomorrow);
        sampleTasks.add(t1);

        Task t2 = new Task();
        t2.setTaskId(2);
        t2.setTitle("Finish Android project");
        t2.setCategoryId(6);
        t2.setPriority(Task.PRIORITY_HIGH);
        t2.setStatus(Task.STATUS_IN_PROGRESS);
        t2.setDueDate(today);
        sampleTasks.add(t2);

        Task t3 = new Task();
        t3.setTaskId(3);
        t3.setTitle("Pay electricity bill");
        t3.setCategoryId(1);
        t3.setPriority(Task.PRIORITY_MEDIUM);
        t3.setStatus(Task.STATUS_PENDING);
        t3.setDueDate(yesterday);
        sampleTasks.add(t3);
    }

    @Test
    public void filterBySearchTitle_returnsMatching() {
        List<Task> res = TaskFilterSortHelper.filterAndSort(
                sampleTasks, "android", -1L, "All Priority", "All Status", "All Dates",
                TaskFilterSortHelper.SortOption.DEADLINE);
        assertEquals(1, res.size());
        assertEquals(2L, res.get(0).getTaskId());
    }

    @Test
    public void filterByCategoryPriorityStatusAndOverdue() {
        List<Task> overdue = TaskFilterSortHelper.filterAndSort(
                sampleTasks, "", -1L, "All Priority", "All Status", "Overdue",
                TaskFilterSortHelper.SortOption.DEADLINE);
        assertEquals(1, overdue.size());
        assertEquals(3L, overdue.get(0).getTaskId());

        List<Task> highPriority = TaskFilterSortHelper.filterAndSort(
                sampleTasks, "", 6L, Task.PRIORITY_HIGH, Task.STATUS_IN_PROGRESS, "Today",
                TaskFilterSortHelper.SortOption.DEADLINE);
        assertEquals(1, highPriority.size());
        assertEquals(2L, highPriority.get(0).getTaskId());
    }

    @Test
    public void sortByPriorityAndNewest() {
        List<Task> byPriority = TaskFilterSortHelper.filterAndSort(
                sampleTasks, "", -1L, "All Priority", "All Status", "All Dates",
                TaskFilterSortHelper.SortOption.PRIORITY);
        assertEquals(Task.PRIORITY_HIGH, byPriority.get(0).getPriority());
        assertEquals(Task.PRIORITY_MEDIUM, byPriority.get(1).getPriority());
        assertEquals(Task.PRIORITY_LOW, byPriority.get(2).getPriority());

        List<Task> byNewest = TaskFilterSortHelper.filterAndSort(
                sampleTasks, "", -1L, "All Priority", "All Status", "All Dates",
                TaskFilterSortHelper.SortOption.NEWEST);
        assertEquals(3L, byNewest.get(0).getTaskId());
        assertEquals(1L, byNewest.get(2).getTaskId());
    }
}
