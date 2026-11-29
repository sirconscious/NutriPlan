package com.example.nutriplan.data.model;

/** The 4 meals of a day (a JournalDay has 1 to 4 of them). */
public enum MealType {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner"),
    SNACK("Snack");

    private final String label;

    MealType(String label) {
        this.label = label;
    }

    public String getLabel() { return label; }

    public static String[] labels() {
        MealType[] all = values();
        String[] labels = new String[all.length];
        for (int i = 0; i < all.length; i++) {
            labels[i] = all[i].label;
        }
        return labels;
    }
}
