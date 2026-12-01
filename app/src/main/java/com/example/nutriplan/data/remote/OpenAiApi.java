package com.example.nutriplan.data.remote;

import com.example.nutriplan.data.remote.dto.ChatRequest;
import com.example.nutriplan.data.remote.dto.ChatResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;

/** Retrofit interface for the OpenAI Chat Completions API. */
public interface OpenAiApi {

    String BASE_URL = "https://api.openai.com/";

    /** authorization = "Bearer " + API key */
    @POST("v1/chat/completions")
    Call<ChatResponse> chat(@Header("Authorization") String authorization,
                            @Body ChatRequest request);
}
