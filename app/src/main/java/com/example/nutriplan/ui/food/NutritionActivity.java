package com.example.nutriplan.ui.food;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.nutriplan.R;
import com.example.nutriplan.data.FoodRepository;
import com.example.nutriplan.data.model.FoodProduct;
import com.example.nutriplan.data.model.NutritionInfo;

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
            startActivity(new Intent(this, ScanActivity.class));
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
        setText(R.id.tvBarcode, "Barcode: " + product.getBarcode());

        String score = product.getNutriScore();
        if (score != null && score.length() == 1) {
            setText(R.id.tvNutriScore, getString(R.string.nutriscore_format, score.toUpperCase(Locale.ROOT)));
        } else {
            setText(R.id.tvNutriScore, "");
        }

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
        // TODO (Journal / allergy check, teammate): compare product.getAllergens()
        //  with the user's allergies from Firestore and show a warning here.

        setText(R.id.tvSource, getString(fromCache ? R.string.from_cache : R.string.from_internet));
    }

    /**
     * Hook for the Journal part (teammate).
     * TODO (Journal): open the "add to meal" screen, for example:
     *   Intent i = new Intent(this, AddMealActivity.class);
     *   i.putExtra(NutritionActivity.EXTRA_BARCODE, currentProduct.getBarcode());
     *   startActivity(i);
     * The Journal screen can then get the full product with
     *   new FoodRepository(this).getProductByBarcode(barcode, callback)
     * (it will come from the Room cache, so it works offline).
     */
    private void onAddToMealClicked() {
        if (currentProduct == null) {
            return;
        }
        Toast.makeText(this, R.string.add_to_meal_todo, Toast.LENGTH_SHORT).show();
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
