package com.example.nutriplan.util;

import com.example.nutriplan.data.model.DailyTarget;
import com.example.nutriplan.data.model.Gender;
import com.example.nutriplan.data.model.UserProfile;

/**
 * Calculates the DailyTarget of a user.
 *
 * 1. BMR with the Mifflin-St Jeor formula:
 *      men:   10 x weight(kg) + 6.25 x height(cm) - 5 x age + 5
 *      women: 10 x weight(kg) + 6.25 x height(cm) - 5 x age - 161
 * 2. Daily needs = BMR x activity factor (1.2 to 1.9)
 * 3. + goal change (-500 to lose weight, +300 to gain)
 * 4. Macros: protein 1.8 g per kg, fat 25% of calories, carbs = the rest.
 *    (1 g protein = 4 kcal, 1 g carbs = 4 kcal, 1 g fat = 9 kcal)
 */
public class CalorieCalculator {

    private static final int MIN_CALORIES = 1200; // safety: never advise less than this

    public static double calculateBmr(Gender gender, double weightKg, double heightCm, int age) {
        double bmr = 10 * weightKg + 6.25 * heightCm - 5 * age;
        if (gender == Gender.FEMALE) {
            bmr -= 161;
        } else {
            bmr += 5;
        }
        return bmr;
    }

    public static DailyTarget calculate(UserProfile profile) {
        double bmr = calculateBmr(profile.getGender(), profile.getWeightKg(),
                profile.getHeightCm(), profile.getAge());

        double calories = bmr * profile.getActivityLevel().getFactor()
                + profile.getGoal().getCalorieChange();
        calories = Math.max(calories, MIN_CALORIES);

        double proteinGrams = 1.8 * profile.getWeightKg();
        double fatGrams = (calories * 0.25) / 9;
        double carbsGrams = (calories - proteinGrams * 4 - fatGrams * 9) / 4;
        carbsGrams = Math.max(carbsGrams, 0);

        return new DailyTarget(
                (int) Math.round(calories),
                (int) Math.round(proteinGrams),
                (int) Math.round(carbsGrams),
                (int) Math.round(fatGrams));
    }
}
