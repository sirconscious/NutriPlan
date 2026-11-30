package com.example.nutriplan.ui.journal;

import android.app.Activity;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.example.nutriplan.R;
import com.example.nutriplan.data.DataCallback;
import com.example.nutriplan.data.JournalRepository;
import com.example.nutriplan.data.ProfileRepository;
import com.example.nutriplan.data.model.FoodEntry;
import com.example.nutriplan.data.model.FoodProduct;
import com.example.nutriplan.data.model.JournalDay;
import com.example.nutriplan.data.model.MealType;
import com.example.nutriplan.data.model.UserProfile;
import com.example.nutriplan.util.AllergyChecker;

import java.util.Calendar;
import java.util.List;

/**
 * "Add to a meal" flow, started from NutritionActivity:
 *   1. Allergy check: compare the product allergens with the profile allergies.
 *      If there is a problem -> warning dialog ("Add anyway?").
 *   2. Dialog to choose the meal (Spinner) and the grams (EditText).
 *   3. Save a FoodEntry in the journal of the day.
 */
public class AddToMealDialog {

    public static void show(Activity activity, FoodProduct product, String date) {
        new ProfileRepository().loadProfile(new DataCallback<UserProfile>() {
            @Override
            public void onSuccess(UserProfile profile) {
                List<String> problems = AllergyChecker.findProblems(product,
                        profile != null ? profile.getAllergies() : null);
                if (problems.isEmpty()) {
                    showMealChooser(activity, product, date);
                } else {
                    showAllergyWarning(activity, product, date, problems);
                }
            }

            @Override
            public void onError(String message) {
                // Could not read the profile: we still let the user add the food
                showMealChooser(activity, product, date);
            }
        });
    }

    private static void showAllergyWarning(Activity activity, FoodProduct product, String date,
                                           List<String> problems) {
        if (activity.isFinishing()) return;
        new AlertDialog.Builder(activity)
                .setTitle(R.string.allergy_warning_title)
                .setMessage(activity.getString(R.string.allergy_warning_message,
                        TextUtils.join(", ", problems)))
                .setPositiveButton(R.string.add_anyway, (dialog, which) ->
                        showMealChooser(activity, product, date))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private static void showMealChooser(Activity activity, FoodProduct product, String date) {
        if (activity.isFinishing()) return;

        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_add_to_meal, null);
        Spinner spMealType = view.findViewById(R.id.spMealType);
        EditText etGrams = view.findViewById(R.id.etGrams);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(activity,
                android.R.layout.simple_spinner_dropdown_item, MealType.labels());
        spMealType.setAdapter(adapter);
        spMealType.setSelection(guessMealType().ordinal());
        etGrams.setText("100");

        AlertDialog.Builder builder = new AlertDialog.Builder(activity)
                .setTitle(product.getDisplayName())
                .setView(view);

        // Open Food Facts has no calories for this product: tell the user before adding
        if (product.getNutrition() == null || !product.getNutrition().hasCalories()) {
            builder.setMessage(R.string.no_calories_warning);
        }

        builder
                .setPositiveButton(R.string.add, (dialog, which) -> {
                    double grams;
                    try {
                        grams = Double.parseDouble(etGrams.getText().toString().trim());
                    } catch (NumberFormatException e) {
                        grams = 0;
                    }
                    if (grams <= 0 || grams > 5000) {
                        Toast.makeText(activity, R.string.error_grams, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    MealType type = MealType.values()[spMealType.getSelectedItemPosition()];
                    saveEntry(activity, FoodEntry.fromProduct(product, type, grams), date);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private static void saveEntry(Activity activity, FoodEntry entry, String date) {
        new JournalRepository().addEntry(date, entry, new DataCallback<JournalDay>() {
            @Override
            public void onSuccess(JournalDay day) {
                Toast.makeText(activity, activity.getString(R.string.food_added,
                        entry.getMealType().getLabel(), (int) Math.round(entry.getCalories())),
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    /** Proposes a meal from the time of day. */
    private static MealType guessMealType() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 11) return MealType.BREAKFAST;
        if (hour < 15) return MealType.LUNCH;
        if (hour < 18) return MealType.SNACK;
        return MealType.DINNER;
    }
}
