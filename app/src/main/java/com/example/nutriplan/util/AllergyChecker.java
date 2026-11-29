package com.example.nutriplan.util;

import com.example.nutriplan.data.model.FoodProduct;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Compares the allergens of a product with the allergies of the user.
 * Both use Open Food Facts words ("milk", "gluten", "eggs"...).
 */
public class AllergyChecker {

    /** Allergies the user can tick in the profile (Open Food Facts names). */
    public static final String[] COMMON_ALLERGENS = {
            "gluten", "milk", "eggs", "nuts", "peanuts", "soybeans",
            "fish", "crustaceans", "molluscs", "sesame seeds", "celery", "mustard"
    };

    /** Returns the user allergies found in the product (empty list = safe). */
    public static List<String> findProblems(FoodProduct product, List<String> userAllergies) {
        List<String> problems = new ArrayList<>();
        if (product == null || product.getAllergens() == null || userAllergies == null) {
            return problems;
        }
        String productAllergens = product.getAllergens().toLowerCase(Locale.ROOT);
        for (String allergy : userAllergies) {
            if (allergy != null && !allergy.isEmpty()
                    && productAllergens.contains(allergy.toLowerCase(Locale.ROOT))) {
                problems.add(allergy);
            }
        }
        return problems;
    }
}
