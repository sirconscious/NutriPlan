package com.example.nutriplan.data.model;

/**
 * Nutrition values of a food product, always per 100 g (or 100 ml).
 *
 * The values come from Open Food Facts. Some products do not have every value,
 * so each field is a Double that can be null ("unknown").
 *
 * This class is stored inside the FoodProduct table with @Embedded,
 * so it has no table of its own.
 */
public class NutritionInfo {

    private Double energyKcal;
    private Double proteins;
    private Double carbohydrates;
    private Double sugars;
    private Double fat;
    private Double saturatedFat;
    private Double fiber;
    private Double salt;

    // Empty constructor needed by Room
    public NutritionInfo() {
    }

    /** Returns true if we know at least the calories of the product. */
    public boolean hasCalories() {
        return energyKcal != null;
    }

    public Double getEnergyKcal() { return energyKcal; }
    public void setEnergyKcal(Double energyKcal) { this.energyKcal = energyKcal; }

    public Double getProteins() { return proteins; }
    public void setProteins(Double proteins) { this.proteins = proteins; }

    public Double getCarbohydrates() { return carbohydrates; }
    public void setCarbohydrates(Double carbohydrates) { this.carbohydrates = carbohydrates; }

    public Double getSugars() { return sugars; }
    public void setSugars(Double sugars) { this.sugars = sugars; }

    public Double getFat() { return fat; }
    public void setFat(Double fat) { this.fat = fat; }

    public Double getSaturatedFat() { return saturatedFat; }
    public void setSaturatedFat(Double saturatedFat) { this.saturatedFat = saturatedFat; }

    public Double getFiber() { return fiber; }
    public void setFiber(Double fiber) { this.fiber = fiber; }

    public Double getSalt() { return salt; }
    public void setSalt(Double salt) { this.salt = salt; }
}
