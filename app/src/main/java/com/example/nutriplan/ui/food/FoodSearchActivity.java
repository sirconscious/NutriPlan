package com.example.nutriplan.ui.food;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.nutriplan.R;
import com.example.nutriplan.data.FoodRepository;
import com.example.nutriplan.data.model.FoodProduct;
import com.example.nutriplan.ui.journal.JournalActivity;

import java.util.ArrayList;
import java.util.List;

/**
 * Search screen: the user types a food name, we ask FoodRepository
 * (Open Food Facts when online, Room cache when offline) and show the
 * results in a ListView with our FoodAdapter (ArrayAdapter).
 * A click on a result opens NutritionActivity with the barcode in the Intent.
 */
public class FoodSearchActivity extends AppCompatActivity {

    private EditText etSearch;
    private ProgressBar progress;
    private TextView tvStatus;

    private FoodRepository repository;

    // The list shown by the adapter (we clear and refill it at each search)
    private final List<FoodProduct> results = new ArrayList<>();
    private FoodAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_food_search);

        etSearch = findViewById(R.id.etSearch);
        Button btnGo = findViewById(R.id.btnGo);
        progress = findViewById(R.id.progressSearch);
        tvStatus = findViewById(R.id.tvSearchStatus);
        ListView lvResults = findViewById(R.id.lvResults);

        repository = new FoodRepository(this);

        adapter = new FoodAdapter(this, results);
        lvResults.setAdapter(adapter);

        // Click on a result -> nutrition screen
        lvResults.setOnItemClickListener((parent, view, position, id) -> {
            FoodProduct product = results.get(position);
            Intent intent = new Intent(this, NutritionActivity.class);
            intent.putExtra(NutritionActivity.EXTRA_BARCODE, product.getBarcode());
            // Forward the journal date if we come from the journal (can be null)
            intent.putExtra(JournalActivity.EXTRA_DATE, getIntent().getStringExtra(JournalActivity.EXTRA_DATE));
            startActivity(intent);
        });

        btnGo.setOnClickListener(v -> doSearch());

        // The "search" key of the keyboard also starts the search
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                doSearch();
                return true;
            }
            return false;
        });
    }

    private void doSearch() {
        String text = etSearch.getText().toString().trim();
        if (text.length() < 2) {
            Toast.makeText(this, R.string.search_type_something, Toast.LENGTH_SHORT).show();
            return;
        }

        progress.setVisibility(View.VISIBLE);
        tvStatus.setVisibility(View.GONE);

        repository.searchByName(text, new FoodRepository.SearchCallback() {
            @Override
            public void onResults(List<FoodProduct> products, boolean fromCache) {
                runOnUiThread(() -> showResults(products, fromCache));
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    progress.setVisibility(View.GONE);
                    results.clear();
                    adapter.notifyDataSetChanged();
                    tvStatus.setVisibility(View.VISIBLE);
                    tvStatus.setText(message);
                    Toast.makeText(FoodSearchActivity.this, message, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void showResults(List<FoodProduct> products, boolean fromCache) {
        progress.setVisibility(View.GONE);

        results.clear();
        results.addAll(products);
        adapter.notifyDataSetChanged();

        if (products.isEmpty()) {
            tvStatus.setVisibility(View.VISIBLE);
            tvStatus.setText(R.string.search_empty);
        } else if (fromCache) {
            tvStatus.setVisibility(View.VISIBLE);
            tvStatus.setText(R.string.search_offline_results);
        } else {
            tvStatus.setVisibility(View.GONE);
        }
    }
}
