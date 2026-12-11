package com.example.smarttaskmanager.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttaskmanager.R;
import com.example.smarttaskmanager.model.Category;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter for displaying categories in the Manage Categories dialog,
 * allowing edit and delete operations only on custom (non-default) categories.
 */
public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder> {

    public interface OnCategoryActionListener {
        void onEditCategory(Category category);
        void onDeleteCategory(Category category);
    }

    private final List<Category> categories = new ArrayList<>();
    private final OnCategoryActionListener listener;

    public CategoryAdapter(OnCategoryActionListener listener) {
        this.listener = listener;
    }

    public void setCategories(List<Category> list) {
        categories.clear();
        if (list != null) {
            categories.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_category, parent, false);
        return new CategoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
        Category cat = categories.get(position);
        String label = cat.getCategoryName() + (cat.isDefault() ? " (Default)" : "");
        holder.tvName.setText(label);

        int actionVisibility = cat.isDefault() ? View.GONE : View.VISIBLE;
        holder.btnEdit.setVisibility(actionVisibility);
        holder.btnDelete.setVisibility(actionVisibility);

        holder.btnEdit.setOnClickListener(v -> {
            if (listener != null) listener.onEditCategory(cat);
        });
        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) listener.onDeleteCategory(cat);
        });
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    static class CategoryViewHolder extends RecyclerView.ViewHolder {
        final TextView tvName;
        final ImageButton btnEdit;
        final ImageButton btnDelete;

        CategoryViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvCategoryName);
            btnEdit = itemView.findViewById(R.id.btnEditCategory);
            btnDelete = itemView.findViewById(R.id.btnDeleteCategory);
        }
    }
}
