package com.example.nutriplan.data.remote.dto;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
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
 *
 * "product_name" and "brands" are JsonElement because the two search APIs
 * do not send them the same way (text, list, or {"en": "..."}).
 * Use getName() and getBrands() to read them as normal text.
 */
public class OffProduct {

    @SerializedName("code")
    public String code;

    @SerializedName("product_name")
    public JsonElement productName;

    @SerializedName("brands")
    public JsonElement brands;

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

    /** Package size as written on the box, e.g. "50 cl" or "1 kg". */
    @SerializedName("quantity")
    public String quantity;

    /** Package size as a number (in g or ml), e.g. 500. Can be text or number in the JSON. */
    @SerializedName("product_quantity")
    public JsonElement productQuantity;

    /** "g" or "ml" (not always given). */
    @SerializedName("product_quantity_unit")
    public String productQuantityUnit;

    /** One portion as a number (in g or ml), e.g. 250. */
    @SerializedName("serving_quantity")
    public JsonElement servingQuantity;

    /** One portion as text, e.g. "250 ml". */
    @SerializedName("serving_size")
    public String servingSize;

    /** Product name as text, or null. */
    public String getName() {
        return asText(productName);
    }

    /** Brands as text (e.g. "Ferrero, Nutella"), or null. */
    public String getBrands() {
        return asText(brands);
    }

    /**
     * Turns a JSON value into text:
     * "abc" -> "abc", ["a","b"] -> "a, b", {"en":"abc","fr":"..."} -> "abc".
     */
    private static String asText(JsonElement e) {
        if (e == null || e.isJsonNull()) {
            return null;
        }
        if (e.isJsonPrimitive()) {
            return e.getAsString();
        }
        if (e.isJsonArray()) {
            JsonArray array = e.getAsJsonArray();
            StringBuilder sb = new StringBuilder();
            for (JsonElement item : array) {
                String text = asText(item);
                if (text == null || text.isEmpty()) continue;
                if (sb.length() > 0) sb.append(", ");
                sb.append(text);
            }
            return sb.length() > 0 ? sb.toString() : null;
        }
        if (e.isJsonObject()) {
            JsonObject obj = e.getAsJsonObject();
            // Prefer English, then the "main" language, then any language
            if (obj.has("en")) return asText(obj.get("en"));
            if (obj.has("main")) return asText(obj.get("main"));
            for (String key : obj.keySet()) {
                String text = asText(obj.get(key));
                if (text != null && !text.isEmpty()) return text;
            }
        }
        return null;
    }
}
