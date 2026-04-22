package com.example.expensetracker;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

public final class ThemePreferenceManager {

    private static final String PREFS_NAME = "expense_settings";
    private static final String KEY_THEME_MODE = "theme_mode";

    private ThemePreferenceManager() {
    }

    public static void applySavedTheme(Context context) {
        int mode = getSavedThemeMode(context);
        if (AppCompatDelegate.getDefaultNightMode() != mode) {
            AppCompatDelegate.setDefaultNightMode(mode);
        }
    }

    public static void toggleTheme(Context context) {
        int nextMode = isDarkMode(context)
                ? AppCompatDelegate.MODE_NIGHT_NO
                : AppCompatDelegate.MODE_NIGHT_YES;
        saveThemeMode(context, nextMode);
        AppCompatDelegate.setDefaultNightMode(nextMode);
    }

    public static boolean isDarkMode(Context context) {
        return getSavedThemeMode(context) == AppCompatDelegate.MODE_NIGHT_YES;
    }

    public static String getToggleLabel(Context context) {
        return isDarkMode(context) ? "Light Mode" : "Dark Mode";
    }

    private static int getSavedThemeMode(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getInt(KEY_THEME_MODE, AppCompatDelegate.MODE_NIGHT_NO);
    }

    private static void saveThemeMode(Context context, int mode) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putInt(KEY_THEME_MODE, mode).apply();
    }
}
