package com.example.nutriplan.data;

import com.example.nutriplan.data.remote.dto.ChatMessage;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Saves the AI chat in Firestore (users/{uid}/chatMessages), so the
 * conversation is still there when the user comes back to the chat.
 * Each message = one document: role, content, timestamp.
 */
public class ChatHistoryRepository {

    /** We only load the last messages (enough to scroll back, not too slow). */
    private static final int MAX_LOADED = 100;

    public void loadMessages(DataCallback<List<ChatMessage>> callback) {
        FirebaseHelper.chatMessages()
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .limitToLast(MAX_LOADED)
                .get()
                .addOnSuccessListener(result -> {
                    List<ChatMessage> messages = new ArrayList<>();
                    for (DocumentSnapshot doc : result.getDocuments()) {
                        String role = doc.getString("role");
                        String content = doc.getString("content");
                        if (role != null && content != null) {
                            messages.add(new ChatMessage(role, content));
                        }
                    }
                    callback.onSuccess(messages);
                })
                .addOnFailureListener(e -> callback.onError(FirebaseHelper.errorText(e)));
    }

    /** Saves one message (we do not wait for the answer, Firestore also works offline). */
    public void saveMessage(ChatMessage message) {
        Map<String, Object> data = new HashMap<>();
        data.put("role", message.role);
        data.put("content", message.content);
        data.put("timestamp", System.currentTimeMillis());
        FirebaseHelper.chatMessages().add(data);
    }

    /** Deletes the whole conversation ("New conversation" button). */
    public void clearAll(DataCallback<Void> callback) {
        FirebaseHelper.chatMessages().get()
                .addOnSuccessListener(result -> {
                    // A batch deletes many documents in one go
                    WriteBatch batch = FirebaseFirestore.getInstance().batch();
                    for (DocumentSnapshot doc : result.getDocuments()) {
                        batch.delete(doc.getReference());
                    }
                    batch.commit()
                            .addOnSuccessListener(unused -> callback.onSuccess(null))
                            .addOnFailureListener(e -> callback.onError(FirebaseHelper.errorText(e)));
                })
                .addOnFailureListener(e -> callback.onError(FirebaseHelper.errorText(e)));
    }
}
