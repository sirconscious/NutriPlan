package com.example.nutriplan.ui.journal;

import android.app.Activity;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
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
 *   2. Dialog to choose the meal (Spinner) and the quantity in g or ml (EditText),
 *      with quick buttons: 100 g/ml, 1 portion, whole package.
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
        TextView tvUnit = view.findViewById(R.id.tvUnit);
        TextView tvPreview = view.findViewById(R.id.tvCaloriesPreview);
        Button btnQty100 = view.findViewById(R.id.btnQty100);
        Button btnQtyPortion = view.findViewById(R.id.btnQtyPortion);
        Button btnQtyPackage = view.findViewById(R.id.btnQtyPackage);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(activity,
                android.R.layout.simple_spinner_dropdown_item, MealType.labels());
        spMealType.setAdapter(adapter);
        spMealType.setSelection(guessMealType().ordinal());

        // Unit: "g" for food, "ml" for drinks
        String unit = product.getUnitOrGrams();
        tvUnit.setText(unit);

        // Live calories: updated every time the quantity changes
        etGrams.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                double quantity = parseQuantity(s.toString());
                Double kcalPer100 = product.getNutrition() != null ? product.getNutrition().getEnergyKcal() : null;
                if (quantity > 0 && kcalPer100 != null) {
                    tvPreview.setText(activity.getString(R.string.qty_calories_preview,
                            (int) Math.round(kcalPer100 * quantity / 100)));
                } else {
                    tvPreview.setText("");
                }
            }
        });

        // Quick choice buttons: 100 g/ml, 1 portion, whole package
        btnQty100.setText(activity.getString(R.string.qty_100, unit));
        btnQty100.setOnClickListener(v -> etGrams.setText("100"));

        Double portion = product.getServingQuantity();
        if (portion != null && portion > 0) {
            btnQtyPortion.setVisibility(View.VISIBLE);
            btnQtyPortion.setText(activity.getString(R.string.qty_portion, formatQuantity(portion, unit)));
            btnQtyPortion.setOnClickListener(v -> etGrams.setText(formatNumber(portion)));
        }
        Double pack = product.getPackageQuantity();
        if (pack != null && pack > 0) {
            btnQtyPackage.setVisibility(View.VISIBLE);
            btnQtyPackage.setText(activity.getString(R.string.qty_package, formatQuantity(pack, unit)));
            btnQtyPackage.setOnClickListener(v -> etGrams.setText(formatNumber(pack)));
        }

        // Start value: one portion if known, else the package for drinks (a can, a bottle), else 100
        double start = 100;
        if (portion != null && portion > 0) {
            start = portion;
        } else if (pack != null && pack > 0 && pack <= 1000 && FoodProduct.UNIT_ML.equals(unit)) {
            start = pack;
        }
        etGrams.setText(formatNumber(start));

        AlertDialog.Builder builder = new AlertDialog.Builder(activity)
                .setTitle(product.getDisplayName())
                .setView(view);

        // Open Food Facts has no calories for this product: tell the user before adding
        if (product.getNutrition() == null || !product.getNutrition().hasCalories()) {
            builder.setMessage(R.string.no_calories_warning);
        }

        builder
                .setPositiveButton(R.string.add, (dialog, which) -> {
                    double grams = parseQuantity(etGrams.getText().toString());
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

    /** "250,5" or "250.5" -> 250.5, bad text -> 0 */
    private static double parseQuantity(String text) {
        try {
            return Double.parseDouble(text.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** 500.0 -> "500", 12.5 -> "12.5" */
    private static String formatNumber(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((int) value);
        }
        return String.valueOf(value);
    }

    /** 500 ml -> "500 ml", 1500 ml -> "1.5 L", 1000 g -> "1 kg" */
    static String formatQuantity(double value, String unit) {
        if (value >= 1000) {
            return formatNumber(value / 1000) + (FoodProduct.UNIT_ML.equals(unit) ? " L" : " kg");
        }
        return formatNumber(value) + " " + unit;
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
