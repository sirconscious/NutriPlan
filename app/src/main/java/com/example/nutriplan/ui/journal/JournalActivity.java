package com.example.nutriplan.ui.journal;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nutriplan.R;
import com.example.nutriplan.data.DataCallback;
import com.example.nutriplan.data.JournalRepository;
import com.example.nutriplan.data.model.FoodEntry;
import com.example.nutriplan.data.model.JournalDay;
import com.example.nutriplan.data.model.Meal;
import com.example.nutriplan.ui.food.FoodSearchActivity;
import com.example.nutriplan.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Food journal of one day. The foods are shown meal by meal
 * (Breakfast, Lunch, Dinner, Snack). Long click on a food = delete it.
 * "Add food" opens the search, then "Add to a meal" on the nutrition screen.
 */
public class JournalActivity extends AppCompatActivity {

    /** Date "yyyy-MM-dd" passed between screens (journal -> search -> nutrition). */
    public static final String EXTRA_DATE = "com.example.nutriplan.EXTRA_DATE";

    private TextView tvDate;
    private TextView tvTotals;
    private TextView tvEmpty;

    private final JournalRepository repository = new JournalRepository();
    private final List<FoodEntry> entries = new ArrayList<>();
    private FoodEntryAdapter adapter;

    private String currentDate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_journal);

        tvDate = findViewById(R.id.tvDate);
        tvTotals = findViewById(R.id.tvTotals);
        tvEmpty = findViewById(R.id.tvEmpty);
        ListView lvEntries = findViewById(R.id.lvEntries);
        Button btnPrev = findViewById(R.id.btnPrevDay);
        Button btnNext = findViewById(R.id.btnNextDay);
        Button btnAddFood = findViewById(R.id.btnAddFood);

        currentDate = DateUtils.today();

        adapter = new FoodEntryAdapter(this, entries);
        lvEntries.setAdapter(adapter);

        btnPrev.setOnClickListener(v -> changeDay(-1));
        btnNext.setOnClickListener(v -> changeDay(1));

        btnAddFood.setOnClickListener(v -> {
            Intent intent = new Intent(this, FoodSearchActivity.class);
            intent.putExtra(EXTRA_DATE, currentDate);
            startActivity(intent);
        });

        // Long click -> ask before deleting
        lvEntries.setOnItemLongClickListener((parent, view, position, id) -> {
            FoodEntry entry = entries.get(position);
            new AlertDialog.Builder(this)
                    .setTitle(R.string.delete_food_title)
                    .setMessage(getString(R.string.delete_food_message, entry.getFoodName()))
                    .setPositiveButton(R.string.delete, (dialog, which) -> deleteEntry(entry))
                    .setNegativeButton(R.string.cancel, null)
                    .show();
            return true;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDay(); // reload after adding a food
    }

    private void changeDay(int days) {
        currentDate = DateUtils.addDays(currentDate, days);
        loadDay();
    }

    private void loadDay() {
        tvDate.setText(currentDate.equals(DateUtils.today()) ? getString(R.string.today) : currentDate);
        repository.loadDay(currentDate, new DataCallback<JournalDay>() {
            @Override
            public void onSuccess(JournalDay day) {
                showDay(day);
            }

            @Override
            public void onError(String message) {
                Toast.makeText(JournalActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showDay(JournalDay day) {
        // Put the foods in meal order: all breakfast foods, then lunch, ...
        entries.clear();
        for (Meal meal : day.getMeals()) {
            entries.addAll(meal.getEntries());
        }
        adapter.notifyDataSetChanged();

        tvEmpty.setVisibility(entries.isEmpty() ? View.VISIBLE : View.GONE);
        tvTotals.setText(getString(R.string.journal_totals,
                (int) Math.round(day.getTotalCalories()),
                day.getTotalProteins(), day.getTotalCarbohydrates(), day.getTotalFat()));
    }

    private void deleteEntry(FoodEntry entry) {
        repository.deleteEntry(currentDate, entry.getId(), new DataCallback<JournalDay>() {
            @Override
            public void onSuccess(JournalDay day) {
                showDay(day);
                Toast.makeText(JournalActivity.this, R.string.food_deleted, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(JournalActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }
}
