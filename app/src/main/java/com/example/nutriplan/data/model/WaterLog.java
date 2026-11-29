package com.example.nutriplan.data.model;

/** Glasses of water drunk in one day, saved at users/{uid}/waterLogs/{yyyy-MM-dd}. */
public class WaterLog {

    public static final int DEFAULT_GOAL = 8; // 8 glasses of 250 ml = 2 L

    private String date;
    private int glasses;
    private int goalGlasses = DEFAULT_GOAL;

    // Empty constructor needed by Firestore
    public WaterLog() {
    }

    public WaterLog(String date) {
        this.date = date;
    }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public int getGlasses() { return glasses; }
    public void setGlasses(int glasses) { this.glasses = glasses; }

    public int getGoalGlasses() { return goalGlasses; }
    public void setGoalGlasses(int goalGlasses) { this.goalGlasses = goalGlasses; }
}
