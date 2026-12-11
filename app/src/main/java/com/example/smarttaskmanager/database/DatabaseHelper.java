package com.example.smarttaskmanager.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.smarttaskmanager.model.Category;
import com.example.smarttaskmanager.model.Task;
import com.example.smarttaskmanager.model.TaskReminder;
import com.example.smarttaskmanager.utils.DateUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * SQLiteOpenHelper managing Tasks, Categories, TaskReminders, and Settings tables.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    public static final String DATABASE_NAME = "smart_task_manager.db";
    public static final int DATABASE_VERSION = 1;

    // Table Names
    public static final String TABLE_TASKS = "Tasks";
    public static final String TABLE_CATEGORIES = "Categories";
    public static final String TABLE_REMINDERS = "TaskReminders";
    public static final String TABLE_SETTINGS = "Settings";

    // Tasks Columns
    public static final String COL_TASK_ID = "task_id";
    public static final String COL_TITLE = "title";
    public static final String COL_DESCRIPTION = "description";
    public static final String COL_CATEGORY_ID = "category_id";
    public static final String COL_PRIORITY = "priority";
    public static final String COL_START_DATE = "start_date";
    public static final String COL_DUE_DATE = "due_date";
    public static final String COL_DUE_TIME = "due_time";
    public static final String COL_REMINDER_DATETIME = "reminder_datetime";
    public static final String COL_STATUS = "status";
    public static final String COL_NOTES = "notes";
    public static final String COL_CREATED_AT = "created_at";
    public static final String COL_UPDATED_AT = "updated_at";

    // Categories Columns
    public static final String COL_CATEGORY_NAME = "category_name";
    public static final String COL_IS_DEFAULT = "is_default";

    // TaskReminders Columns
    public static final String COL_REMINDER_ID = "reminder_id";
    public static final String COL_IS_ENABLED = "is_enabled";
    public static final String COL_IS_COMPLETED = "is_completed";

    // Settings Columns
    public static final String COL_SETTING_ID = "setting_id";
    public static final String COL_SETTING_NAME = "setting_name";
    public static final String COL_SETTING_VALUE = "setting_value";

    // Setting Keys
    public static final String SETTING_NOTIFICATIONS_ENABLED = "notifications_enabled";
    public static final String SETTING_DEFAULT_REMINDER_MINUTES = "default_reminder_minutes";
    public static final String SETTING_SNOOZE_MINUTES = "snooze_minutes";
    public static final String SETTING_USE_24H_FORMAT = "use_24h_format";
    public static final String SETTING_DARK_THEME = "dark_theme";

    private static volatile DatabaseHelper instance;

    public static DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            synchronized (DatabaseHelper.class) {
                if (instance == null) {
                    instance = new DatabaseHelper(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_CATEGORIES + " ("
                + COL_CATEGORY_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_CATEGORY_NAME + " TEXT NOT NULL UNIQUE, "
                + COL_IS_DEFAULT + " INTEGER NOT NULL DEFAULT 0)");

        db.execSQL("CREATE TABLE " + TABLE_TASKS + " ("
                + COL_TASK_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_TITLE + " TEXT NOT NULL, "
                + COL_DESCRIPTION + " TEXT, "
                + COL_CATEGORY_ID + " INTEGER, "
                + COL_PRIORITY + " TEXT NOT NULL DEFAULT 'Medium', "
                + COL_START_DATE + " TEXT, "
                + COL_DUE_DATE + " TEXT NOT NULL, "
                + COL_DUE_TIME + " TEXT, "
                + COL_REMINDER_DATETIME + " TEXT, "
                + COL_STATUS + " TEXT NOT NULL DEFAULT 'Pending', "
                + COL_NOTES + " TEXT, "
                + COL_CREATED_AT + " TEXT NOT NULL, "
                + COL_UPDATED_AT + " TEXT NOT NULL, "
                + "FOREIGN KEY(" + COL_CATEGORY_ID + ") REFERENCES "
                + TABLE_CATEGORIES + "(" + COL_CATEGORY_ID + ") ON DELETE SET NULL)");

        db.execSQL("CREATE TABLE " + TABLE_REMINDERS + " ("
                + COL_REMINDER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_TASK_ID + " INTEGER NOT NULL UNIQUE, "
                + COL_REMINDER_DATETIME + " TEXT NOT NULL, "
                + COL_IS_ENABLED + " INTEGER NOT NULL DEFAULT 1, "
                + COL_IS_COMPLETED + " INTEGER NOT NULL DEFAULT 0, "
                + "FOREIGN KEY(" + COL_TASK_ID + ") REFERENCES "
                + TABLE_TASKS + "(" + COL_TASK_ID + ") ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE " + TABLE_SETTINGS + " ("
                + COL_SETTING_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_SETTING_NAME + " TEXT NOT NULL UNIQUE, "
                + COL_SETTING_VALUE + " TEXT NOT NULL)");

        seedDefaultCategories(db);
        seedDefaultSettings(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Safe upgrade path for future schema versions without dropping user data unnecessarily
        if (oldVersion < newVersion) {
            seedDefaultCategories(db);
            seedDefaultSettings(db);
        }
    }

    private void seedDefaultCategories(SQLiteDatabase db) {
        String[] defaults = {"Personal", "Education", "Work", "Shopping", "Health", "Projects", "Other"};
        for (String name : defaults) {
            ContentValues cv = new ContentValues();
            cv.put(COL_CATEGORY_NAME, name);
            cv.put(COL_IS_DEFAULT, 1);
            db.insertWithOnConflict(TABLE_CATEGORIES, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
        }
    }

    private void seedDefaultSettings(SQLiteDatabase db) {
        insertSettingIfMissing(db, SETTING_NOTIFICATIONS_ENABLED, "true");
        insertSettingIfMissing(db, SETTING_DEFAULT_REMINDER_MINUTES, "15");
        insertSettingIfMissing(db, SETTING_SNOOZE_MINUTES, "10");
        insertSettingIfMissing(db, SETTING_USE_24H_FORMAT, "false");
        insertSettingIfMissing(db, SETTING_DARK_THEME, "false");
    }

    private void insertSettingIfMissing(SQLiteDatabase db, String key, String value) {
        ContentValues cv = new ContentValues();
        cv.put(COL_SETTING_NAME, key);
        cv.put(COL_SETTING_VALUE, value);
        db.insertWithOnConflict(TABLE_SETTINGS, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
    }

    // ==================== TASK CRUD ====================

    public long insertTask(Task task) {
        if (task == null || task.getTitle() == null || task.getTitle().trim().isEmpty()
                || task.getDueDate() == null || task.getDueDate().trim().isEmpty()) {
            throw new IllegalArgumentException("Task title and due date are required.");
        }

        SQLiteDatabase db = getWritableDatabase();
        long taskId = -1;
        String now = DateUtils.nowTimestamp();

        db.beginTransaction();
        try {
            ContentValues cv = buildTaskValues(task);
            cv.put(COL_CREATED_AT, now);
            cv.put(COL_UPDATED_AT, now);
            taskId = db.insertOrThrow(TABLE_TASKS, null, cv);
            task.setTaskId(taskId);
            task.setCreatedAt(now);
            task.setUpdatedAt(now);

            syncTaskReminderInTx(db, task);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return taskId;
    }

    public int updateTask(Task task) {
        if (task == null || task.getTaskId() <= 0 || task.getTitle() == null
                || task.getTitle().trim().isEmpty() || task.getDueDate() == null
                || task.getDueDate().trim().isEmpty()) {
            throw new IllegalArgumentException("Valid task ID, title, and due date are required.");
        }

        SQLiteDatabase db = getWritableDatabase();
        int rows;
        String now = DateUtils.nowTimestamp();

        db.beginTransaction();
        try {
            ContentValues cv = buildTaskValues(task);
            cv.put(COL_UPDATED_AT, now);
            rows = db.update(TABLE_TASKS, cv, COL_TASK_ID + "=?",
                    new String[]{String.valueOf(task.getTaskId())});
            task.setUpdatedAt(now);

            syncTaskReminderInTx(db, task);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return rows;
    }

    public int updateTaskStatus(long taskId, String newStatus) {
        SQLiteDatabase db = getWritableDatabase();
        int rows;
        String now = DateUtils.nowTimestamp();

        db.beginTransaction();
        try {
            ContentValues cv = new ContentValues();
            cv.put(COL_STATUS, newStatus);
            cv.put(COL_UPDATED_AT, now);
            rows = db.update(TABLE_TASKS, cv, COL_TASK_ID + "=?",
                    new String[]{String.valueOf(taskId)});

            ContentValues remCv = new ContentValues();
            remCv.put(COL_IS_COMPLETED, Task.STATUS_COMPLETED.equals(newStatus) ? 1 : 0);
            db.update(TABLE_REMINDERS, remCv, COL_TASK_ID + "=?",
                    new String[]{String.valueOf(taskId)});

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return rows;
    }

    public int deleteTask(long taskId) {
        SQLiteDatabase db = getWritableDatabase();
        int rows;
        db.beginTransaction();
        try {
            db.delete(TABLE_REMINDERS, COL_TASK_ID + "=?", new String[]{String.valueOf(taskId)});
            rows = db.delete(TABLE_TASKS, COL_TASK_ID + "=?", new String[]{String.valueOf(taskId)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return rows;
    }

    public Task getTaskById(long taskId) {
        SQLiteDatabase db = getReadableDatabase();
        String sql = "SELECT t.*, c." + COL_CATEGORY_NAME
                + " FROM " + TABLE_TASKS + " t"
                + " LEFT JOIN " + TABLE_CATEGORIES + " c ON t." + COL_CATEGORY_ID + " = c." + COL_CATEGORY_ID
                + " WHERE t." + COL_TASK_ID + " = ?";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(taskId)})) {
            if (c.moveToFirst()) {
                return cursorToTask(c);
            }
        }
        return null;
    }

    public List<Task> getAllTasks() {
        List<Task> tasks = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String sql = "SELECT t.*, c." + COL_CATEGORY_NAME
                + " FROM " + TABLE_TASKS + " t"
                + " LEFT JOIN " + TABLE_CATEGORIES + " c ON t." + COL_CATEGORY_ID + " = c." + COL_CATEGORY_ID
                + " ORDER BY t." + COL_DUE_DATE + " ASC, t." + COL_DUE_TIME + " ASC";
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                tasks.add(cursorToTask(c));
            }
        }
        return tasks;
    }

    public List<Task> getTasksByDate(String date) {
        List<Task> tasks = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String sql = "SELECT t.*, c." + COL_CATEGORY_NAME
                + " FROM " + TABLE_TASKS + " t"
                + " LEFT JOIN " + TABLE_CATEGORIES + " c ON t." + COL_CATEGORY_ID + " = c." + COL_CATEGORY_ID
                + " WHERE t." + COL_DUE_DATE + " = ?"
                + " ORDER BY t." + COL_DUE_TIME + " ASC";
        try (Cursor c = db.rawQuery(sql, new String[]{date})) {
            while (c.moveToNext()) {
                tasks.add(cursorToTask(c));
            }
        }
        return tasks;
    }

    private ContentValues buildTaskValues(Task task) {
        ContentValues cv = new ContentValues();
        cv.put(COL_TITLE, task.getTitle().trim());
        cv.put(COL_DESCRIPTION, task.getDescription() != null ? task.getDescription().trim() : "");
        if (task.getCategoryId() > 0) {
            cv.put(COL_CATEGORY_ID, task.getCategoryId());
        } else {
            cv.putNull(COL_CATEGORY_ID);
        }
        cv.put(COL_PRIORITY, task.getPriority() != null ? task.getPriority() : Task.PRIORITY_MEDIUM);
        cv.put(COL_START_DATE, task.getStartDate() != null ? task.getStartDate() : "");
        cv.put(COL_DUE_DATE, task.getDueDate().trim());
        cv.put(COL_DUE_TIME, task.getDueTime() != null ? task.getDueTime() : "");
        cv.put(COL_REMINDER_DATETIME, task.getReminderDatetime() != null ? task.getReminderDatetime() : "");
        cv.put(COL_STATUS, task.getStatus() != null ? task.getStatus() : Task.STATUS_PENDING);
        cv.put(COL_NOTES, task.getNotes() != null ? task.getNotes().trim() : "");
        return cv;
    }

    private Task cursorToTask(Cursor c) {
        Task task = new Task();
        task.setTaskId(c.getLong(c.getColumnIndexOrThrow(COL_TASK_ID)));
        task.setTitle(c.getString(c.getColumnIndexOrThrow(COL_TITLE)));
        task.setDescription(c.getString(c.getColumnIndexOrThrow(COL_DESCRIPTION)));
        int catIdx = c.getColumnIndexOrThrow(COL_CATEGORY_ID);
        if (!c.isNull(catIdx)) {
            task.setCategoryId(c.getLong(catIdx));
        }
        int catNameIdx = c.getColumnIndex(COL_CATEGORY_NAME);
        if (catNameIdx != -1 && !c.isNull(catNameIdx)) {
            task.setCategoryName(c.getString(catNameIdx));
        } else {
            task.setCategoryName("Other");
        }
        task.setPriority(c.getString(c.getColumnIndexOrThrow(COL_PRIORITY)));
        task.setStartDate(c.getString(c.getColumnIndexOrThrow(COL_START_DATE)));
        task.setDueDate(c.getString(c.getColumnIndexOrThrow(COL_DUE_DATE)));
        task.setDueTime(c.getString(c.getColumnIndexOrThrow(COL_DUE_TIME)));
        task.setReminderDatetime(c.getString(c.getColumnIndexOrThrow(COL_REMINDER_DATETIME)));
        task.setStatus(c.getString(c.getColumnIndexOrThrow(COL_STATUS)));
        task.setNotes(c.getString(c.getColumnIndexOrThrow(COL_NOTES)));
        task.setCreatedAt(c.getString(c.getColumnIndexOrThrow(COL_CREATED_AT)));
        task.setUpdatedAt(c.getString(c.getColumnIndexOrThrow(COL_UPDATED_AT)));
        return task;
    }

    // ==================== TASK REMINDERS ====================

    private void syncTaskReminderInTx(SQLiteDatabase db, Task task) {
        String rem = task.getReminderDatetime();
        if (rem == null || rem.trim().isEmpty()) {
            db.delete(TABLE_REMINDERS, COL_TASK_ID + "=?", new String[]{String.valueOf(task.getTaskId())});
            return;
        }
        ContentValues cv = new ContentValues();
        cv.put(COL_TASK_ID, task.getTaskId());
        cv.put(COL_REMINDER_DATETIME, rem.trim());
        cv.put(COL_IS_ENABLED, 1);
        cv.put(COL_IS_COMPLETED, task.isCompleted() ? 1 : 0);
        db.insertWithOnConflict(TABLE_REMINDERS, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void updateReminderDatetime(long taskId, String newReminderDatetime) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues taskCv = new ContentValues();
            taskCv.put(COL_REMINDER_DATETIME, newReminderDatetime);
            taskCv.put(COL_UPDATED_AT, DateUtils.nowTimestamp());
            db.update(TABLE_TASKS, taskCv, COL_TASK_ID + "=?", new String[]{String.valueOf(taskId)});

            ContentValues remCv = new ContentValues();
            remCv.put(COL_TASK_ID, taskId);
            remCv.put(COL_REMINDER_DATETIME, newReminderDatetime);
            remCv.put(COL_IS_ENABLED, 1);
            remCv.put(COL_IS_COMPLETED, 0);
            db.insertWithOnConflict(TABLE_REMINDERS, null, remCv, SQLiteDatabase.CONFLICT_REPLACE);

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public List<TaskReminder> getEnabledPendingReminders() {
        List<TaskReminder> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_REMINDERS, null,
                COL_IS_ENABLED + "=1 AND " + COL_IS_COMPLETED + "=0",
                null, null, null, null)) {
            while (c.moveToNext()) {
                TaskReminder r = new TaskReminder(
                        c.getLong(c.getColumnIndexOrThrow(COL_REMINDER_ID)),
                        c.getLong(c.getColumnIndexOrThrow(COL_TASK_ID)),
                        c.getString(c.getColumnIndexOrThrow(COL_REMINDER_DATETIME)),
                        c.getInt(c.getColumnIndexOrThrow(COL_IS_ENABLED)) == 1,
                        c.getInt(c.getColumnIndexOrThrow(COL_IS_COMPLETED)) == 1
                );
                list.add(r);
            }
        }
        return list;
    }

    // ==================== CATEGORIES CRUD ====================

    public List<Category> getAllCategories() {
        List<Category> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_CATEGORIES, null, null, null, null, null,
                COL_IS_DEFAULT + " DESC, " + COL_CATEGORY_NAME + " ASC")) {
            while (c.moveToNext()) {
                list.add(new Category(
                        c.getLong(c.getColumnIndexOrThrow(COL_CATEGORY_ID)),
                        c.getString(c.getColumnIndexOrThrow(COL_CATEGORY_NAME)),
                        c.getInt(c.getColumnIndexOrThrow(COL_IS_DEFAULT)) == 1
                ));
            }
        }
        return list;
    }

    public long insertCategory(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Category name cannot be empty.");
        }
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_CATEGORY_NAME, name.trim());
        cv.put(COL_IS_DEFAULT, 0);
        return db.insertWithOnConflict(TABLE_CATEGORIES, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
    }

    public int updateCategory(long categoryId, String newName) {
        if (newName == null || newName.trim().isEmpty()) {
            throw new IllegalArgumentException("Category name cannot be empty.");
        }
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_CATEGORY_NAME, newName.trim());
        return db.update(TABLE_CATEGORIES, cv,
                COL_CATEGORY_ID + "=? AND " + COL_IS_DEFAULT + "=0",
                new String[]{String.valueOf(categoryId)});
    }

    public int deleteCustomCategory(long categoryId) {
        SQLiteDatabase db = getWritableDatabase();
        int rows = 0;
        db.beginTransaction();
        try {
            // Reassign tasks in this category to "Other"
            long otherId = -1;
            try (Cursor c = db.query(TABLE_CATEGORIES, new String[]{COL_CATEGORY_ID},
                    COL_CATEGORY_NAME + "=?", new String[]{"Other"}, null, null, null)) {
                if (c.moveToFirst()) {
                    otherId = c.getLong(0);
                }
            }
            ContentValues reassign = new ContentValues();
            if (otherId > 0) {
                reassign.put(COL_CATEGORY_ID, otherId);
            } else {
                reassign.putNull(COL_CATEGORY_ID);
            }
            db.update(TABLE_TASKS, reassign, COL_CATEGORY_ID + "=?",
                    new String[]{String.valueOf(categoryId)});

            rows = db.delete(TABLE_CATEGORIES,
                    COL_CATEGORY_ID + "=? AND " + COL_IS_DEFAULT + "=0",
                    new String[]{String.valueOf(categoryId)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return rows;
    }

    // ==================== SETTINGS CRUD ====================

    public String getSetting(String key, String defaultValue) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_SETTINGS, new String[]{COL_SETTING_VALUE},
                COL_SETTING_NAME + "=?", new String[]{key}, null, null, null)) {
            if (c.moveToFirst()) {
                return c.getString(0);
            }
        }
        return defaultValue;
    }

    public boolean getBooleanSetting(String key, boolean defaultValue) {
        String val = getSetting(key, String.valueOf(defaultValue));
        return Boolean.parseBoolean(val);
    }

    public int getIntSetting(String key, int defaultValue) {
        try {
            return Integer.parseInt(getSetting(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public void setSetting(String key, String value) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_SETTING_NAME, key);
        cv.put(COL_SETTING_VALUE, value);
        db.insertWithOnConflict(TABLE_SETTINGS, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    // ==================== CLEAR DATA ====================

    public void clearAllTaskData() {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(TABLE_REMINDERS, null, null);
            db.delete(TABLE_TASKS, null, null);
            db.delete(TABLE_CATEGORIES, COL_IS_DEFAULT + "=0", null);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }
}
