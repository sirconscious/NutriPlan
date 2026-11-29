package com.example.nutriplan.data;

import com.example.nutriplan.data.model.FoodEntry;
import com.example.nutriplan.data.model.JournalDay;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Reads and changes the food journal (users/{uid}/journal/{date}). */
public class JournalRepository {

    /** Always returns a JournalDay (empty if nothing was eaten that day). */
    public void loadDay(String date, DataCallback<JournalDay> callback) {
        FirebaseHelper.journal().document(date).get()
                .addOnSuccessListener(snapshot -> callback.onSuccess(toDay(snapshot, date)))
                .addOnFailureListener(e -> callback.onError(FirebaseHelper.errorText(e)));
    }

    /** Adds a food to the day: read the day, add the entry, save the day. */
    public void addEntry(String date, FoodEntry entry, DataCallback<JournalDay> callback) {
        loadDay(date, new DataCallback<JournalDay>() {
            @Override
            public void onSuccess(JournalDay day) {
                day.getEntries().add(entry);
                saveDay(day, callback);
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    /** Removes a food (by its id) from the day. */
    public void deleteEntry(String date, String entryId, DataCallback<JournalDay> callback) {
        loadDay(date, new DataCallback<JournalDay>() {
            @Override
            public void onSuccess(JournalDay day) {
                Iterator<FoodEntry> it = day.getEntries().iterator();
                while (it.hasNext()) {
                    if (entryId.equals(it.next().getId())) {
                        it.remove();
                    }
                }
                saveDay(day, callback);
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    /** Loads the days from startDate to today (used by the statistics). */
    public void loadDaysSince(String startDate, DataCallback<List<JournalDay>> callback) {
        FirebaseHelper.journal()
                .whereGreaterThanOrEqualTo("date", startDate)
                .orderBy("date", Query.Direction.ASCENDING)
                .get()
                .addOnSuccessListener(result -> {
                    List<JournalDay> days = new ArrayList<>();
                    for (DocumentSnapshot doc : result.getDocuments()) {
                        days.add(toDay(doc, doc.getId()));
                    }
                    callback.onSuccess(days);
                })
                .addOnFailureListener(e -> callback.onError(FirebaseHelper.errorText(e)));
    }

    private void saveDay(JournalDay day, DataCallback<JournalDay> callback) {
        FirebaseHelper.journal().document(day.getDate()).set(day)
                .addOnSuccessListener(unused -> callback.onSuccess(day))
                .addOnFailureListener(e -> callback.onError(FirebaseHelper.errorText(e)));
    }

    private JournalDay toDay(DocumentSnapshot snapshot, String date) {
        JournalDay day = snapshot.exists() ? snapshot.toObject(JournalDay.class) : null;
        if (day == null) {
            day = new JournalDay(date);
        }
        if (day.getEntries() == null) {
            day.setEntries(new ArrayList<>());
        }
        day.setDate(date);
        return day;
    }
}
