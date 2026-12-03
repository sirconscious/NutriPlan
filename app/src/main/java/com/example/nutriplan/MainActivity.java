package com.example.nutriplan;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.nutriplan.data.DataCallback;
import com.example.nutriplan.data.FirebaseHelper;
import com.example.nutriplan.data.JournalRepository;
import com.example.nutriplan.data.ProfileRepository;
import com.example.nutriplan.data.WaterRepository;
import com.example.nutriplan.data.model.DailyTarget;
import com.example.nutriplan.data.model.JournalDay;
import com.example.nutriplan.data.model.UserProfile;
import com.example.nutriplan.data.model.WaterLog;
import com.example.nutriplan.ui.auth.LoginActivity;
import com.example.nutriplan.ui.chat.ChatActivity;
import com.example.nutriplan.ui.food.FoodSearchActivity;
import com.example.nutriplan.ui.food.ScanActivity;
import com.example.nutriplan.ui.journal.JournalActivity;
import com.example.nutriplan.ui.plan.MealPlanActivity;
import com.example.nutriplan.ui.plan.ShoppingListActivity;
import com.example.nutriplan.ui.profile.ProfileActivity;
import com.example.nutriplan.ui.reminders.RemindersActivity;
import com.example.nutriplan.ui.stats.StatisticsActivity;
import com.example.nutriplan.ui.settings.SettingsActivity;
import com.example.nutriplan.ui.water.WaterActivity;
import com.example.nutriplan.util.DateUtils;
import com.google.firebase.auth.FirebaseAuth;

/**
 * Home dashboard.
 * Shows today's summary (target, eaten, remaining calories, water)
 * and has one button per feature (explicit Intents).
 */
public class MainActivity extends AppCompatActivity {

    private TextView tvHello;
    private TextView tvTarget;
    private TextView tvRemaining;
    private TextView tvMacros;
    private TextView tvWaterToday;
    private TextView tvRingText;
    private ProgressBar pbCalories;

    private final ProfileRepository profileRepository = new ProfileRepository();
    private final JournalRepository journalRepository = new JournalRepository();
    private final WaterRepository waterRepository = new WaterRepository();

    private DailyTarget target; // null until the profile is loaded

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Safety: this screen needs a logged in user
        if (!FirebaseHelper.isLoggedIn()) {
            goToLogin();
            return;
        }

        setContentView(R.layout.activity_main);
        findViewById(R.id.btnSettings).setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));
        tvHello = findViewById(R.id.tvHello);
        tvTarget = findViewById(R.id.tvTarget);
        tvRemaining = findViewById(R.id.tvRemaining);
        tvMacros = findViewById(R.id.tvMacros);
        tvWaterToday = findViewById(R.id.tvWaterToday);
        pbCalories = findViewById(R.id.pbCalories);
        tvRingText = findViewById(R.id.tvRingText);

        // One button = one screen
        openOnClick(R.id.btnScan, ScanActivity.class);
        openOnClick(R.id.btnSearch, FoodSearchActivity.class);
        openOnClick(R.id.btnJournal, JournalActivity.class);
        openOnClick(R.id.btnMealPlan, MealPlanActivity.class);
        openOnClick(R.id.btnShoppingList, ShoppingListActivity.class);
        openOnClick(R.id.btnStatistics, StatisticsActivity.class);
        openOnClick(R.id.btnWater, WaterActivity.class);
        openOnClick(R.id.btnReminders, RemindersActivity.class);
        openOnClick(R.id.btnProfile, ProfileActivity.class);
        openOnClick(R.id.btnChat, ChatActivity.class);

        View tileLogout = findViewById(R.id.btnLogout);
        tileLogout.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            goToLogin();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reload every time we come back (after adding food, drinking water...)
        if (FirebaseHelper.isLoggedIn()) {
            loadDashboard();
        }
    }

    /** The tiles are cards (MaterialCardView), so we use View, not Button. */
    private void openOnClick(int tileId, Class<?> screen) {
        View tile = findViewById(tileId);
        tile.setOnClickListener(v -> startActivity(new Intent(this, screen)));
    }

    private void loadDashboard() {
        profileRepository.loadProfile(new DataCallback<UserProfile>() {
            @Override
            public void onSuccess(UserProfile profile) {
                if (profile == null || profile.getDailyTarget() == null) {
                    // No profile yet: the user must fill it first
                    Intent intent = new Intent(MainActivity.this, ProfileActivity.class);
                    intent.putExtra(ProfileActivity.EXTRA_FIRST_TIME, true);
                    startActivity(intent);
                    return;
                }
                if (profile.getEmail() != null) {
                    tvHello.setText(getString(R.string.hello_user, profile.getEmail()));
                }
                target = profile.getDailyTarget();
                loadToday();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });

        waterRepository.loadDay(DateUtils.today(), new DataCallback<WaterLog>() {
            @Override
            public void onSuccess(WaterLog log) {
                tvWaterToday.setText(getString(R.string.water_today,
                        log.getGlasses(), log.getGoalGlasses()));
            }

            @Override
            public void onError(String message) {
                tvWaterToday.setText("");
            }
        });
    }

    private void loadToday() {
        journalRepository.loadDay(DateUtils.today(), new DataCallback<JournalDay>() {
            @Override
            public void onSuccess(JournalDay day) {
                int eaten = (int) Math.round(day.getTotalCalories());
                int goal = target.getCalories();
                int remaining = goal - eaten;

                tvTarget.setText(getString(R.string.dashboard_target, goal, eaten));
                pbCalories.setProgress(goal > 0 ? Math.min(100, eaten * 100 / goal) : 0);
                tvRingText.setText(getString(R.string.ring_text, eaten));
                if (remaining >= 0) {
                    tvRemaining.setText(getString(R.string.dashboard_remaining, remaining));
                } else {
                    tvRemaining.setText(getString(R.string.dashboard_over, -remaining));
                }
                tvMacros.setText(getString(R.string.dashboard_macros,
                        (int) day.getTotalProteins(), target.getProteinGrams(),
                        (int) day.getTotalCarbohydrates(), target.getCarbsGrams(),
                        (int) day.getTotalFat(), target.getFatGrams()));
            }

            @Override
            public void onError(String message) {
                Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void goToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
