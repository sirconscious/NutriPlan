package com.example.nutriplan.ui.plan;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nutriplan.R;
import com.example.nutriplan.data.DataCallback;
import com.example.nutriplan.data.MealPlanRepository;
import com.example.nutriplan.data.model.MealPlan;
import com.example.nutriplan.data.model.MealType;
import com.example.nutriplan.data.model.PlannedMeal;
import com.example.nutriplan.data.model.ShoppingList;
import com.example.nutriplan.util.DateUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Meal plan: the user plans foods for each day (PlannedMeal).
 * "Make shopping list" adds up the plans of 7 days into a ShoppingList.
 */
public class MealPlanActivity extends AppCompatActivity {

    private static final int SHOPPING_DAYS = 7;

    private TextView tvDate;
    private TextView tvEmpty;

    private final MealPlanRepository repository = new MealPlanRepository();
    private final List<PlannedMeal> meals = new ArrayList<>();
    private PlannedMealAdapter adapter;

    private String currentDate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_meal_plan);

        tvDate = findViewById(R.id.tvDate);
        tvEmpty = findViewById(R.id.tvEmpty);
        ListView lvPlanned = findViewById(R.id.lvPlanned);
        Button btnPrev = findViewById(R.id.btnPrevDay);
        Button btnNext = findViewById(R.id.btnNextDay);
        Button btnAdd = findViewById(R.id.btnAddPlanned);
        Button btnShopping = findViewById(R.id.btnMakeShoppingList);

        currentDate = DateUtils.today();
        adapter = new PlannedMealAdapter(this, meals);
        lvPlanned.setAdapter(adapter);

        btnPrev.setOnClickListener(v -> changeDay(-1));
        btnNext.setOnClickListener(v -> changeDay(1));
        btnAdd.setOnClickListener(v -> showAddDialog());
        btnShopping.setOnClickListener(v -> makeShoppingList());

        lvPlanned.setOnItemLongClickListener((parent, view, position, id) -> {
            PlannedMeal meal = meals.get(position);
            new AlertDialog.Builder(this)
                    .setTitle(R.string.delete_food_title)
                    .setMessage(getString(R.string.delete_food_message, meal.getFoodName()))
                    .setPositiveButton(R.string.delete, (dialog, which) -> deleteMeal(meal))
                    .setNegativeButton(R.string.cancel, null)
                    .show();
            return true;
        });

        loadPlan();
    }

    private void changeDay(int days) {
        currentDate = DateUtils.addDays(currentDate, days);
        loadPlan();
    }

    private void loadPlan() {
        tvDate.setText(currentDate.equals(DateUtils.today()) ? getString(R.string.today) : currentDate);
        repository.loadPlan(currentDate, planCallback);
    }

    /** Same callback for load, add and delete: show the plan of the day. */
    private final DataCallback<MealPlan> planCallback = new DataCallback<MealPlan>() {
        @Override
        public void onSuccess(MealPlan plan) {
            meals.clear();
            meals.addAll(plan.getMeals());
            // Sort by meal: breakfast first, snack last
            Collections.sort(meals, (a, b) -> Integer.compare(order(a), order(b)));
            adapter.notifyDataSetChanged();
            tvEmpty.setVisibility(meals.isEmpty() ? View.VISIBLE : View.GONE);
        }

        @Override
        public void onError(String message) {
            Toast.makeText(MealPlanActivity.this, message, Toast.LENGTH_LONG).show();
        }
    };

    private static int order(PlannedMeal meal) {
        return meal.getMealType() != null ? meal.getMealType().ordinal() : 99;
    }

    private void showAddDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_planned_meal, null);
        Spinner spMealType = view.findViewById(R.id.spMealType);
        EditText etFoodName = view.findViewById(R.id.etFoodName);
        EditText etGrams = view.findViewById(R.id.etGrams);

        spMealType.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, MealType.labels()));
        etGrams.setText("100");

        new AlertDialog.Builder(this)
                .setTitle(R.string.btn_add_planned)
                .setView(view)
                .setPositiveButton(R.string.add, (dialog, which) -> {
                    String name = etFoodName.getText().toString().trim();
                    double grams;
                    try {
                        grams = Double.parseDouble(etGrams.getText().toString().trim());
                    } catch (NumberFormatException e) {
                        grams = 0;
                    }
                    if (name.isEmpty() || grams <= 0) {
                        Toast.makeText(this, R.string.fill_all_fields, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    MealType type = MealType.values()[spMealType.getSelectedItemPosition()];
                    repository.addPlannedMeal(currentDate, new PlannedMeal(type, name, grams), planCallback);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void deleteMeal(PlannedMeal meal) {
        repository.deletePlannedMeal(currentDate, meal.getId(), planCallback);
    }

    private void makeShoppingList() {
        String endDate = DateUtils.addDays(currentDate, SHOPPING_DAYS - 1);
        repository.generateShoppingList(currentDate, endDate, new DataCallback<ShoppingList>() {
            @Override
            public void onSuccess(ShoppingList list) {
                Toast.makeText(MealPlanActivity.this,
                        getString(R.string.shopping_generated, list.getItems().size()),
                        Toast.LENGTH_SHORT).show();
                startActivity(new Intent(MealPlanActivity.this, ShoppingListActivity.class));
            }

            @Override
            public void onError(String message) {
                Toast.makeText(MealPlanActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }
}
