package com.example.nutriplan;

import android.app.Application;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

public class NutriPlanApplication extends Application {
    public static final String PREFS = "settings";
    public static final String DARK_MODE = "dark_mode";

    @Override
    public void onCreate() {
        super.onCreate();
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        AppCompatDelegate.setDefaultNightMode(prefs.getBoolean(DARK_MODE, false)
                ? AppCompatDelegate.MODE_NIGHT_YES
                : AppCompatDelegate.MODE_NIGHT_NO);
    }
}
