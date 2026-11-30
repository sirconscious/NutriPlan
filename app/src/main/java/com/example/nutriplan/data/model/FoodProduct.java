package com.example.nutriplan.data.model;

import androidx.annotation.NonNull;
import androidx.room.Embedded;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * A food product (for example a yogurt or a can of soda).
 *
 * It is a Room entity, so every product we get from Open Food Facts is saved
 * in the local table "food_products". The barcode is the primary key, so
 * scanning the same product twice reads it from the phone instead of the API.
 */
@Entity(tableName = "food_products")
public class FoodProduct {

    public static final String UNIT_GRAMS = "g";
    public static final String UNIT_ML = "ml";

    @PrimaryKey
    @NonNull
    private String barcode = "";

    private String name;
    private String brand;
    private String imageUrl;

    /** Nutri-Score letter (a, b, c, d or e), can be null. */
    private String nutriScore;

    /** Allergens as a readable text, e.g. "milk, gluten". Used later by the Journal allergy check. */
    private String allergens;

    /** "g" for food, "ml" for drinks. All values are per 100 g or per 100 ml. */
    private String unit = UNIT_GRAMS;

    /** Package size as written, e.g. "50 cl" (can be null). */
    private String quantityText;

    /** Package size in g or ml, e.g. 500 (null if unknown). */
    private Double packageQuantity;

    /** One portion in g or ml, e.g. 250 (null if unknown). */
    private Double servingQuantity;

    /** When we saved this product in the cache (System.currentTimeMillis()). */
    private long lastUpdated;

    // All nutrition columns are stored in the same table with the prefix "nutr_"
    @Embedded(prefix = "nutr_")
    private NutritionInfo nutrition;

    // Empty constructor needed by Room
    public FoodProduct() {
    }

    /** Name to show on screen, with a fallback when Open Food Facts has no name. */
    public String getDisplayName() {
        if (name == null || name.trim().isEmpty()) {
            return "Unknown product (" + barcode + ")";
        }
        return name;
    }

    /** Never null: "g" if we do not know. */
    public String getUnitOrGrams() {
        return UNIT_ML.equals(unit) ? UNIT_ML : UNIT_GRAMS;
    }

    @NonNull
    public String getBarcode() { return barcode; }
    public void setBarcode(@NonNull String barcode) { this.barcode = barcode; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getNutriScore() { return nutriScore; }
    public void setNutriScore(String nutriScore) { this.nutriScore = nutriScore; }

    public String getAllergens() { return allergens; }
    public void setAllergens(String allergens) { this.allergens = allergens; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public String getQuantityText() { return quantityText; }
    public void setQuantityText(String quantityText) { this.quantityText = quantityText; }

    public Double getPackageQuantity() { return packageQuantity; }
    public void setPackageQuantity(Double packageQuantity) { this.packageQuantity = packageQuantity; }

    public Double getServingQuantity() { return servingQuantity; }
    public void setServingQuantity(Double servingQuantity) { this.servingQuantity = servingQuantity; }

    public long getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(long lastUpdated) { this.lastUpdated = lastUpdated; }

    public NutritionInfo getNutrition() { return nutrition; }
    public void setNutrition(NutritionInfo nutrition) { this.nutrition = nutrition; }
}
