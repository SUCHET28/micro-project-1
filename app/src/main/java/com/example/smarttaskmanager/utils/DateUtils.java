package com.example.smarttaskmanager.utils;

import com.example.smarttaskmanager.model.Task;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Central date and time formatting/comparison helpers.
 * Storage format:
 *   Date: yyyy-MM-dd
 *   Time: HH:mm
 *   DateTime: yyyy-MM-dd HH:mm
 */
public final class DateUtils {
    public static final String DATE_FORMAT = "yyyy-MM-dd";
    public static final String TIME_FORMAT_24 = "HH:mm";
    public static final String TIME_FORMAT_12 = "hh:mm a";
    public static final String DATETIME_FORMAT = "yyyy-MM-dd HH:mm";
    public static final String TIMESTAMP_FORMAT = "yyyy-MM-dd HH:mm:ss";

    private DateUtils() {
    }

    public static String todayDate() {
        return new SimpleDateFormat(DATE_FORMAT, Locale.US).format(new Date());
    }

    public static String nowTimestamp() {
        return new SimpleDateFormat(TIMESTAMP_FORMAT, Locale.US).format(new Date());
    }

    public static String formatDate(int year, int monthZeroBased, int day) {
        Calendar cal = Calendar.getInstance();
        cal.set(year, monthZeroBased, day, 0, 0, 0);
        return new SimpleDateFormat(DATE_FORMAT, Locale.US).format(cal.getTime());
    }

    public static String formatTime24(int hourOfDay, int minute) {
        return String.format(Locale.US, "%02d:%02d", hourOfDay, minute);
    }

    public static String formatDisplayTime(String time24, boolean use24Hour) {
        if (time24 == null || time24.trim().isEmpty()) {
            return "";
        }
        if (use24Hour) {
            return time24;
        }
        try {
            SimpleDateFormat inFmt = new SimpleDateFormat(TIME_FORMAT_24, Locale.US);
            SimpleDateFormat outFmt = new SimpleDateFormat(TIME_FORMAT_12, Locale.US);
            Date d = inFmt.parse(time24);
            return d != null ? outFmt.format(d) : time24;
        } catch (ParseException e) {
            return time24;
        }
    }

    public static String formatDisplayDateTime(String dateTime, boolean use24Hour) {
        if (dateTime == null || dateTime.trim().isEmpty()) {
            return "";
        }
        String[] parts = dateTime.trim().split(" ");
        if (parts.length == 2) {
            return parts[0] + " " + formatDisplayTime(parts[1], use24Hour);
        }
        return dateTime;
    }

    public static long parseDateTimeMillis(String dateTimeStr) {
        if (dateTimeStr == null || dateTimeStr.trim().isEmpty()) {
            return -1L;
        }
        try {
            SimpleDateFormat sdf = new SimpleDateFormat(DATETIME_FORMAT, Locale.US);
            sdf.setLenient(false);
            Date date = sdf.parse(dateTimeStr.trim());
            return date != null ? date.getTime() : -1L;
        } catch (ParseException e) {
            return -1L;
        }
    }

    public static String formatMillisToDateTime(long millis) {
        return new SimpleDateFormat(DATETIME_FORMAT, Locale.US).format(new Date(millis));
    }

    public static boolean isOverdue(Task task) {
        if (task == null || task.isCompleted()) {
            return false;
        }
        String dueDate = task.getDueDate();
        if (dueDate == null || dueDate.trim().isEmpty()) {
            return false;
        }
        String dueTime = task.getDueTime();
        String target = (dueTime != null && !dueTime.trim().isEmpty())
                ? dueDate.trim() + " " + dueTime.trim()
                : dueDate.trim() + " 23:59";
        long dueMillis = parseDateTimeMillis(target);
        return dueMillis > 0 && dueMillis < System.currentTimeMillis();
    }

    public static String addDays(String baseDate, int days) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat(DATE_FORMAT, Locale.US);
            Date d = sdf.parse(baseDate);
            if (d == null) return baseDate;
            Calendar cal = Calendar.getInstance();
            cal.setTime(d);
            cal.add(Calendar.DAY_OF_YEAR, days);
            return sdf.format(cal.getTime());
        } catch (ParseException e) {
            return baseDate;
        }
    }

    public static String currentMonthPrefix() {
        return new SimpleDateFormat("yyyy-MM", Locale.US).format(new Date());
    }
}
