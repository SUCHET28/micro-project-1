package com.example.smarttaskmanager.utils;

import com.example.smarttaskmanager.model.Task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Pure filtering and sorting logic for tasks, shared by TaskListActivity and unit tests.
 */
public final class TaskFilterSortHelper {

    public enum SortOption {
        DEADLINE,
        PRIORITY,
        NEWEST,
        OLDEST
    }

    private TaskFilterSortHelper() {
    }

    public static List<Task> filterAndSort(
            List<Task> source,
            String searchQuery,
            long categoryId,
            String priorityFilter,
            String statusFilter,
            String dateFilter,
            SortOption sortOption
    ) {
        List<Task> result = new ArrayList<>();
        if (source == null) {
            return result;
        }

        String query = searchQuery != null ? searchQuery.trim().toLowerCase(Locale.US) : "";
        String today = DateUtils.todayDate();

        for (Task task : source) {
            if (!query.isEmpty()) {
                String title = task.getTitle() != null ? task.getTitle().toLowerCase(Locale.US) : "";
                if (!title.contains(query)) continue;
            }
            if (categoryId > 0 && task.getCategoryId() != categoryId) {
                continue;
            }
            if (priorityFilter != null && !priorityFilter.startsWith("All")
                    && !priorityFilter.equals(task.getPriority())) {
                continue;
            }
            if (statusFilter != null && !statusFilter.startsWith("All")
                    && !statusFilter.equals(task.getStatus())) {
                continue;
            }
            if ("Today".equals(dateFilter)) {
                if (!today.equals(task.getDueDate())) continue;
            } else if ("Upcoming".equals(dateFilter)) {
                if (task.getDueDate() == null || task.getDueDate().compareTo(today) <= 0 || task.isCompleted()) {
                    continue;
                }
            } else if ("Overdue".equals(dateFilter)) {
                if (!DateUtils.isOverdue(task)) continue;
            }

            result.add(task);
        }

        if (sortOption != null) {
            Comparator<Task> comparator;
            switch (sortOption) {
                case PRIORITY:
                    comparator = (a, b) -> {
                        int cmp = Integer.compare(b.getPriorityWeight(), a.getPriorityWeight());
                        if (cmp != 0) return cmp;
                        return safeStr(a.getDueDate()).compareTo(safeStr(b.getDueDate()));
                    };
                    break;
                case NEWEST:
                    comparator = (a, b) -> Long.compare(b.getTaskId(), a.getTaskId());
                    break;
                case OLDEST:
                    comparator = (a, b) -> Long.compare(a.getTaskId(), b.getTaskId());
                    break;
                case DEADLINE:
                default:
                    comparator = (a, b) -> {
                        String da = safeStr(a.getDueDate()) + " " + safeStr(a.getDueTime());
                        String dbStr = safeStr(b.getDueDate()) + " " + safeStr(b.getDueTime());
                        return da.compareTo(dbStr);
                    };
                    break;
            }
            result.sort(comparator);
        }

        return result;
    }

    private static String safeStr(String s) {
        return s != null ? s : "";
    }
}
