package com.example.smarttaskmanager.adapter;

import android.content.Context;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttaskmanager.R;
import com.example.smarttaskmanager.model.Task;
import com.example.smarttaskmanager.utils.DateUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter for rendering task cards with priority indicators,
 * category badges, due date/time, reminder icon, and completion checkbox.
 */
public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskViewHolder> {

    public interface OnTaskInteractionListener {
        void onTaskClicked(Task task);
        void onTaskCompletionToggled(Task task, boolean isCompleted);
    }

    private final List<Task> tasks = new ArrayList<>();
    private final OnTaskInteractionListener listener;
    private boolean use24HourFormat;

    public TaskAdapter(OnTaskInteractionListener listener, boolean use24HourFormat) {
        this.listener = listener;
        this.use24HourFormat = use24HourFormat;
    }

    public void setTasks(List<Task> newTasks) {
        tasks.clear();
        if (newTasks != null) {
            tasks.addAll(newTasks);
        }
        notifyDataSetChanged();
    }

    public void setUse24HourFormat(boolean use24HourFormat) {
        this.use24HourFormat = use24HourFormat;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_task, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        Task task = tasks.get(position);
        Context ctx = holder.itemView.getContext();

        holder.tvTitle.setText(task.getTitle());
        holder.tvCategory.setText(task.getCategoryName() != null ? task.getCategoryName() : "Other");

        String dueDisplay = task.getDueDate() != null ? task.getDueDate() : "";
        if (task.getDueTime() != null && !task.getDueTime().trim().isEmpty()) {
            dueDisplay += " " + DateUtils.formatDisplayTime(task.getDueTime(), use24HourFormat);
        }
        holder.tvDue.setText(dueDisplay);

        boolean overdue = DateUtils.isOverdue(task);
        holder.tvDue.setTextColor(ContextCompat.getColor(ctx,
                overdue ? R.color.status_overdue : R.color.text_secondary));

        boolean hasReminder = task.getReminderDatetime() != null
                && !task.getReminderDatetime().trim().isEmpty()
                && !task.isCompleted();
        holder.ivReminder.setVisibility(hasReminder ? View.VISIBLE : View.GONE);

        // Priority styling
        int priorityColorRes;
        String priority = task.getPriority() != null ? task.getPriority() : Task.PRIORITY_MEDIUM;
        if (Task.PRIORITY_HIGH.equals(priority)) {
            priorityColorRes = R.color.priority_high;
        } else if (Task.PRIORITY_LOW.equals(priority)) {
            priorityColorRes = R.color.priority_low;
        } else {
            priorityColorRes = R.color.priority_medium;
        }
        int resolvedPriorityColor = ContextCompat.getColor(ctx, priorityColorRes);
        holder.viewPriorityStrip.setBackgroundColor(resolvedPriorityColor);
        holder.tvPriority.setText(priority);
        holder.tvPriority.setTextColor(resolvedPriorityColor);

        // Completion checkbox without triggering recycled listener
        holder.cbComplete.setOnCheckedChangeListener(null);
        boolean completed = task.isCompleted();
        holder.cbComplete.setChecked(completed);

        if (completed) {
            holder.tvTitle.setPaintFlags(holder.tvTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            holder.tvTitle.setAlpha(0.6f);
        } else {
            holder.tvTitle.setPaintFlags(holder.tvTitle.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
            holder.tvTitle.setAlpha(1.0f);
        }

        holder.cbComplete.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (listener != null) {
                listener.onTaskCompletionToggled(task, isChecked);
            }
        });

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onTaskClicked(task);
            }
        });
    }

    @Override
    public int getItemCount() {
        return tasks.size();
    }

    static class TaskViewHolder extends RecyclerView.ViewHolder {
        final View viewPriorityStrip;
        final CheckBox cbComplete;
        final TextView tvTitle;
        final TextView tvCategory;
        final TextView tvDue;
        final TextView tvPriority;
        final ImageView ivReminder;

        TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            viewPriorityStrip = itemView.findViewById(R.id.viewPriorityStrip);
            cbComplete = itemView.findViewById(R.id.cbTaskComplete);
            tvTitle = itemView.findViewById(R.id.tvTaskTitle);
            tvCategory = itemView.findViewById(R.id.tvTaskCategory);
            tvDue = itemView.findViewById(R.id.tvTaskDue);
            tvPriority = itemView.findViewById(R.id.tvTaskPriority);
            ivReminder = itemView.findViewById(R.id.ivReminderIcon);
        }
    }
}
