package com.example.nutriplan.ui.reminders;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import java.util.Calendar;

/**
 * Saves the reminder settings (SharedPreferences) and plans the daily alarms
 * with AlarmManager. When an alarm rings, ReminderReceiver shows a notification.
 */
public class ReminderScheduler {

    public static final int TYPE_MEAL = 1;
    public static final int TYPE_WATER = 2;

    static final String EXTRA_TYPE = "com.example.nutriplan.EXTRA_REMINDER_TYPE";

    private static final String PREFS = "reminders";

    // ---- settings ----------------------------------------------------------

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean isEnabled(Context context, int type) {
        return prefs(context).getBoolean("enabled_" + type, false);
    }

    public static int getHour(Context context, int type) {
        int defaultHour = type == TYPE_MEAL ? 12 : 10;
        return prefs(context).getInt("hour_" + type, defaultHour);
    }

    public static int getMinute(Context context, int type) {
        return prefs(context).getInt("minute_" + type, 0);
    }

    /** Saves the settings, then plans (or cancels) the alarm. */
    public static void save(Context context, int type, boolean enabled, int hour, int minute) {
        prefs(context).edit()
                .putBoolean("enabled_" + type, enabled)
                .putInt("hour_" + type, hour)
                .putInt("minute_" + type, minute)
                .apply();

        if (enabled) {
            schedule(context, type, hour, minute);
        } else {
            cancel(context, type);
        }
    }

    /** Plans again every enabled reminder (after the phone restarts). */
    public static void rescheduleAll(Context context) {
        for (int type : new int[]{TYPE_MEAL, TYPE_WATER}) {
            if (isEnabled(context, type)) {
                schedule(context, type, getHour(context, type), getMinute(context, type));
            }
        }
    }

    // ---- alarms ------------------------------------------------------------

    private static PendingIntent pendingIntent(Context context, int type) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.putExtra(EXTRA_TYPE, type);
        // requestCode = type, so the meal and water alarms are different
        return PendingIntent.getBroadcast(context, type, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void schedule(Context context, int type, int hour, int minute) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        // Time already passed today -> start tomorrow
        if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager != null) {
            // Repeats every day. Not exact to the second (Android groups alarms to save battery),
            // but it does not need the special "exact alarm" permission.
            alarmManager.setInexactRepeating(AlarmManager.RTC_WAKEUP,
                    calendar.getTimeInMillis(), AlarmManager.INTERVAL_DAY, pendingIntent(context, type));
        }
    }

    private static void cancel(Context context, int type) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager != null) {
            alarmManager.cancel(pendingIntent(context, type));
        }
    }
}
