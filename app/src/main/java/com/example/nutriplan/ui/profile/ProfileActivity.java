package com.example.nutriplan.ui.profile;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nutriplan.MainActivity;
import com.example.nutriplan.R;
import com.example.nutriplan.data.DataCallback;
import com.example.nutriplan.data.ProfileRepository;
import com.example.nutriplan.data.model.ActivityLevel;
import com.example.nutriplan.data.model.DailyTarget;
import com.example.nutriplan.data.model.Gender;
import com.example.nutriplan.data.model.Goal;
import com.example.nutriplan.data.model.UserProfile;
import com.example.nutriplan.util.AllergyChecker;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.List;

/**
 * Profile screen: gender, age, height, weight, activity level, goal, allergies.
 * When the user saves, CalorieCalculator makes a new DailyTarget
 * (see ProfileRepository.saveProfile) and everything goes to Firestore users/{uid}.
 */
public class ProfileActivity extends AppCompatActivity {

    /** true when we come from the register screen (then we go home after saving). */
    public static final String EXTRA_FIRST_TIME = "com.example.nutriplan.EXTRA_FIRST_TIME";

    private RadioButton rbMale;
    private RadioButton rbFemale;
    private EditText etAge;
    private EditText etHeight;
    private EditText etWeight;
    private Spinner spActivity;
    private Spinner spGoal;
    private Button btnSave;
    private ProgressBar progress;
    private TextView tvTargetResult;

    private final List<CheckBox> allergyBoxes = new ArrayList<>();
    private final ProfileRepository repository = new ProfileRepository();
    private boolean firstTime;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        firstTime = getIntent().getBooleanExtra(EXTRA_FIRST_TIME, false);

        rbMale = findViewById(R.id.rbMale);
        rbFemale = findViewById(R.id.rbFemale);
        etAge = findViewById(R.id.etAge);
        etHeight = findViewById(R.id.etHeight);
        etWeight = findViewById(R.id.etWeight);
        spActivity = findViewById(R.id.spActivity);
        spGoal = findViewById(R.id.spGoal);
        btnSave = findViewById(R.id.btnSaveProfile);
        progress = findViewById(R.id.progressProfile);
        tvTargetResult = findViewById(R.id.tvTargetResult);

        // Spinners filled with an ArrayAdapter (labels of the enums)
        ArrayAdapter<String> activityAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, ActivityLevel.labels());
        spActivity.setAdapter(activityAdapter);
        spActivity.setSelection(ActivityLevel.MODERATE.ordinal());

        ArrayAdapter<String> goalAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, Goal.labels());
        spGoal.setAdapter(goalAdapter);
        spGoal.setSelection(Goal.MAINTAIN.ordinal());

        // One CheckBox per allergen, created in code
        LinearLayout layoutAllergies = findViewById(R.id.layoutAllergies);
        for (String allergen : AllergyChecker.COMMON_ALLERGENS) {
            CheckBox box = new MaterialCheckBox(this); // Material look, still a CheckBox
            box.setText(allergen);
            layoutAllergies.addView(box);
            allergyBoxes.add(box);
        }

        btnSave.setOnClickListener(v -> saveProfile());

        // First time: the profile is needed, so the back button does not leave this screen
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(firstTime) {
            @Override
            public void handleOnBackPressed() {
                Toast.makeText(ProfileActivity.this, R.string.profile_needed, Toast.LENGTH_SHORT).show();
            }
        });

        loadExistingProfile();
    }

    /** Fills the form with the saved profile (if there is one). */
    private void loadExistingProfile() {
        progress.setVisibility(View.VISIBLE);
        repository.loadProfile(new DataCallback<UserProfile>() {
            @Override
            public void onSuccess(UserProfile profile) {
                progress.setVisibility(View.GONE);
                if (profile == null) {
                    return; // new user, empty form
                }
                if (profile.getGender() == Gender.FEMALE) {
                    rbFemale.setChecked(true);
                } else {
                    rbMale.setChecked(true);
                }
                if (profile.getAge() > 0) etAge.setText(String.valueOf(profile.getAge()));
                if (profile.getHeightCm() > 0) etHeight.setText(formatNumber(profile.getHeightCm()));
                if (profile.getWeightKg() > 0) etWeight.setText(formatNumber(profile.getWeightKg()));
                if (profile.getActivityLevel() != null) {
                    spActivity.setSelection(profile.getActivityLevel().ordinal());
                }
                if (profile.getGoal() != null) {
                    spGoal.setSelection(profile.getGoal().ordinal());
                }
                if (profile.getAllergies() != null) {
                    for (CheckBox box : allergyBoxes) {
                        box.setChecked(profile.getAllergies().contains(box.getText().toString()));
                    }
                }
                showTarget(profile.getDailyTarget());
            }

            @Override
            public void onError(String message) {
                progress.setVisibility(View.GONE);
                Toast.makeText(ProfileActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void saveProfile() {
        // 1. Read and check the numbers
        int age;
        double height;
        double weight;
        try {
            age = Integer.parseInt(etAge.getText().toString().trim());
            height = Double.parseDouble(etHeight.getText().toString().trim());
            weight = Double.parseDouble(etWeight.getText().toString().trim());
        } catch (NumberFormatException e) {
            Toast.makeText(this, R.string.fill_all_fields, Toast.LENGTH_SHORT).show();
            return;
        }
        if (age < 10 || age > 100) {
            etAge.setError(getString(R.string.error_age));
            return;
        }
        if (height < 100 || height > 250) {
            etHeight.setError(getString(R.string.error_height));
            return;
        }
        if (weight < 30 || weight > 300) {
            etWeight.setError(getString(R.string.error_weight));
            return;
        }

        // 2. Build the profile object
        UserProfile profile = new UserProfile();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            profile.setEmail(user.getEmail());
        }
        profile.setGender(rbFemale.isChecked() ? Gender.FEMALE : Gender.MALE);
        profile.setAge(age);
        profile.setHeightCm(height);
        profile.setWeightKg(weight);
        profile.setActivityLevel(ActivityLevel.values()[spActivity.getSelectedItemPosition()]);
        profile.setGoal(Goal.values()[spGoal.getSelectedItemPosition()]);

        List<String> allergies = new ArrayList<>();
        for (CheckBox box : allergyBoxes) {
            if (box.isChecked()) {
                allergies.add(box.getText().toString());
            }
        }
        profile.setAllergies(allergies);

        // 3. Save (the repository calculates the DailyTarget first)
        progress.setVisibility(View.VISIBLE);
        btnSave.setEnabled(false);
        repository.saveProfile(profile, new DataCallback<UserProfile>() {
            @Override
            public void onSuccess(UserProfile saved) {
                progress.setVisibility(View.GONE);
                btnSave.setEnabled(true);
                showTarget(saved.getDailyTarget());
                Toast.makeText(ProfileActivity.this, R.string.profile_saved, Toast.LENGTH_SHORT).show();

                if (firstTime) {
                    Intent intent = new Intent(ProfileActivity.this, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                }
            }

            @Override
            public void onError(String message) {
                progress.setVisibility(View.GONE);
                btnSave.setEnabled(true);
                Toast.makeText(ProfileActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showTarget(DailyTarget target) {
        if (target == null) {
            tvTargetResult.setText("");
            return;
        }
        tvTargetResult.setText(getString(R.string.target_result, target.getCalories(),
                target.getProteinGrams(), target.getCarbsGrams(), target.getFatGrams()));
    }

    /** 70.0 -> "70", 70.5 -> "70.5" */
    private String formatNumber(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((int) value);
        }
        return String.valueOf(value);
    }

}
