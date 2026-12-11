package com.example.smarttaskmanager.utils;

import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;

import com.example.smarttaskmanager.database.DatabaseHelper;

/**
 * Applies saved Light/Dark theme preference consistently across activities.
 */
public final class ThemeUtils {

    private ThemeUtils() {
    }

    public static void applySavedTheme(Context context) {
        boolean dark = DatabaseHelper.getInstance(context)
                .getBooleanSetting(DatabaseHelper.SETTING_DARK_THEME, false);
        AppCompatDelegate.setDefaultNightMode(
                dark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
    }
}
