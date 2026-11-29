package com.example.nutriplan.data.model;

import java.util.ArrayList;
import java.util.List;

/**
 * The profile of the user, saved in Firestore at users/{uid}.
 * Firestore converts it automatically (empty constructor + getters/setters).
 */
public class UserProfile {

    private String email;
    private Gender gender = Gender.MALE;
    private int age;
    private double heightCm;
    private double weightKg;
    private ActivityLevel activityLevel = ActivityLevel.MODERATE;
    private Goal goal = Goal.MAINTAIN;

    /** Allergens, same words as Open Food Facts: "milk", "gluten", "eggs"... */
    private List<String> allergies = new ArrayList<>();

    /** Calculated by CalorieCalculator every time the profile is saved. */
    private DailyTarget dailyTarget;

    // Empty constructor needed by Firestore
    public UserProfile() {
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public Gender getGender() { return gender; }
    public void setGender(Gender gender) { this.gender = gender; }

    public int getAge() { return age; }
    public void setAge(int age) { this.age = age; }

    public double getHeightCm() { return heightCm; }
    public void setHeightCm(double heightCm) { this.heightCm = heightCm; }

    public double getWeightKg() { return weightKg; }
    public void setWeightKg(double weightKg) { this.weightKg = weightKg; }

    public ActivityLevel getActivityLevel() { return activityLevel; }
    public void setActivityLevel(ActivityLevel activityLevel) { this.activityLevel = activityLevel; }

    public Goal getGoal() { return goal; }
    public void setGoal(Goal goal) { this.goal = goal; }

    public List<String> getAllergies() { return allergies; }
    public void setAllergies(List<String> allergies) { this.allergies = allergies; }

    public DailyTarget getDailyTarget() { return dailyTarget; }
    public void setDailyTarget(DailyTarget dailyTarget) { this.dailyTarget = dailyTarget; }
}
