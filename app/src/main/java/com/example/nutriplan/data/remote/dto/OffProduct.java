package com.example.nutriplan.data.remote.dto;

import com.google.gson.JsonObject;
import com.google.gson.annotations.SerializedName;

/**
 * One product as Open Food Facts sends it in JSON.
 *
 * This is NOT the class we save in Room. FoodRepository converts it
 * into a FoodProduct (see FoodRepository.toFoodProduct()).
 *
 * "nutriments" is kept as a raw JsonObject because Open Food Facts
 * sometimes sends numbers as text (or empty text), and reading it by hand
 * is safer than letting Gson crash.
 */
public class OffProduct {

    @SerializedName("code")
    public String code;

    @SerializedName("product_name")
    public String productName;

    @SerializedName("brands")
    public String brands;

    @SerializedName("image_front_url")
    public String imageFrontUrl;

    @SerializedName("nutriscore_grade")
    public String nutriscoreGrade;

    /** Example: "milk, gluten" (readable text). */
    @SerializedName("allergens_from_ingredients")
    public String allergensText;

    /** Example: ["en:milk", "en:gluten"]. */
    @SerializedName("allergens_tags")
    public String[] allergensTags;

    @SerializedName("nutriments")
    public JsonObject nutriments;
}
