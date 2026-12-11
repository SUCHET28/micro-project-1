package com.example.smarttaskmanager;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.smarttaskmanager.database.DatabaseHelper;
import com.example.smarttaskmanager.model.Category;
import com.example.smarttaskmanager.model.Task;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class DatabaseHelperTest {

    private DatabaseHelper db;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        context.deleteDatabase(DatabaseHelper.DATABASE_NAME);
        db = new DatabaseHelper(context);
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void crudTaskAndReminderAndCategoryFlow() {
        List<Category> defaults = db.getAllCategories();
        assertEquals(7, defaults.size());

        long customCatId = db.insertCategory("Fitness");
        assertTrue(customCatId > 0);

        Task task = new Task();
        task.setTitle("Morning Run");
        task.setDescription("5km run");
        task.setCategoryId(customCatId);
        task.setPriority(Task.PRIORITY_HIGH);
        task.setDueDate("2026-12-20");
        task.setDueTime("07:00");
        task.setReminderDatetime("2026-12-20 06:45");
        task.setStatus(Task.STATUS_PENDING);

        long id = db.insertTask(task);
        assertTrue(id > 0);
        assertEquals(1, db.getEnabledPendingReminders().size());

        Task loaded = db.getTaskById(id);
        assertNotNull(loaded);
        assertEquals("Morning Run", loaded.getTitle());
        assertEquals("Fitness", loaded.getCategoryName());

        loaded.setPriority(Task.PRIORITY_LOW);
        db.updateTask(loaded);
        assertEquals(Task.PRIORITY_LOW, db.getTaskById(id).getPriority());

        db.updateTaskStatus(id, Task.STATUS_COMPLETED);
        assertEquals(Task.STATUS_COMPLETED, db.getTaskById(id).getStatus());
        assertEquals(0, db.getEnabledPendingReminders().size());

        db.updateTaskStatus(id, Task.STATUS_PENDING);
        assertEquals(Task.STATUS_PENDING, db.getTaskById(id).getStatus());
        assertEquals(1, db.getEnabledPendingReminders().size());

        db.deleteCustomCategory(customCatId);
        assertEquals("Other", db.getTaskById(id).getCategoryName());

        db.deleteTask(id);
        assertNull(db.getTaskById(id));
        assertEquals(0, db.getEnabledPendingReminders().size());
    }
}
