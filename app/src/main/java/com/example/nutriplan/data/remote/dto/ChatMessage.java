package com.example.nutriplan.data.remote.dto;

import com.google.gson.annotations.SerializedName;

/**
 * One message of the chat. Same format as the OpenAI API:
 * role = "system", "user" or "assistant".
 */
public class ChatMessage {

    public static final String ROLE_SYSTEM = "system";
    public static final String ROLE_USER = "user";
    public static final String ROLE_ASSISTANT = "assistant";

    @SerializedName("role")
    public String role;

    @SerializedName("content")
    public String content;

    public ChatMessage(String role, String content) {
        this.role = role;
        this.content = content;
    }

    public boolean isFromUser() {
        return ROLE_USER.equals(role);
    }
}
