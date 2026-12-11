package com.example.smarttaskmanager.model;

/**
 * Represents a scheduled reminder entry in TaskReminders.
 */
public class TaskReminder {
    private long reminderId;
    private long taskId;
    private String reminderDatetime;
    private boolean isEnabled;
    private boolean isCompleted;

    public TaskReminder() {
    }

    public TaskReminder(long reminderId, long taskId, String reminderDatetime, boolean isEnabled, boolean isCompleted) {
        this.reminderId = reminderId;
        this.taskId = taskId;
        this.reminderDatetime = reminderDatetime;
        this.isEnabled = isEnabled;
        this.isCompleted = isCompleted;
    }

    public long getReminderId() {
        return reminderId;
    }

    public void setReminderId(long reminderId) {
        this.reminderId = reminderId;
    }

    public long getTaskId() {
        return taskId;
    }

    public void setTaskId(long taskId) {
        this.taskId = taskId;
    }

    public String getReminderDatetime() {
        return reminderDatetime;
    }

    public void setReminderDatetime(String reminderDatetime) {
        this.reminderDatetime = reminderDatetime;
    }

    public boolean isEnabled() {
        return isEnabled;
    }

    public void setEnabled(boolean enabled) {
        isEnabled = enabled;
    }

    public boolean isCompleted() {
        return isCompleted;
    }

    public void setCompleted(boolean completed) {
        isCompleted = completed;
    }
}
