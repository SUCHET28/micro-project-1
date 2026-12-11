package com.example.smarttaskmanager;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttaskmanager.adapter.TaskAdapter;
import com.example.smarttaskmanager.database.DatabaseHelper;
import com.example.smarttaskmanager.model.Category;
import com.example.smarttaskmanager.model.Task;
import com.example.smarttaskmanager.utils.AlarmScheduler;
import com.example.smarttaskmanager.utils.BottomNavHelper;
import com.example.smarttaskmanager.utils.CategoryDialogHelper;
import com.example.smarttaskmanager.utils.DateUtils;
import com.example.smarttaskmanager.utils.TaskFilterSortHelper;
import com.example.smarttaskmanager.utils.ThemeUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Full task list screen supporting search by title, category chips,
 * priority/status/date filtering, sorting, and category management.
 */
public class TaskListActivity extends AppCompatActivity implements TaskAdapter.OnTaskInteractionListener {

    private DatabaseHelper db;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private TextInputEditText etSearch;
    private ChipGroup chipGroupCategory;
    private Spinner spinnerPriority;
    private Spinner spinnerStatus;
    private Spinner spinnerDate;
    private TextView tvEmptyTasks;
    private TaskAdapter adapter;

    private List<Task> allTasks = new ArrayList<>();
    private long selectedCategoryId = -1L; // -1 = All
    private String searchQuery = "";
    private String selectedPriority = "All Priority";
    private String selectedStatus = "All Status";
    private String selectedDateFilter = "All Dates";
    private TaskFilterSortHelper.SortOption currentSort = TaskFilterSortHelper.SortOption.DEADLINE;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtils.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_task_list);

        db = DatabaseHelper.getInstance(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_sort) {
                showSortDialog();
                return true;
            } else if (id == R.id.action_manage_categories) {
                CategoryDialogHelper.showManageCategoriesDialog(this, this::refreshCategoriesAndTasks);
                return true;
            }
            return false;
        });

        etSearch = findViewById(R.id.etSearch);
        chipGroupCategory = findViewById(R.id.chipGroupCategory);
        spinnerPriority = findViewById(R.id.spinnerFilterPriority);
        spinnerStatus = findViewById(R.id.spinnerFilterStatus);
        spinnerDate = findViewById(R.id.spinnerFilterDate);
        tvEmptyTasks = findViewById(R.id.tvEmptyTasks);

        RecyclerView rvTasks = findViewById(R.id.rvTasks);
        rvTasks.setLayoutManager(new LinearLayoutManager(this));
        boolean use24h = db.getBooleanSetting(DatabaseHelper.SETTING_USE_24H_FORMAT, false);
        adapter = new TaskAdapter(this, use24h);
        rvTasks.setAdapter(adapter);

        setupFilterSpinners();
        setupSearch();

        findViewById(R.id.fabAddTask).setOnClickListener(v ->
                startActivity(new Intent(this, AddTaskActivity.class)));

        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        BottomNavHelper.setup(this, bottomNav, R.id.nav_tasks);
    }

    @Override
    protected void onResume() {
        super.onResume();
        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setSelectedItemId(R.id.nav_tasks);
        refreshCategoriesAndTasks();
    }

    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString().trim() : "";
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });
    }

    private void setupFilterSpinners() {
        String[] priorities = {"All Priority", Task.PRIORITY_HIGH, Task.PRIORITY_MEDIUM, Task.PRIORITY_LOW};
        String[] statuses = {"All Status", Task.STATUS_PENDING, Task.STATUS_IN_PROGRESS, Task.STATUS_COMPLETED};
        String[] dates = {"All Dates", "Today", "Upcoming", "Overdue"};

        spinnerPriority.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, priorities));
        spinnerStatus.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, statuses));
        spinnerDate.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, dates));

        AdapterView.OnItemSelectedListener listener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedPriority = (String) spinnerPriority.getSelectedItem();
                selectedStatus = (String) spinnerStatus.getSelectedItem();
                selectedDateFilter = (String) spinnerDate.getSelectedItem();
                applyFilters();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        };

        spinnerPriority.setOnItemSelectedListener(listener);
        spinnerStatus.setOnItemSelectedListener(listener);
        spinnerDate.setOnItemSelectedListener(listener);
    }

    private void refreshCategoriesAndTasks() {
        executor.execute(() -> {
            List<Category> categories = db.getAllCategories();
            List<Task> tasks = db.getAllTasks();
            boolean use24h = db.getBooleanSetting(DatabaseHelper.SETTING_USE_24H_FORMAT, false);

            runOnUiThread(() -> {
                buildCategoryChips(categories);
                allTasks = tasks;
                adapter.setUse24HourFormat(use24h);
                applyFilters();
            });
        });
    }

    private void buildCategoryChips(List<Category> categories) {
        chipGroupCategory.setOnCheckedStateChangeListener(null);
        chipGroupCategory.removeAllViews();

        Chip allChip = createCategoryChip("All", -1L);
        chipGroupCategory.addView(allChip);
        if (selectedCategoryId == -1L) {
            allChip.setChecked(true);
        }

        for (Category cat : categories) {
            Chip chip = createCategoryChip(cat.getCategoryName(), cat.getCategoryId());
            chipGroupCategory.addView(chip);
            if (cat.getCategoryId() == selectedCategoryId) {
                chip.setChecked(true);
            }
        }

        chipGroupCategory.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                selectedCategoryId = -1L;
            } else {
                View checked = group.findViewById(checkedIds.get(0));
                if (checked != null && checked.getTag() instanceof Long) {
                    selectedCategoryId = (Long) checked.getTag();
                }
            }
            applyFilters();
        });
    }

    private Chip createCategoryChip(String text, long categoryId) {
        Chip chip = new Chip(this);
        chip.setText(text);
        chip.setCheckable(true);
        chip.setTag(categoryId);
        return chip;
    }

    private void applyFilters() {
        List<Task> filtered = TaskFilterSortHelper.filterAndSort(
                allTasks,
                searchQuery,
                selectedCategoryId,
                selectedPriority,
                selectedStatus,
                selectedDateFilter,
                currentSort
        );
        adapter.setTasks(filtered);
        tvEmptyTasks.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showSortDialog() {
        String[] options = {"Deadline (Earliest first)", "Priority (High to Low)", "Newest first", "Oldest first"};
        int checkedItem = currentSort.ordinal();
        new AlertDialog.Builder(this)
                .setTitle(R.string.sort_by)
                .setSingleChoiceItems(options, checkedItem, (dialog, which) -> {
                    currentSort = TaskFilterSortHelper.SortOption.values()[which];
                    applyFilters();
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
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
            refreshCategoriesAndTasks();
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
