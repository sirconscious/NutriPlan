package com.example.nutriplan.data.model;

/** One line of the shopping list, with a checkbox. */
public class ShoppingItem {

    private String name;
    private double grams; // 0 = no quantity (item added by hand)
    private boolean checked;

    // Empty constructor needed by Firestore
    public ShoppingItem() {
    }

    public ShoppingItem(String name, double grams) {
        this.name = name;
        this.grams = grams;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public double getGrams() { return grams; }
    public void setGrams(double grams) { this.grams = grams; }

    public boolean isChecked() { return checked; }
    public void setChecked(boolean checked) { this.checked = checked; }
}
