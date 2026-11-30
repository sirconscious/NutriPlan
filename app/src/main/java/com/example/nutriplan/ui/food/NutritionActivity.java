package com.example.nutriplan.ui.food;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.nutriplan.R;
import com.example.nutriplan.data.FoodRepository;
import com.example.nutriplan.data.model.FoodProduct;
import com.example.nutriplan.data.model.NutritionInfo;
import com.example.nutriplan.ui.journal.AddToMealDialog;
import com.example.nutriplan.ui.journal.JournalActivity;
import com.example.nutriplan.util.DateUtils;

import java.util.Locale;

/**
 * Nutrition screen: receives a barcode in the Intent (EXTRA_BARCODE),
 * asks FoodRepository for the product (Room first, then Open Food Facts),
 * and shows its nutrition values per 100 g.
 */
public class NutritionActivity extends AppCompatActivity {

    /** Key used with putExtra / getStringExtra to pass the barcode. */
    public static final String EXTRA_BARCODE = "com.example.nutriplan.EXTRA_BARCODE";

    private ProgressBar progress;
    private TextView tvMessage;
    private LinearLayout layoutContent;

    private FoodRepository repository;

    // The product currently shown (null until it is loaded)
    private FoodProduct currentProduct;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nutrition);

        progress = findViewById(R.id.progressNutrition);
        tvMessage = findViewById(R.id.tvMessage);
        layoutContent = findViewById(R.id.layoutContent);
        Button btnAddToMeal = findViewById(R.id.btnAddToMeal);
        Button btnScanAnother = findViewById(R.id.btnScanAnother);

        repository = new FoodRepository(this);

        btnAddToMeal.setOnClickListener(v -> onAddToMealClicked());
        btnScanAnother.setOnClickListener(v -> {
            Intent intent = new Intent(this, ScanActivity.class);
            intent.putExtra(JournalActivity.EXTRA_DATE, getIntent().getStringExtra(JournalActivity.EXTRA_DATE));
            startActivity(intent);
            finish();
        });

        String barcode = getIntent().getStringExtra(EXTRA_BARCODE);
        if (barcode == null || barcode.isEmpty()) {
            showMessage(getString(R.string.barcode_empty));
            return;
        }
        loadProduct(barcode);
    }

    private void loadProduct(String barcode) {
        progress.setVisibility(View.VISIBLE);

        repository.getProductByBarcode(barcode, new FoodRepository.ProductCallback() {
            // The repository calls us from a background thread -> runOnUiThread
            @Override
            public void onProductFound(FoodProduct product, boolean fromCache) {
                runOnUiThread(() -> showProduct(product, fromCache));
            }

            @Override
            public void onProductNotFound(String code) {
                runOnUiThread(() -> showMessage(getString(R.string.product_not_found, code)));
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> showMessage(message));
            }
        });
    }

    private void showProduct(FoodProduct product, boolean fromCache) {
        currentProduct = product;
        progress.setVisibility(View.GONE);
        tvMessage.setVisibility(View.GONE);
        layoutContent.setVisibility(View.VISIBLE);

        setText(R.id.tvName, product.getDisplayName());
        setText(R.id.tvBrand, product.getBrand() != null ? product.getBrand() : "");
        String barcodeLine = "Barcode: " + product.getBarcode();
        if (product.getQuantityText() != null && !product.getQuantityText().isEmpty()) {
            barcodeLine += "  ·  " + getString(R.string.package_size, product.getQuantityText());
        }
        setText(R.id.tvBarcode, barcodeLine);
        // "Per 100 g" for food, "Per 100 ml" for drinks
        setText(R.id.tvPer100, getString(R.string.per_100_unit, product.getUnitOrGrams()));

        showNutriScore(product.getNutriScore());

        NutritionInfo n = product.getNutrition();
        if (n == null) {
            n = new NutritionInfo(); // all values unknown
        }
        setText(R.id.tvEnergy, format(n.getEnergyKcal(), "kcal"));
        setText(R.id.tvProteins, format(n.getProteins(), "g"));
        setText(R.id.tvCarbs, format(n.getCarbohydrates(), "g"));
        setText(R.id.tvSugars, format(n.getSugars(), "g"));
        setText(R.id.tvFat, format(n.getFat(), "g"));
        setText(R.id.tvSaturatedFat, format(n.getSaturatedFat(), "g"));
        setText(R.id.tvFiber, format(n.getFiber(), "g"));
        setText(R.id.tvSalt, format(n.getSalt(), "g"));

        String allergens = product.getAllergens();
        if (allergens == null || allergens.trim().isEmpty()) {
            setText(R.id.tvAllergens, getString(R.string.no_allergens));
        } else {
            setText(R.id.tvAllergens, getString(R.string.allergens_format, allergens));
        }
        // The allergy check with the user's profile is done in AddToMealDialog

        setText(R.id.tvSource, getString(fromCache ? R.string.from_cache : R.string.from_internet));
    }

    /** Opens the "add to a meal" flow (allergy check, then meal + grams). */
    private void onAddToMealClicked() {
        if (currentProduct == null) {
            return;
        }
        // Date of the journal we come from, or today
        String date = getIntent().getStringExtra(JournalActivity.EXTRA_DATE);
        if (date == null) {
            date = DateUtils.today();
        }
        AddToMealDialog.show(this, currentProduct, date);
    }

    /** Colored rounded badge "Nutri-Score: A" (official colors), hidden if unknown. */
    private void showNutriScore(String score) {
        TextView tvScore = findViewById(R.id.tvNutriScore);
        if (score == null || score.length() != 1) {
            tvScore.setVisibility(View.GONE);
            return;
        }
        int colorRes;
        switch (score.toLowerCase(Locale.ROOT)) {
            case "a": colorRes = R.color.nutriscore_a; break;
            case "b": colorRes = R.color.nutriscore_b; break;
            case "c": colorRes = R.color.nutriscore_c; break;
            case "d": colorRes = R.color.nutriscore_d; break;
            case "e": colorRes = R.color.nutriscore_e; break;
            default:
                tvScore.setVisibility(View.GONE);
                return;
        }
        GradientDrawable badge = new GradientDrawable();
        badge.setColor(ContextCompat.getColor(this, colorRes));
        badge.setCornerRadius(12 * getResources().getDisplayMetrics().density);
        tvScore.setBackground(badge);
        tvScore.setText(getString(R.string.nutriscore_format, score.toUpperCase(Locale.ROOT)));
        tvScore.setVisibility(View.VISIBLE);
    }

    private void showMessage(String message) {
        progress.setVisibility(View.GONE);
        layoutContent.setVisibility(View.GONE);
        tvMessage.setVisibility(View.VISIBLE);
        tvMessage.setText(message);
    }

    private void setText(int viewId, String text) {
        TextView tv = findViewById(viewId);
        tv.setText(text);
    }

    /** 12.345 -> "12.3 g", null -> "–" */
    private String format(Double value, String unit) {
        if (value == null) {
            return getString(R.string.unknown_value);
        }
        return String.format(Locale.getDefault(), "%.1f %s", value, unit);
    }
}
