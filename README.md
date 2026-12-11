# Smart Task Manager

A complete, modular Android productivity application built with **Java**, **XML**, and **SQLite (`SQLiteOpenHelper`)**. Smart Task Manager helps users organize tasks into categories, prioritize work, track deadlines on a monthly calendar, receive local reminders, and monitor daily, weekly, and monthly productivity.

---

## Features

- **Modern Dashboard**: Displays Total, Pending, Completed, and Overdue task counts, overall completion percentage with progress bar, Today's Tasks, Upcoming Deadlines, and a Quick Add Task button.
- **Full Task Management**: Create, view, edit, delete (with confirmation), complete, and reopen tasks with title, description, category, priority, start/due dates, due time, reminder date/time, status, and optional notes.
- **Categories**: 7 built-in default categories (`Personal`, `Education`, `Work`, `Shopping`, `Health`, `Projects`, `Other`) plus full support for adding, editing, and deleting custom categories.
- **Priority Levels**: Color-coded indicators — High (Red), Medium (Orange), and Low (Green) — with priority-based sorting.
- **Local Reminders & Notifications**: Scheduled via `AlarmManager` and `BroadcastReceiver` with notification actions for **Snooze**, **Complete**, and **Dismiss**, plus automatic rescheduling on device reboot, time change, and time-zone change.
- **Task Calendar**: Interactive monthly calendar grid highlighting dates with tasks, selected-date task list, separate Overdue section, and Upcoming Deadlines.
- **Search, Filter & Sort**: Real-time title search; filter by category, priority, status, and due date (`Today`, `Upcoming`, `Overdue`); sort by deadline, priority, newest, or oldest.
- **Productivity Statistics**: Overall completion rate, Daily/Weekly/Monthly completion summaries, and per-category breakdown.
- **Settings**: Notification toggle, default reminder lead time, snooze duration, 12-hour/24-hour time format, Light/Dark theme, and Clear All Task Data with confirmation.

---

## Technologies Used

- **Language**: Java 17
- **UI**: Android XML Layouts, Material Components (`com.google.android.material:material:1.12.0`), `RecyclerView`, `ConstraintLayout`, `CardView`
- **Database**: Local SQLite via `SQLiteOpenHelper` (with foreign keys and transactions)
- **Background & Scheduling**: `ExecutorService`, `AlarmManager`, `BroadcastReceiver`, `NotificationManager`
- **Build System**: Gradle (`AGP 9.2.1`), `minSdk 26`, `targetSdk 36`, `compileSdk 37`

---

## Folder Structure

```text
SmartTaskManager/
├── app/
│   ├── build.gradle
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/example/smarttaskmanager/
│       │   │   ├── MainActivity.java
│       │   │   ├── TaskListActivity.java
│       │   │   ├── AddTaskActivity.java
│       │   │   ├── TaskDetailsActivity.java
│       │   │   ├── CalendarActivity.java
│       │   │   ├── StatisticsActivity.java
│       │   │   ├── SettingsActivity.java
│       │   │   ├── adapter/
│       │   │   │   ├── TaskAdapter.java
│       │   │   │   ├── CategoryAdapter.java
│       │   │   │   └── CalendarAdapter.java
│       │   │   ├── database/
│       │   │   │   └── DatabaseHelper.java
│       │   │   ├── model/
│       │   │   │   ├── Task.java
│       │   │   │   ├── Category.java
│       │   │   │   └── TaskReminder.java
│       │   │   ├── receiver/
│       │   │   │   ├── ReminderReceiver.java
│       │   │   │   ├── ReminderActionReceiver.java
│       │   │   │   └── BootReceiver.java
│       │   │   └── utils/
│       │   │       ├── AlarmScheduler.java
│       │   │       ├── BottomNavHelper.java
│       │   │       ├── CategoryDialogHelper.java
│       │   │       ├── DateUtils.java
│       │   │       ├── NotificationHelper.java
│       │   │       ├── TaskFilterSortHelper.java
│       │   │       ├── TaskStatistics.java
│       │   │       └── ThemeUtils.java
│       │   └── res/
│       │       ├── drawable/
│       │       ├── layout/
│       │       ├── menu/
│       │       ├── values/
│       │       └── values-night/
│       ├── test/java/com/example/smarttaskmanager/
│       └── androidTest/java/com/example/smarttaskmanager/
├── build.gradle
├── settings.gradle
└── README.md
```

---

## Installation & How to Run

1. Ensure **JDK 17+** and the **Android SDK** are installed.
2. Verify `local.properties` points to your Android SDK path:
   ```properties
   sdk.dir=C\:\\Users\\<YourUser>\\AppData\\Local\\Android\\Sdk
   ```
3. Build the debug APK from the project root:
   ```powershell
   .\gradlew.bat assembleDebug
   ```
4. Install onto a connected Android device or emulator:
   ```powershell
   .\gradlew.bat installDebug
   ```

---

## Database Schema

Managed by `DatabaseHelper` (`smart_task_manager.db`, foreign keys enabled):

- **`Categories`**: `category_id` (PK), `category_name` (UNIQUE), `is_default`
- **`Tasks`**: `task_id` (PK), `title`, `description`, `category_id` (FK -> `Categories`, `ON DELETE SET NULL`), `priority`, `start_date`, `due_date`, `due_time`, `reminder_datetime`, `status`, `notes`, `created_at`, `updated_at`
- **`TaskReminders`**: `reminder_id` (PK), `task_id` (FK -> `Tasks`, `ON DELETE CASCADE`, UNIQUE), `reminder_datetime`, `is_enabled`, `is_completed`
- **`Settings`**: `setting_id` (PK), `setting_name` (UNIQUE), `setting_value`

---

## Reminder Architecture

1. `AlarmScheduler` cancels any existing alarm for the `taskId` before scheduling a new one to prevent duplicate notifications.
2. On Android 12+ (`API 31+`), `AlarmScheduler` checks `AlarmManager.canScheduleExactAlarms()` and falls back safely to `setAndAllowWhileIdle(...)` if exact alarm permission is not granted.
3. `ReminderReceiver` handles the alarm broadcast and delegates to `NotificationHelper` (using a deterministic notification ID per task and `PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE`).
4. `ReminderActionReceiver` handles **Snooze** (reschedules using the configured snooze duration), **Complete** (marks task completed and cancels reminder), and **Dismiss**.
5. `BootReceiver` listens for `BOOT_COMPLETED`, `TIME_SET`, and `TIMEZONE_CHANGED` to reschedule pending enabled reminders.

> **Note**: Exact alarm and background notification delivery may still be deferred by aggressive OEM battery-optimization settings or Doze mode.

---

## Permissions Required

- `android.permission.POST_NOTIFICATIONS` (requested at runtime on Android 13+)
- `android.permission.SCHEDULE_EXACT_ALARM` (Android 12+ exact reminder timing)
- `android.permission.RECEIVE_BOOT_COMPLETED` (rescheduling reminders after device reboot)

---

## Testing Instructions

- **Run JVM Unit Tests**:
  ```powershell
  .\gradlew.bat testDebugUnitTest
  ```
- **Run Android Instrumented Tests** (requires a connected device or running emulator):
  ```powershell
  .\gradlew.bat connectedDebugAndroidTest
  ```

---

## Screenshots

_Add screenshots of the Dashboard, Task List, Add Task, Calendar, Statistics, and Settings screens here after running on your device or emulator._
