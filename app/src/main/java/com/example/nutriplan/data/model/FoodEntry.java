package com.example.nutriplan.data.model;

import java.util.UUID;

/**
 * One food eaten in a meal, e.g. "150 g of yogurt at breakfast" or "500 ml of Orangina".
 * The nutrients are already calculated for the grams eaten
 * (values per 100 g x grams / 100), so the journal does not need the API.
 */
public class FoodEntry {

    private String id;
    private String barcode;
    private String foodName;
    private MealType mealType;
    /** Quantity eaten, in "unit" (g or ml). The name stays "grams" for old Firestore data. */
    private double grams;
    private String unit = FoodProduct.UNIT_GRAMS;
    private double calories;
    private double proteins;
    private double carbohydrates;
    private double fat;
    private long timestamp;

    // Empty constructor needed by Firestore
    public FoodEntry() {
    }

    /** Creates an entry from a product of the Food area and the grams eaten. */
    public static FoodEntry fromProduct(FoodProduct product, MealType mealType, double grams) {
        FoodEntry entry = new FoodEntry();
        entry.id = UUID.randomUUID().toString();
        entry.barcode = product.getBarcode();
        entry.foodName = product.getDisplayName();
        entry.mealType = mealType;
        entry.grams = grams;
        entry.unit = product.getUnitOrGrams();
        entry.timestamp = System.currentTimeMillis();

        NutritionInfo n = product.getNutrition();
        if (n != null) {
            double ratio = grams / 100.0;
            entry.calories = valueOrZero(n.getEnergyKcal()) * ratio;
            entry.proteins = valueOrZero(n.getProteins()) * ratio;
            entry.carbohydrates = valueOrZero(n.getCarbohydrates()) * ratio;
            entry.fat = valueOrZero(n.getFat()) * ratio;
        }
        return entry;
    }

    private static double valueOrZero(Double value) {
        return value == null ? 0 : value;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getBarcode() { return barcode; }
    public void setBarcode(String barcode) { this.barcode = barcode; }

    public String getFoodName() { return foodName; }
    public void setFoodName(String foodName) { this.foodName = foodName; }

    public MealType getMealType() { return mealType; }
    public void setMealType(MealType mealType) { this.mealType = mealType; }

    public double getGrams() { return grams; }
    public void setGrams(double grams) { this.grams = grams; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public double getCalories() { return calories; }
    public void setCalories(double calories) { this.calories = calories; }

    public double getProteins() { return proteins; }
    public void setProteins(double proteins) { this.proteins = proteins; }

    public double getCarbohydrates() { return carbohydrates; }
    public void setCarbohydrates(double carbohydrates) { this.carbohydrates = carbohydrates; }

    public double getFat() { return fat; }
    public void setFat(double fat) { this.fat = fat; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
