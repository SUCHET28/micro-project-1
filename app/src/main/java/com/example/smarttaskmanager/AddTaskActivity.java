package com.example.smarttaskmanager;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.smarttaskmanager.database.DatabaseHelper;
import com.example.smarttaskmanager.model.Category;
import com.example.smarttaskmanager.model.Task;
import com.example.smarttaskmanager.utils.AlarmScheduler;
import com.example.smarttaskmanager.utils.CategoryDialogHelper;
import com.example.smarttaskmanager.utils.DateUtils;
import com.example.smarttaskmanager.utils.ThemeUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Screen for creating a new task or editing an existing task.
 */
public class AddTaskActivity extends AppCompatActivity {

    public static final String EXTRA_TASK_ID = "extra_task_id";

    private DatabaseHelper db;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private TextInputLayout tilTitle;
    private TextInputEditText etTitle;
    private TextInputEditText etDescription;
    private TextInputEditText etNotes;
    private Spinner spinnerCategory;
    private Spinner spinnerStatus;
    private RadioGroup rgPriority;
    private MaterialButton btnStartDate;
    private MaterialButton btnDueDate;
    private MaterialButton btnDueTime;
    private MaterialSwitch switchReminder;
    private LinearLayout layoutReminderPickers;
    private MaterialButton btnReminderDate;
    private MaterialButton btnReminderTime;

    private List<Category> categories = new ArrayList<>();
    private final String[] statuses = {Task.STATUS_PENDING, Task.STATUS_IN_PROGRESS, Task.STATUS_COMPLETED};

    private long editingTaskId = -1L;
    private Task existingTask = null;

