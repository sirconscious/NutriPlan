package com.example.nutriplan.data;

import com.example.nutriplan.data.model.WaterLog;

/** Glasses of water per day (users/{uid}/waterLogs/{date}). */
public class WaterRepository {

    public void loadDay(String date, DataCallback<WaterLog> callback) {
        FirebaseHelper.waterLogs().document(date).get()
                .addOnSuccessListener(snapshot -> {
                    WaterLog log = snapshot.exists() ? snapshot.toObject(WaterLog.class) : null;
                    if (log == null) log = new WaterLog(date);
                    log.setDate(date);
                    callback.onSuccess(log);
                })
                .addOnFailureListener(e -> callback.onError(FirebaseHelper.errorText(e)));
    }

    public void save(WaterLog log, DataCallback<WaterLog> callback) {
        FirebaseHelper.waterLogs().document(log.getDate()).set(log)
                .addOnSuccessListener(unused -> callback.onSuccess(log))
                .addOnFailureListener(e -> callback.onError(FirebaseHelper.errorText(e)));
    }
}
