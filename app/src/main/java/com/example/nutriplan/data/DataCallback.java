package com.example.nutriplan.data;

/**
 * Simple callback used by the Firestore repositories.
 * Firestore calls its listeners on the main thread, so the Activity
 * can update its views directly in onSuccess / onError.
 */
public interface DataCallback<T> {
    void onSuccess(T data);

    void onError(String message);
}
