package com.example.nutriplan.ui.reminders;

import android.Manifest;
import android.app.TimePickerDialog;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.nutriplan.R;

import java.util.Locale;

/**
 * Reminders screen: a meal reminder and a water reminder.
 * Each one has a MaterialSwitch (on/off, used here as a CompoundButton) and a Button that opens a TimePickerDialog.
 */
public class RemindersActivity extends AppCompatActivity {

    private CompoundButton swMeal;
    private CompoundButton swWater;
    private Button btnMealTime;
    private Button btnWaterTime;

    // Android 13+: ask the notification permission
    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) {
                    Toast.makeText(this, R.string.notif_permission_denied, Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reminders);

        swMeal = findViewById(R.id.swMealReminder);
        swWater = findViewById(R.id.swWaterReminder);
        btnMealTime = findViewById(R.id.btnMealTime);
        btnWaterTime = findViewById(R.id.btnWaterTime);

        setupRow(ReminderScheduler.TYPE_MEAL, swMeal, btnMealTime);
        setupRow(ReminderScheduler.TYPE_WATER, swWater, btnWaterTime);
    }

    private void setupRow(int type, CompoundButton sw, Button timeButton) {
        sw.setChecked(ReminderScheduler.isEnabled(this, type));
        showTime(type, timeButton);

        sw.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                askNotificationPermission();
            }
            ReminderScheduler.save(this, type, isChecked,
                    ReminderScheduler.getHour(this, type), ReminderScheduler.getMinute(this, type));
            Toast.makeText(this, isChecked ? R.string.reminder_on : R.string.reminder_off,
                    Toast.LENGTH_SHORT).show();
        });

        timeButton.setOnClickListener(v -> new TimePickerDialog(this, (picker, hour, minute) -> {
            // Choosing a time also turns the reminder on
            ReminderScheduler.save(this, type, true, hour, minute);
            showTime(type, timeButton);
            sw.setChecked(true);
            askNotificationPermission();
        }, ReminderScheduler.getHour(this, type), ReminderScheduler.getMinute(this, type), true).show());
    }

    private void showTime(int type, Button timeButton) {
        timeButton.setText(String.format(Locale.getDefault(), "%02d:%02d",
                ReminderScheduler.getHour(this, type), ReminderScheduler.getMinute(this, type)));
    }

    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }
}
