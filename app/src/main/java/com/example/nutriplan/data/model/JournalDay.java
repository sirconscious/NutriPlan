package com.example.nutriplan.data.model;

import com.google.firebase.firestore.Exclude;

import java.util.ArrayList;
import java.util.List;

/**
 * The food journal of one day, saved at users/{uid}/journal/{yyyy-MM-dd}.
 *
 * In Firestore we keep a simple list of FoodEntry (each one knows its MealType).
 * getMeals() groups them into 1 to 4 Meal objects for the screens.
 * Methods with @Exclude are calculated, they are not saved in Firestore.
 */
public class JournalDay {

    private String date; // "yyyy-MM-dd"
    private List<FoodEntry> entries = new ArrayList<>();

    // Empty constructor needed by Firestore
    public JournalDay() {
    }

    public JournalDay(String date) {
        this.date = date;
    }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public List<FoodEntry> getEntries() { return entries; }
    public void setEntries(List<FoodEntry> entries) { this.entries = entries; }

    /** Only the meals that have at least one food, in the order Breakfast, Lunch, Dinner, Snack. */
    @Exclude
    public List<Meal> getMeals() {
        List<Meal> meals = new ArrayList<>();
        for (MealType type : MealType.values()) {
            Meal meal = new Meal(type);
            for (FoodEntry e : entries) {
                if (e.getMealType() == type) {
                    meal.getEntries().add(e);
                }
            }
            if (!meal.getEntries().isEmpty()) {
                meals.add(meal);
            }
        }
        return meals;
    }

    @Exclude
    public double getTotalCalories() {
        double total = 0;
        for (FoodEntry e : entries) total += e.getCalories();
        return total;
    }

    @Exclude
    public double getTotalProteins() {
        double total = 0;
        for (FoodEntry e : entries) total += e.getProteins();
        return total;
    }

    @Exclude
    public double getTotalCarbohydrates() {
        double total = 0;
        for (FoodEntry e : entries) total += e.getCarbohydrates();
        return total;
    }

    @Exclude
    public double getTotalFat() {
        double total = 0;
        for (FoodEntry e : entries) total += e.getFat();
        return total;
    }
}
