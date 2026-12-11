package com.example.smarttaskmanager.utils;

import android.app.Activity;
import android.content.Intent;

import com.example.smarttaskmanager.CalendarActivity;
import com.example.smarttaskmanager.MainActivity;
import com.example.smarttaskmanager.R;
import com.example.smarttaskmanager.StatisticsActivity;
import com.example.smarttaskmanager.TaskListActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Shared BottomNavigationView wiring for top-level screens.
 */
public final class BottomNavHelper {

    private BottomNavHelper() {
    }

    public static void setup(Activity activity, BottomNavigationView bottomNav, int selectedItemId) {
        bottomNav.setSelectedItemId(selectedItemId);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == selectedItemId) {
                return true;
            }
            Intent intent = null;
            if (id == R.id.nav_dashboard) {
                intent = new Intent(activity, MainActivity.class);
            } else if (id == R.id.nav_tasks) {
                intent = new Intent(activity, TaskListActivity.class);
            } else if (id == R.id.nav_calendar) {
                intent = new Intent(activity, CalendarActivity.class);
            } else if (id == R.id.nav_stats) {
                intent = new Intent(activity, StatisticsActivity.class);
            }
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                activity.startActivity(intent);
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    activity.overrideActivityTransition(Activity.OVERRIDE_TRANSITION_OPEN, 0, 0);
                }
                return true;
            }
            return false;
        });
    }
}
