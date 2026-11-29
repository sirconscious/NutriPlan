package com.example.nutriplan.data.model;

/**
 * What the user should eat per day: calories and macros in grams.
 * Made by CalorieCalculator and saved inside the user profile in Firestore.
 */
public class DailyTarget {

    private int calories;
    private int proteinGrams;
    private int carbsGrams;
    private int fatGrams;

    // Empty constructor needed by Firestore
    public DailyTarget() {
    }

    public DailyTarget(int calories, int proteinGrams, int carbsGrams, int fatGrams) {
        this.calories = calories;
        this.proteinGrams = proteinGrams;
        this.carbsGrams = carbsGrams;
        this.fatGrams = fatGrams;
    }

    public int getCalories() { return calories; }
    public void setCalories(int calories) { this.calories = calories; }

    public int getProteinGrams() { return proteinGrams; }
    public void setProteinGrams(int proteinGrams) { this.proteinGrams = proteinGrams; }

    public int getCarbsGrams() { return carbsGrams; }
    public void setCarbsGrams(int carbsGrams) { this.carbsGrams = carbsGrams; }

    public int getFatGrams() { return fatGrams; }
    public void setFatGrams(int fatGrams) { this.fatGrams = fatGrams; }
}