    private String selectedStartDate = "";
    private String selectedDueDate = "";
    private String selectedDueTime = "";
    private String selectedReminderDate = "";
    private String selectedReminderTime = "";
    private boolean use24hFormat = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtils.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_task);

        db = DatabaseHelper.getInstance(this);
        use24hFormat = db.getBooleanSetting(DatabaseHelper.SETTING_USE_24H_FORMAT, false);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        tilTitle = findViewById(R.id.tilTitle);
        etTitle = findViewById(R.id.etTitle);
        etDescription = findViewById(R.id.etDescription);
        etNotes = findViewById(R.id.etNotes);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        spinnerStatus = findViewById(R.id.spinnerStatus);
        rgPriority = findViewById(R.id.rgPriority);
        btnStartDate = findViewById(R.id.btnStartDate);
        btnDueDate = findViewById(R.id.btnDueDate);
        btnDueTime = findViewById(R.id.btnDueTime);
        switchReminder = findViewById(R.id.switchReminder);
        layoutReminderPickers = findViewById(R.id.layoutReminderPickers);
        btnReminderDate = findViewById(R.id.btnReminderDate);
        btnReminderTime = findViewById(R.id.btnReminderTime);

        ArrayAdapter<String> statusAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, statuses);
        spinnerStatus.setAdapter(statusAdapter);

        loadCategories(-1L);

        findViewById(R.id.tvManageCategories).setOnClickListener(v ->
                CategoryDialogHelper.showManageCategoriesDialog(this, () -> loadCategories(-1L)));

        btnStartDate.setOnClickListener(v -> pickDate(date -> {
            selectedStartDate = date;
            btnStartDate.setText(date);
        }));

        btnDueDate.setOnClickListener(v -> pickDate(date -> {
            selectedDueDate = date;
            btnDueDate.setText(date);
            if (selectedReminderDate.isEmpty()) {
                selectedReminderDate = date;
                btnReminderDate.setText(date);
            }
        }));

        btnDueTime.setOnClickListener(v -> pickTime(time -> {
            selectedDueTime = time;
            btnDueTime.setText(DateUtils.formatDisplayTime(time, use24hFormat));
        }));

        btnReminderDate.setOnClickListener(v -> pickDate(date -> {
            selectedReminderDate = date;
            btnReminderDate.setText(date);
        }));

        btnReminderTime.setOnClickListener(v -> pickTime(time -> {
            selectedReminderTime = time;
            btnReminderTime.setText(DateUtils.formatDisplayTime(time, use24hFormat));
        }));

        switchReminder.setOnCheckedChangeListener((buttonView, isChecked) ->
                layoutReminderPickers.setVisibility(isChecked ? View.VISIBLE : View.GONE));

        findViewById(R.id.btnSaveTask).setOnClickListener(v -> saveTask());

        editingTaskId = getIntent().getLongExtra(EXTRA_TASK_ID, -1L);
        if (editingTaskId > 0) {
            toolbar.setTitle(R.string.edit_task_title);
            loadExistingTask(editingTaskId);
        } else {
            selectedStartDate = DateUtils.todayDate();
            selectedDueDate = DateUtils.todayDate();
            btnStartDate.setText(selectedStartDate);
            btnDueDate.setText(selectedDueDate);
        }
    }

    private void loadCategories(long selectCategoryId) {
        categories = db.getAllCategories();
        ArrayAdapter<Category> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, categories);
        spinnerCategory.setAdapter(adapter);
        if (selectCategoryId > 0) {
            for (int i = 0; i < categories.size(); i++) {
                if (categories.get(i).getCategoryId() == selectCategoryId) {
                    spinnerCategory.setSelection(i);
                    break;
                }
            }
        }
    }

    private void loadExistingTask(long taskId) {
        executor.execute(() -> {
            existingTask = db.getTaskById(taskId);
            if (existingTask == null) return;
            runOnUiThread(() -> {
                etTitle.setText(existingTask.getTitle());
                etDescription.setText(existingTask.getDescription());
                etNotes.setText(existingTask.getNotes());
                loadCategories(existingTask.getCategoryId());

                if (Task.PRIORITY_HIGH.equals(existingTask.getPriority())) {
                    rgPriority.check(R.id.rbHigh);
                } else if (Task.PRIORITY_LOW.equals(existingTask.getPriority())) {
                    rgPriority.check(R.id.rbLow);
                } else {
                    rgPriority.check(R.id.rbMedium);
                }

                for (int i = 0; i < statuses.length; i++) {
                    if (statuses[i].equals(existingTask.getStatus())) {
                        spinnerStatus.setSelection(i);
                        break;
                    }
                }

                if (existingTask.getStartDate() != null && !existingTask.getStartDate().isEmpty()) {
                    selectedStartDate = existingTask.getStartDate();
                    btnStartDate.setText(selectedStartDate);
                }
                if (existingTask.getDueDate() != null && !existingTask.getDueDate().isEmpty()) {
                    selectedDueDate = existingTask.getDueDate();
                    btnDueDate.setText(selectedDueDate);
                }
                if (existingTask.getDueTime() != null && !existingTask.getDueTime().isEmpty()) {
                    selectedDueTime = existingTask.getDueTime();
                    btnDueTime.setText(DateUtils.formatDisplayTime(selectedDueTime, use24hFormat));
                }
                if (existingTask.getReminderDatetime() != null && !existingTask.getReminderDatetime().trim().isEmpty()) {
                    String[] parts = existingTask.getReminderDatetime().trim().split(" ");
                    if (parts.length == 2) {
                        selectedReminderDate = parts[0];
                        selectedReminderTime = parts[1];
                        btnReminderDate.setText(selectedReminderDate);
                        btnReminderTime.setText(DateUtils.formatDisplayTime(selectedReminderTime, use24hFormat));
                        switchReminder.setChecked(true);
                    }
                }
            });
        });
    }

    private void saveTask() {
        String title = etTitle.getText() != null ? etTitle.getText().toString().trim() : "";
        if (title.isEmpty()) {
            tilTitle.setError(getString(R.string.error_title_required));
            etTitle.requestFocus();
            return;
        }
        tilTitle.setError(null);

        if (selectedDueDate.isEmpty()) {
            Toast.makeText(this, R.string.error_due_date_required, Toast.LENGTH_SHORT).show();
            return;
        }

        String reminderDatetime = "";
        if (switchReminder.isChecked()) {
            if (selectedReminderDate.isEmpty() || selectedReminderTime.isEmpty()) {
                Toast.makeText(this, "Please select reminder date and time", Toast.LENGTH_SHORT).show();
                return;
            }
            reminderDatetime = selectedReminderDate + " " + selectedReminderTime;
            long remMillis = DateUtils.parseDateTimeMillis(reminderDatetime);
            if (remMillis <= System.currentTimeMillis()) {
                Toast.makeText(this, R.string.error_reminder_in_past, Toast.LENGTH_SHORT).show();
                return;
            }
        }

        Task task = existingTask != null ? existingTask : new Task();
        task.setTitle(title);
        task.setDescription(etDescription.getText() != null ? etDescription.getText().toString().trim() : "");
        task.setNotes(etNotes.getText() != null ? etNotes.getText().toString().trim() : "");

        Category selectedCat = (Category) spinnerCategory.getSelectedItem();
        if (selectedCat != null) {
            task.setCategoryId(selectedCat.getCategoryId());
            task.setCategoryName(selectedCat.getCategoryName());
        }

        int checkedId = rgPriority.getCheckedRadioButtonId();
        if (checkedId == R.id.rbHigh) {
            task.setPriority(Task.PRIORITY_HIGH);
        } else if (checkedId == R.id.rbLow) {
            task.setPriority(Task.PRIORITY_LOW);
        } else {
            task.setPriority(Task.PRIORITY_MEDIUM);
        }

        task.setStatus((String) spinnerStatus.getSelectedItem());
        task.setStartDate(selectedStartDate);
        task.setDueDate(selectedDueDate);
        task.setDueTime(selectedDueTime);
        task.setReminderDatetime(reminderDatetime);

        final String finalReminderDatetime = reminderDatetime;
        executor.execute(() -> {
            if (editingTaskId > 0) {
                db.updateTask(task);
            } else {
                db.insertTask(task);
            }
            if (task.isCompleted() || finalReminderDatetime.isEmpty()) {
                AlarmScheduler.cancelReminder(this, task.getTaskId());
            } else {
                AlarmScheduler.scheduleTaskReminder(this, task);
            }
            runOnUiThread(() -> {
                Toast.makeText(this, "Task saved", Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }

    private interface OnDatePicked {
        void onDate(String formattedDate);
    }

    private interface OnTimePicked {
        void onTime(String formattedTime24);
    }

    private void pickDate(OnDatePicked callback) {
        Calendar cal = Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, dayOfMonth) ->
                callback.onDate(DateUtils.formatDate(year, month, dayOfMonth)),
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void pickTime(OnTimePicked callback) {
        Calendar cal = Calendar.getInstance();
        new TimePickerDialog(this, (view, hourOfDay, minute) ->
                callback.onTime(DateUtils.formatTime24(hourOfDay, minute)),
                cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), use24hFormat).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
