package com.example.smarttaskmanager;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttaskmanager.adapter.CalendarAdapter;
import com.example.smarttaskmanager.adapter.TaskAdapter;
import com.example.smarttaskmanager.database.DatabaseHelper;
import com.example.smarttaskmanager.model.Task;
import com.example.smarttaskmanager.utils.AlarmScheduler;
import com.example.smarttaskmanager.utils.BottomNavHelper;
import com.example.smarttaskmanager.utils.DateUtils;
import com.example.smarttaskmanager.utils.ThemeUtils;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Calendar-based task view with month navigation, task date highlighting,
 * selected-date task list, overdue section, and upcoming deadlines.
 */
public class CalendarActivity extends AppCompatActivity implements TaskAdapter.OnTaskInteractionListener {

    private DatabaseHelper db;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private TextView tvMonthYear;
    private TextView tvSelectedDateTitle;
    private TextView tvEmptySelectedDate;
    private TextView tvOverdueHeader;

    private CalendarAdapter calendarAdapter;
    private TaskAdapter selectedDateAdapter;
    private TaskAdapter overdueAdapter;
    private TaskAdapter upcomingAdapter;

    private final Calendar displayedMonth = Calendar.getInstance();
    private String selectedDate = DateUtils.todayDate();
    private List<Task> allTasks = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtils.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calendar);

        db = DatabaseHelper.getInstance(this);
        displayedMonth.set(Calendar.DAY_OF_MONTH, 1);

        tvMonthYear = findViewById(R.id.tvMonthYear);
        tvSelectedDateTitle = findViewById(R.id.tvSelectedDateTitle);
        tvEmptySelectedDate = findViewById(R.id.tvEmptySelectedDate);
        tvOverdueHeader = findViewById(R.id.tvOverdueHeader);

        RecyclerView rvCalendarGrid = findViewById(R.id.rvCalendarGrid);
        rvCalendarGrid.setLayoutManager(new GridLayoutManager(this, 7));
        calendarAdapter = new CalendarAdapter(fullDate -> {
            selectedDate = fullDate;
            renderCalendarAndLists();
        });
        rvCalendarGrid.setAdapter(calendarAdapter);

        boolean use24h = db.getBooleanSetting(DatabaseHelper.SETTING_USE_24H_FORMAT, false);

        RecyclerView rvSelected = findViewById(R.id.rvSelectedDateTasks);
        rvSelected.setLayoutManager(new LinearLayoutManager(this));
        selectedDateAdapter = new TaskAdapter(this, use24h);
        rvSelected.setAdapter(selectedDateAdapter);

        RecyclerView rvOverdue = findViewById(R.id.rvOverdueTasks);
        rvOverdue.setLayoutManager(new LinearLayoutManager(this));
        overdueAdapter = new TaskAdapter(this, use24h);
        rvOverdue.setAdapter(overdueAdapter);

        RecyclerView rvUpcoming = findViewById(R.id.rvUpcomingCalendarTasks);
        rvUpcoming.setLayoutManager(new LinearLayoutManager(this));
        upcomingAdapter = new TaskAdapter(this, use24h);
        rvUpcoming.setAdapter(upcomingAdapter);

        findViewById(R.id.btnPrevMonth).setOnClickListener(v -> {
            displayedMonth.add(Calendar.MONTH, -1);
            renderCalendarAndLists();
        });

        findViewById(R.id.btnNextMonth).setOnClickListener(v -> {
            displayedMonth.add(Calendar.MONTH, 1);
            renderCalendarAndLists();
        });

        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        BottomNavHelper.setup(this, bottomNav, R.id.nav_calendar);
    }

    @Override
    protected void onResume() {
        super.onResume();
        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setSelectedItemId(R.id.nav_calendar);
        loadTasks();
    }

    private void loadTasks() {
        executor.execute(() -> {
            List<Task> loaded = db.getAllTasks();
            boolean use24h = db.getBooleanSetting(DatabaseHelper.SETTING_USE_24H_FORMAT, false);
            runOnUiThread(() -> {
                allTasks = loaded;
                selectedDateAdapter.setUse24HourFormat(use24h);
                overdueAdapter.setUse24HourFormat(use24h);
                upcomingAdapter.setUse24HourFormat(use24h);
                renderCalendarAndLists();
            });
        });
    }

    private void renderCalendarAndLists() {
        SimpleDateFormat monthFmt = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
        tvMonthYear.setText(monthFmt.format(displayedMonth.getTime()));
        tvSelectedDateTitle.setText("Tasks on " + selectedDate);

        Set<String> taskDates = new HashSet<>();
        List<Task> selectedList = new ArrayList<>();
        List<Task> overdueList = new ArrayList<>();
        List<Task> upcomingList = new ArrayList<>();
        String today = DateUtils.todayDate();

        for (Task t : allTasks) {
            if (t.getDueDate() != null && !t.getDueDate().isEmpty()) {
                taskDates.add(t.getDueDate());
                if (t.getDueDate().equals(selectedDate)) {
                    selectedList.add(t);
                }
                if (t.getDueDate().compareTo(today) > 0 && !t.isCompleted() && upcomingList.size() < 5) {
                    upcomingList.add(t);
                }
            }
            if (DateUtils.isOverdue(t)) {
                overdueList.add(t);
            }
        }

        List<CalendarAdapter.CalendarDay> gridDays = buildMonthDays(displayedMonth);
        calendarAdapter.updateCalendar(gridDays, taskDates, selectedDate, today);

        selectedDateAdapter.setTasks(selectedList);
        tvEmptySelectedDate.setVisibility(selectedList.isEmpty() ? View.VISIBLE : View.GONE);

        overdueAdapter.setTasks(overdueList);
        tvOverdueHeader.setVisibility(overdueList.isEmpty() ? View.GONE : View.VISIBLE);

        upcomingAdapter.setTasks(upcomingList);
    }

    private List<CalendarAdapter.CalendarDay> buildMonthDays(Calendar monthCal) {
        List<CalendarAdapter.CalendarDay> list = new ArrayList<>();
        Calendar cal = (Calendar) monthCal.clone();
        cal.set(Calendar.DAY_OF_MONTH, 1);

        int firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK); // 1 = Sun
        for (int i = 1; i < firstDayOfWeek; i++) {
            list.add(new CalendarAdapter.CalendarDay("", ""));
        }

        int maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        int year = cal.get(Calendar.YEAR);
        int month = cal.get(Calendar.MONTH);
        for (int day = 1; day <= maxDay; day++) {
            String fullDate = DateUtils.formatDate(year, month, day);
            list.add(new CalendarAdapter.CalendarDay(fullDate, String.valueOf(day)));
        }
        return list;
    }

    @Override
    public void onTaskClicked(Task task) {
        Intent intent = new Intent(this, TaskDetailsActivity.class);
        intent.putExtra(TaskDetailsActivity.EXTRA_TASK_ID, task.getTaskId());
        startActivity(intent);
    }

    @Override
    public void onTaskCompletionToggled(Task task, boolean isCompleted) {
        String newStatus = isCompleted ? Task.STATUS_COMPLETED : Task.STATUS_PENDING;
        executor.execute(() -> {
            db.updateTaskStatus(task.getTaskId(), newStatus);
            if (isCompleted) {
                AlarmScheduler.cancelReminder(this, task.getTaskId());
            } else {
                Task updated = db.getTaskById(task.getTaskId());
                if (updated != null) {
                    AlarmScheduler.scheduleTaskReminder(this, updated);
                }
            }
            loadTasks();
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
