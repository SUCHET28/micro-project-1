package com.example.smarttaskmanager;

import com.example.smarttaskmanager.model.Task;
import com.example.smarttaskmanager.utils.DateUtils;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DateUtilsTest {

    @Test
    public void formatDisplayTime_respects12hAnd24h() {
        assertEquals("14:30", DateUtils.formatDisplayTime("14:30", true));
        assertEquals("02:30 PM", DateUtils.formatDisplayTime("14:30", false));
    }

    @Test
    public void isOverdue_respectsCompletionAndDate() {
        String yesterday = DateUtils.addDays(DateUtils.todayDate(), -1);
        String tomorrow = DateUtils.addDays(DateUtils.todayDate(), 1);

        Task overdueTask = new Task();
        overdueTask.setDueDate(yesterday);
        overdueTask.setStatus(Task.STATUS_PENDING);
        assertTrue(DateUtils.isOverdue(overdueTask));

        overdueTask.setStatus(Task.STATUS_COMPLETED);
        assertFalse(DateUtils.isOverdue(overdueTask));

        Task futureTask = new Task();
        futureTask.setDueDate(tomorrow);
        futureTask.setStatus(Task.STATUS_PENDING);
        assertFalse(DateUtils.isOverdue(futureTask));
    }

    @Test
    public void parseDateTimeMillis_validAndInvalid() {
        assertTrue(DateUtils.parseDateTimeMillis("2026-12-25 09:30") > 0);
        assertEquals(-1L, DateUtils.parseDateTimeMillis("invalid-date"));
    }
}
