package com.example.nutriplan.data.model;

import java.util.ArrayList;
import java.util.List;

/** The planned meals of one day, saved at users/{uid}/mealPlans/{yyyy-MM-dd}. */
public class MealPlan {

    private String date;
    private List<PlannedMeal> meals = new ArrayList<>();

    // Empty constructor needed by Firestore
    public MealPlan() {
    }

    public MealPlan(String date) {
        this.date = date;
    }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public List<PlannedMeal> getMeals() { return meals; }
    public void setMeals(List<PlannedMeal> meals) { this.meals = meals; }
}
