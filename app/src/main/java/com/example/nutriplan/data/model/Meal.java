package com.example.nutriplan.data.model;

import java.util.ArrayList;
import java.util.List;

/**
 * One meal of a day (breakfast, lunch, dinner or snack) with its foods.
 * It is built by JournalDay.getMeals(), it is not saved on its own.
 */
public class Meal {

    private final MealType type;
    private final List<FoodEntry> entries = new ArrayList<>();

    public Meal(MealType type) {
        this.type = type;
    }

    public MealType getType() { return type; }

    public List<FoodEntry> getEntries() { return entries; }

    public double getTotalCalories() {
        double total = 0;
        for (FoodEntry e : entries) {
            total += e.getCalories();
        }
        return total;
    }
}
