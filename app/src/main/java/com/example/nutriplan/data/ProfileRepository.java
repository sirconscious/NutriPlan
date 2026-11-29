package com.example.nutriplan.data;

import com.example.nutriplan.data.model.UserProfile;
import com.example.nutriplan.util.CalorieCalculator;

/** Reads and saves the UserProfile (users/{uid}). */
public class ProfileRepository {

    /** onSuccess(null) means the user has no profile yet. */
    public void loadProfile(DataCallback<UserProfile> callback) {
        FirebaseHelper.userDoc().get()
                .addOnSuccessListener(snapshot -> {
                    UserProfile profile = snapshot.exists() ? snapshot.toObject(UserProfile.class) : null;
                    callback.onSuccess(profile);
                })
                .addOnFailureListener(e -> callback.onError(FirebaseHelper.errorText(e)));
    }

    /** Calculates the DailyTarget again, then saves the profile. */
    public void saveProfile(UserProfile profile, DataCallback<UserProfile> callback) {
        profile.setDailyTarget(CalorieCalculator.calculate(profile));
        FirebaseHelper.userDoc().set(profile)
                .addOnSuccessListener(unused -> callback.onSuccess(profile))
                .addOnFailureListener(e -> callback.onError(FirebaseHelper.errorText(e)));
    }
}
