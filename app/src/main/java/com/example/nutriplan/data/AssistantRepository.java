package com.example.nutriplan.data;

import android.util.Log;

import com.example.nutriplan.BuildConfig;
import com.example.nutriplan.data.remote.ApiClient;
import com.example.nutriplan.data.remote.OpenAiApi;
import com.example.nutriplan.data.remote.dto.ChatMessage;
import com.example.nutriplan.data.remote.dto.ChatRequest;
import com.example.nutriplan.data.remote.dto.ChatResponse;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Response;

/**
 * AI nutrition assistant: sends the conversation to OpenAI and returns the answer.
 *
 * The request contains:
 *   1. a "system" message: who the assistant is + the user's data (goal, target, today...)
 *   2. the last MAX_HISTORY messages of the chat
 *
 * IMPORTANT: the callback runs on a background thread, use runOnUiThread in the Activity.
 */
public class AssistantRepository {

    /** Model used for the answers. Change it here if your OpenAI account uses another name. */
    public static final String MODEL = "gpt-5.6-luna";

    private static final int MAX_HISTORY = 10;
    private static final String TAG = "Assistant";

    private static final String SYSTEM_PROMPT =
            "You are the NutriPlan assistant, a friendly nutrition coach inside a meal and "
            + "fitness tracking app made by students. Help the user with food, calories, macros, "
            + "meal ideas, hydration and healthy habits. Use the user's data below to give "
            + "personal answers. Keep answers short (a few sentences or a short list) and in "
            + "plain text without Markdown. Always answer in the same language as the user. "
            + "You are not a doctor: for medical problems, eating disorders, pregnancy or "
            + "illness, tell the user to see a health professional. Always respect the user's "
            + "allergies.";

    private static final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final OpenAiApi api = ApiClient.getOpenAiApi();

    /** true if a key was put in local.properties. */
    public static boolean hasApiKey() {
        return BuildConfig.OPENAI_API_KEY != null && !BuildConfig.OPENAI_API_KEY.trim().isEmpty();
    }

    /**
     * @param history     all the messages shown in the chat (user + assistant)
     * @param userContext text with the user's profile and today's food (can be empty)
     */
    public void ask(List<ChatMessage> history, String userContext, DataCallback<String> callback) {
        // Copy the messages now (the list can change while we wait)
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(new ChatMessage(ChatMessage.ROLE_SYSTEM, SYSTEM_PROMPT
                + "\n\nUser data:\n" + (userContext == null ? "unknown" : userContext)));
        int start = Math.max(0, history.size() - MAX_HISTORY);
        messages.addAll(history.subList(start, history.size()));

        executor.execute(() -> {
            if (!hasApiKey()) {
                callback.onError("No OpenAI key. Add OPENAI_API_KEY to local.properties.");
                return;
            }
            try {
                Response<ChatResponse> response = api.chat(
                        "Bearer " + BuildConfig.OPENAI_API_KEY.trim(),
                        new ChatRequest(MODEL, messages)).execute();

                if (response.isSuccessful() && response.body() != null
                        && response.body().getAnswer() != null) {
                    callback.onSuccess(response.body().getAnswer().trim());
                } else {
                    String error = readError(response);
                    Log.e(TAG, "HTTP " + response.code() + ": " + error);
                    callback.onError("AI error (" + response.code() + "): " + error);
                }
            } catch (IOException e) {
                Log.e(TAG, "network problem", e);
                callback.onError("Network problem: " + e.getMessage());
            } catch (RuntimeException e) {
                Log.e(TAG, "unexpected answer", e);
                callback.onError("Could not read the AI answer.");
            }
        });
    }

    /** OpenAI errors look like {"error": {"message": "..."}}. */
    private String readError(Response<ChatResponse> response) {
        try {
            if (response.errorBody() == null) {
                return "empty answer";
            }
            String body = response.errorBody().string();
            JsonObject json = JsonParser.parseString(body).getAsJsonObject();
            if (json.has("error") && json.getAsJsonObject("error").has("message")) {
                return json.getAsJsonObject("error").get("message").getAsString();
            }
            return body;
        } catch (Exception e) {
            return "unknown error";
        }
    }
}
