package com.example.smarttaskmanager.adapter;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttaskmanager.R;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 7-column monthly calendar grid adapter highlighting dates with tasks,
 * today's date, and the currently selected date.
 */
public class CalendarAdapter extends RecyclerView.Adapter<CalendarAdapter.DayViewHolder> {

    public static class CalendarDay {
        public final String fullDate; // yyyy-MM-dd or empty for leading padding cells
        public final String dayNumber;

        public CalendarDay(String fullDate, String dayNumber) {
            this.fullDate = fullDate;
            this.dayNumber = dayNumber;
        }
    }

    public interface OnDayClickListener {
        void onDayClick(String fullDate);
    }

    private final List<CalendarDay> days = new ArrayList<>();
    private final Set<String> datesWithTasks = new HashSet<>();
    private String selectedDate = "";
    private String todayDate = "";
    private final OnDayClickListener listener;

    public CalendarAdapter(OnDayClickListener listener) {
        this.listener = listener;
    }

    public void updateCalendar(List<CalendarDay> newDays, Set<String> taskDates, String selected, String today) {
        days.clear();
        days.addAll(newDays);
        datesWithTasks.clear();
        if (taskDates != null) {
            datesWithTasks.addAll(taskDates);
        }
        this.selectedDate = selected;
        this.todayDate = today;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public DayViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_calendar_day, parent, false);
        return new DayViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DayViewHolder holder, int position) {
        CalendarDay day = days.get(position);
        Context ctx = holder.itemView.getContext();

        if (day.fullDate.isEmpty()) {
            holder.tvDayNumber.setText("");
            holder.tvDayNumber.setBackground(null);
            holder.viewTaskDot.setVisibility(View.INVISIBLE);
            holder.itemView.setOnClickListener(null);
            return;
        }

        holder.tvDayNumber.setText(day.dayNumber);
        boolean isSelected = day.fullDate.equals(selectedDate);
        boolean isToday = day.fullDate.equals(todayDate);
        boolean hasTasks = datesWithTasks.contains(day.fullDate);

        if (isSelected) {
            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.OVAL);
            bg.setColor(ContextCompat.getColor(ctx, R.color.calendar_selected_bg));
            holder.tvDayNumber.setBackground(bg);
            holder.tvDayNumber.setTextColor(ContextCompat.getColor(ctx, R.color.color_on_primary));
            holder.tvDayNumber.setTypeface(null, Typeface.BOLD);
        } else if (isToday) {
            GradientDrawable ring = new GradientDrawable();
            ring.setShape(GradientDrawable.OVAL);
            ring.setStroke(3, ContextCompat.getColor(ctx, R.color.calendar_today_ring));
            holder.tvDayNumber.setBackground(ring);
            holder.tvDayNumber.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
            holder.tvDayNumber.setTypeface(null, Typeface.BOLD);
        } else {
            holder.tvDayNumber.setBackground(null);
            holder.tvDayNumber.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
            holder.tvDayNumber.setTypeface(null, Typeface.NORMAL);
        }

        holder.viewTaskDot.setVisibility(hasTasks ? View.VISIBLE : View.INVISIBLE);
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onDayClick(day.fullDate);
        });
    }

    @Override
    public int getItemCount() {
        return days.size();
    }

    static class DayViewHolder extends RecyclerView.ViewHolder {
        final TextView tvDayNumber;
        final View viewTaskDot;

        DayViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDayNumber = itemView.findViewById(R.id.tvDayNumber);
            viewTaskDot = itemView.findViewById(R.id.viewTaskDot);
        }
    }
}
