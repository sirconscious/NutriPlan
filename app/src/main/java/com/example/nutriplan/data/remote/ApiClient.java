package com.example.nutriplan.data.remote;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Creates the Retrofit objects once: OpenFoodFactsApi (food) and OpenAiApi (AI assistant).
 *
 * Open Food Facts asks every app to send a custom User-Agent,
 * so we add it to every request with an OkHttp interceptor.
 */
public class ApiClient {

    private static final String USER_AGENT = "NutriPlan-SchoolProject/1.0 (Android)";

    private static OpenFoodFactsApi api;
    private static OpenAiApi openAiApi;

    public static synchronized OpenFoodFactsApi getOpenFoodFactsApi() {
        if (api == null) {
            OkHttpClient client = new OkHttpClient.Builder()
                    .addInterceptor(chain -> {
                        Request request = chain.request().newBuilder()
                                .header("User-Agent", USER_AGENT)
                                .build();
                        return chain.proceed(request);
                    })
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(30, TimeUnit.SECONDS) // the old search can be slow
                    .build();

            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(OpenFoodFactsApi.BASE_URL)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();

            api = retrofit.create(OpenFoodFactsApi.class);
        }
        return api;
    }

    /** Retrofit for OpenAI (AI assistant). Longer timeout: the AI can take a few seconds. */
    public static synchronized OpenAiApi getOpenAiApi() {
        if (openAiApi == null) {
            OkHttpClient client = new OkHttpClient.Builder()
                    .connectTimeout(20, TimeUnit.SECONDS)
                    .readTimeout(90, TimeUnit.SECONDS)
                    .writeTimeout(30, TimeUnit.SECONDS)
                    .build();

            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(OpenAiApi.BASE_URL)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();

            openAiApi = retrofit.create(OpenAiApi.class);
        }
        return openAiApi;
    }
}
