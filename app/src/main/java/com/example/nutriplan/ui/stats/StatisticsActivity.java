package com.example.nutriplan.ui.stats;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.nutriplan.R;
import com.example.nutriplan.data.DataCallback;
import com.example.nutriplan.data.JournalRepository;
import com.example.nutriplan.data.ProfileRepository;
import com.example.nutriplan.data.model.JournalDay;
import com.example.nutriplan.data.model.UserProfile;
import com.example.nutriplan.util.DateUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Statistics: calories eaten in the last 7 days compared to the daily target. */
public class StatisticsActivity extends AppCompatActivity {

    private static final int DAYS = 7;

    private BarChartView barChart;
    private TextView tvSummary;
    private ProgressBar progress;

    private int targetCalories = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_statistics);

        barChart = findViewById(R.id.barChart);
        tvSummary = findViewById(R.id.tvStatsSummary);
        progress = findViewById(R.id.progressStats);

        progress.setVisibility(View.VISIBLE);

        // 1. Target from the profile, 2. then the journal days
        new ProfileRepository().loadProfile(new DataCallback<UserProfile>() {
            @Override
            public void onSuccess(UserProfile profile) {
                if (profile != null && profile.getDailyTarget() != null) {
                    targetCalories = profile.getDailyTarget().getCalories();
                }
                loadDays();
            }

            @Override
            public void onError(String message) {
                loadDays(); // the chart still works without the target line
            }
        });
    }

    private void loadDays() {
        String startDate = DateUtils.addDays(DateUtils.today(), -(DAYS - 1));
        new JournalRepository().loadDaysSince(startDate, new DataCallback<List<JournalDay>>() {
            @Override
            public void onSuccess(List<JournalDay> days) {
                progress.setVisibility(View.GONE);
                showChart(startDate, days);
            }

            @Override
            public void onError(String message) {
                progress.setVisibility(View.GONE);
                Toast.makeText(StatisticsActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showChart(String startDate, List<JournalDay> days) {
        // date -> calories (days without food are not in Firestore, they count as 0)
        Map<String, Double> caloriesByDate = new HashMap<>();
        for (JournalDay day : days) {
            caloriesByDate.put(day.getDate(), day.getTotalCalories());
        }

        String[] labels = new String[DAYS];
        float[] values = new float[DAYS];
        double total = 0;
        int daysWithFood = 0;
        int daysOnTarget = 0;

        for (int i = 0; i < DAYS; i++) {
            String date = DateUtils.addDays(startDate, i);
            Double calories = caloriesByDate.get(date);
            double value = calories != null ? calories : 0;

            labels[i] = DateUtils.shortLabel(date);
            values[i] = (float) value;
            if (value > 0) {
                total += value;
                daysWithFood++;
                if (targetCalories > 0 && value <= targetCalories) {
                    daysOnTarget++;
                }
            }
        }

        barChart.setData(labels, values, targetCalories);

        int average = daysWithFood > 0 ? (int) Math.round(total / daysWithFood) : 0;
        tvSummary.setText(getString(R.string.stats_summary, average, targetCalories,
                daysOnTarget, daysWithFood));
    }
}
