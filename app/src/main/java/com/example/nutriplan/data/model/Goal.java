package com.example.nutriplan.data.model;

/** What the user wants. The calorie change is added to the daily needs. */
public enum Goal {
    LOSE_WEIGHT("Lose weight", -500),
    MAINTAIN("Keep my weight", 0),
    GAIN_WEIGHT("Gain weight / muscle", 300);

    private final String label;
    private final int calorieChange;

    Goal(String label, int calorieChange) {
        this.label = label;
        this.calorieChange = calorieChange;
    }

    public String getLabel() { return label; }

    public int getCalorieChange() { return calorieChange; }

    public static String[] labels() {
        Goal[] all = values();
        String[] labels = new String[all.length];
        for (int i = 0; i < all.length; i++) {
            labels[i] = all[i].label;
        }
        return labels;
    }
}
