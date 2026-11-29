package com.example.nutriplan.data.model;

import java.util.UUID;

/** A food the user plans to eat on a day, e.g. "Lunch: rice 200 g". */
public class PlannedMeal {

    private String id;
    private MealType mealType;
    private String foodName;
    private double grams;

    // Empty constructor needed by Firestore
    public PlannedMeal() {
    }

    public PlannedMeal(MealType mealType, String foodName, double grams) {
        this.id = UUID.randomUUID().toString();
        this.mealType = mealType;
        this.foodName = foodName;
        this.grams = grams;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public MealType getMealType() { return mealType; }
    public void setMealType(MealType mealType) { this.mealType = mealType; }

    public String getFoodName() { return foodName; }
    public void setFoodName(String foodName) { this.foodName = foodName; }

    public double getGrams() { return grams; }
    public void setGrams(double grams) { this.grams = grams; }
}
