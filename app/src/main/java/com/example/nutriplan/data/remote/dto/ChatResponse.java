package com.example.nutriplan.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Answer of POST /v1/chat/completions (only the parts we use). */
public class ChatResponse {

    @SerializedName("choices")
    public List<Choice> choices;

    public static class Choice {
        @SerializedName("message")
        public ChatMessage message;
    }

    /** Text of the first answer, or null. */
    public String getAnswer() {
        if (choices == null || choices.isEmpty() || choices.get(0).message == null) {
            return null;
        }
        return choices.get(0).message.content;
    }
}
