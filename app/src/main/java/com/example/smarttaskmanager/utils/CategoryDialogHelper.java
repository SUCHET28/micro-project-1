package com.example.smarttaskmanager.utils;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttaskmanager.R;
import com.example.smarttaskmanager.adapter.CategoryAdapter;
import com.example.smarttaskmanager.database.DatabaseHelper;
import com.example.smarttaskmanager.model.Category;

/**
 * Shared dialog helper for adding, renaming, and deleting custom categories.
 */
public final class CategoryDialogHelper {

    private CategoryDialogHelper() {
    }

    public static void showManageCategoriesDialog(Context context, Runnable onChanged) {
        DatabaseHelper db = DatabaseHelper.getInstance(context);
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_manage_categories, null);

        EditText etNewCategory = view.findViewById(R.id.etNewCategory);
        Button btnAdd = view.findViewById(R.id.btnAddCategory);
        RecyclerView rvCategories = view.findViewById(R.id.rvCategories);
        rvCategories.setLayoutManager(new LinearLayoutManager(context));

        final CategoryAdapter[] adapterHolder = new CategoryAdapter[1];
        adapterHolder[0] = new CategoryAdapter(new CategoryAdapter.OnCategoryActionListener() {
            @Override
            public void onEditCategory(Category category) {
                EditText input = new EditText(context);
                input.setText(category.getCategoryName());
                new AlertDialog.Builder(context)
                        .setTitle(R.string.edit_category)
                        .setView(input)
                        .setPositiveButton(R.string.confirm, (d, w) -> {
                            String updated = input.getText().toString().trim();
                            if (!updated.isEmpty()) {
                                db.updateCategory(category.getCategoryId(), updated);
                                adapterHolder[0].setCategories(db.getAllCategories());
                                if (onChanged != null) onChanged.run();
                            }
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            }

            @Override
            public void onDeleteCategory(Category category) {
                new AlertDialog.Builder(context)
                        .setTitle(R.string.delete_task)
                        .setMessage(R.string.delete_category_confirm)
                        .setPositiveButton(R.string.confirm, (d, w) -> {
                            db.deleteCustomCategory(category.getCategoryId());
                            adapterHolder[0].setCategories(db.getAllCategories());
                            if (onChanged != null) onChanged.run();
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            }
        });

        adapterHolder[0].setCategories(db.getAllCategories());
        rvCategories.setAdapter(adapterHolder[0]);

        btnAdd.setOnClickListener(v -> {
            String name = etNewCategory.getText().toString().trim();
            if (name.isEmpty()) {
                Toast.makeText(context, R.string.category_name_hint, Toast.LENGTH_SHORT).show();
                return;
            }
            long id = db.insertCategory(name);
            if (id == -1) {
                Toast.makeText(context, "Category already exists", Toast.LENGTH_SHORT).show();
            } else {
                etNewCategory.setText("");
                adapterHolder[0].setCategories(db.getAllCategories());
                if (onChanged != null) onChanged.run();
            }
        });

        new AlertDialog.Builder(context)
                .setTitle(R.string.manage_categories)
                .setView(view)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }
}
