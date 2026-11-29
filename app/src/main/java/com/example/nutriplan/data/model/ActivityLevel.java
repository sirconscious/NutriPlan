package com.example.nutriplan.data.model;

/**
 * How active the user is. Each level has a factor that multiplies
 * the BMR (calories burned at rest) to get the daily needs.
 */
public enum ActivityLevel {
    SEDENTARY("Sedentary (little or no sport)", 1.2),
    LIGHT("Light (sport 1-3 days/week)", 1.375),
    MODERATE("Moderate (sport 3-5 days/week)", 1.55),
    ACTIVE("Active (sport 6-7 days/week)", 1.725),
    VERY_ACTIVE("Very active (hard sport every day)", 1.9);

    private final String label;
    private final double factor;

    ActivityLevel(String label, double factor) {
        this.label = label;
        this.factor = factor;
    }

    public String getLabel() { return label; }

    public double getFactor() { return factor; }

    /** Labels for a Spinner (same order as values()). */
    public static String[] labels() {
        ActivityLevel[] all = values();
        String[] labels = new String[all.length];
        for (int i = 0; i < all.length; i++) {
            labels[i] = all[i].label;
        }
        return labels;
    }
}
