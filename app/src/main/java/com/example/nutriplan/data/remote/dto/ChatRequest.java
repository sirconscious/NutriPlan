package com.example.nutriplan.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Body of POST /v1/chat/completions */
public class ChatRequest {

    @SerializedName("model")
    public String model;

    @SerializedName("messages")
    public List<ChatMessage> messages;

    public ChatRequest(String model, List<ChatMessage> messages) {
        this.model = model;
        this.messages = messages;
    }
}
