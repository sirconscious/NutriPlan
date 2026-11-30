package com.example.nutriplan.ui.reminders;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.nutriplan.R;
import com.example.nutriplan.ui.auth.LoginActivity;

/** Called by AlarmManager at the reminder time: shows the notification. */
public class ReminderReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "nutriplan_reminders";

    @Override
    public void onReceive(Context context, Intent intent) {
        int type = intent.getIntExtra(ReminderScheduler.EXTRA_TYPE, ReminderScheduler.TYPE_MEAL);

        // Android 13+: no permission = no notification
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        createChannel(context);

        // Tapping the notification opens the app (LoginActivity sends to home if logged in)
        Intent openApp = new Intent(context, LoginActivity.class);
        PendingIntent contentIntent = PendingIntent.getActivity(context, 0, openApp,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        boolean isWater = type == ReminderScheduler.TYPE_WATER;
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(context.getString(isWater ? R.string.notif_water_title : R.string.notif_meal_title))
                .setContentText(context.getString(isWater ? R.string.notif_water_text : R.string.notif_meal_text))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(contentIntent)
                .setAutoCancel(true);

        NotificationManagerCompat.from(context).notify(type, builder.build());
    }

    /** Android 8+ needs a notification channel (creating it twice is OK). */
    private void createChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                    context.getString(R.string.channel_name), NotificationManager.IMPORTANCE_DEFAULT);
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }
}
