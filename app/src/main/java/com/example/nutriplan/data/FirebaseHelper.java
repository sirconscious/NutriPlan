package com.example.nutriplan.data;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * All the Firestore paths of the app in one place.
 * Everything is under users/{uid}, so it matches our Firestore rules.
 *
 *   users/{uid}                          -> UserProfile
 *   users/{uid}/journal/{yyyy-MM-dd}     -> JournalDay
 *   users/{uid}/mealPlans/{yyyy-MM-dd}   -> MealPlan
 *   users/{uid}/shoppingLists/current    -> ShoppingList
 *   users/{uid}/waterLogs/{yyyy-MM-dd}   -> WaterLog
 *   users/{uid}/chatMessages/{auto id}   -> one AI chat message
 */
public class FirebaseHelper {

    public static String getUid() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user != null ? user.getUid() : null;
    }

    public static boolean isLoggedIn() {
        return getUid() != null;
    }

    public static DocumentReference userDoc() {
        String uid = getUid();
        if (uid == null) {
            throw new IllegalStateException("No user logged in");
        }
        return FirebaseFirestore.getInstance().collection("users").document(uid);
    }

    public static CollectionReference journal() {
        return userDoc().collection("journal");
    }

    public static CollectionReference mealPlans() {
        return userDoc().collection("mealPlans");
    }

    public static DocumentReference shoppingList() {
        return userDoc().collection("shoppingLists").document("current");
    }

    public static CollectionReference waterLogs() {
        return userDoc().collection("waterLogs");
    }

    public static CollectionReference chatMessages() {
        return userDoc().collection("chatMessages");
    }

    /** Turns a Firebase exception into a short text for a Toast. */
    public static String errorText(Exception e) {
        return e != null && e.getMessage() != null ? e.getMessage() : "Unknown error";
    }
}
