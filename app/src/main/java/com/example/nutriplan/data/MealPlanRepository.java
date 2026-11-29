package com.example.nutriplan.data;

import com.example.nutriplan.data.model.MealPlan;
import com.example.nutriplan.data.model.PlannedMeal;
import com.example.nutriplan.data.model.ShoppingItem;
import com.example.nutriplan.data.model.ShoppingList;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Meal plan (users/{uid}/mealPlans/{date}) and shopping list
 * (users/{uid}/shoppingLists/current).
 */
public class MealPlanRepository {

    public void loadPlan(String date, DataCallback<MealPlan> callback) {
        FirebaseHelper.mealPlans().document(date).get()
                .addOnSuccessListener(snapshot -> callback.onSuccess(toPlan(snapshot, date)))
                .addOnFailureListener(e -> callback.onError(FirebaseHelper.errorText(e)));
    }

    public void addPlannedMeal(String date, PlannedMeal meal, DataCallback<MealPlan> callback) {
        loadPlan(date, new DataCallback<MealPlan>() {
            @Override
            public void onSuccess(MealPlan plan) {
                plan.getMeals().add(meal);
                savePlan(plan, callback);
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    public void deletePlannedMeal(String date, String mealId, DataCallback<MealPlan> callback) {
        loadPlan(date, new DataCallback<MealPlan>() {
            @Override
            public void onSuccess(MealPlan plan) {
                Iterator<PlannedMeal> it = plan.getMeals().iterator();
                while (it.hasNext()) {
                    if (mealId.equals(it.next().getId())) {
                        it.remove();
                    }
                }
                savePlan(plan, callback);
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    /**
     * Makes a new shopping list from the plans of 7 days (startDate to startDate + 6).
     * The same food on several days is added up: "rice 200 g" + "rice 150 g" = "rice 350 g".
     */
    public void generateShoppingList(String startDate, String endDate,
                                     DataCallback<ShoppingList> callback) {
        FirebaseHelper.mealPlans()
                .whereGreaterThanOrEqualTo("date", startDate)
                .whereLessThanOrEqualTo("date", endDate)
                .orderBy("date", Query.Direction.ASCENDING)
                .get()
                .addOnSuccessListener(result -> {
                    // key = food name in lower case, value = the item (keeps the first spelling)
                    Map<String, ShoppingItem> items = new LinkedHashMap<>();
                    for (DocumentSnapshot doc : result.getDocuments()) {
                        MealPlan plan = toPlan(doc, doc.getId());
                        for (PlannedMeal meal : plan.getMeals()) {
                            if (meal.getFoodName() == null) continue;
                            String key = meal.getFoodName().trim().toLowerCase(Locale.ROOT);
                            ShoppingItem item = items.get(key);
                            if (item == null) {
                                item = new ShoppingItem(meal.getFoodName().trim(), 0);
                                items.put(key, item);
                            }
                            item.setGrams(item.getGrams() + meal.getGrams());
                        }
                    }
                    ShoppingList list = new ShoppingList();
                    list.setItems(new ArrayList<>(items.values()));
                    saveShoppingList(list, callback);
                })
                .addOnFailureListener(e -> callback.onError(FirebaseHelper.errorText(e)));
    }

    public void loadShoppingList(DataCallback<ShoppingList> callback) {
        FirebaseHelper.shoppingList().get()
                .addOnSuccessListener(snapshot -> {
                    ShoppingList list = snapshot.exists() ? snapshot.toObject(ShoppingList.class) : null;
                    if (list == null) list = new ShoppingList();
                    if (list.getItems() == null) list.setItems(new ArrayList<>());
                    callback.onSuccess(list);
                })
                .addOnFailureListener(e -> callback.onError(FirebaseHelper.errorText(e)));
    }

    public void saveShoppingList(ShoppingList list, DataCallback<ShoppingList> callback) {
        list.setUpdatedAt(System.currentTimeMillis());
        FirebaseHelper.shoppingList().set(list)
                .addOnSuccessListener(unused -> callback.onSuccess(list))
                .addOnFailureListener(e -> callback.onError(FirebaseHelper.errorText(e)));
    }

    private void savePlan(MealPlan plan, DataCallback<MealPlan> callback) {
        FirebaseHelper.mealPlans().document(plan.getDate()).set(plan)
                .addOnSuccessListener(unused -> callback.onSuccess(plan))
                .addOnFailureListener(e -> callback.onError(FirebaseHelper.errorText(e)));
    }

    private MealPlan toPlan(DocumentSnapshot snapshot, String date) {
        MealPlan plan = snapshot.exists() ? snapshot.toObject(MealPlan.class) : null;
        if (plan == null) plan = new MealPlan(date);
        if (plan.getMeals() == null) plan.setMeals(new ArrayList<>());
        plan.setDate(date);
        return plan;
    }
}
