package com.example.nutriplan.data;

import android.content.Context;

import com.example.nutriplan.data.local.FoodDao;
import com.example.nutriplan.data.local.NutriPlanDatabase;
import com.example.nutriplan.data.model.FoodProduct;
import com.example.nutriplan.data.model.NutritionInfo;
import com.example.nutriplan.data.remote.ApiClient;
import com.example.nutriplan.data.remote.OpenFoodFactsApi;
import com.example.nutriplan.data.remote.dto.OffProduct;
import com.example.nutriplan.data.remote.dto.ProductResponse;
import com.example.nutriplan.data.remote.dto.SearchResponse;
import com.example.nutriplan.util.NetworkUtils;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Response;

/**
 * FoodRepository is the only class the screens talk to for food data.
 *
 * Flow for a barcode (scan -> ML Kit -> repository -> Room/API -> show nutrition):
 *   1. Look in Room (local cache). If found -> return it right away.
 *   2. If not found and there is no internet -> error "no network".
 *   3. Otherwise call Open Food Facts, save the result in Room, and return it.
 *   4. If Open Food Facts does not know the barcode -> "product not found".
 *
 * All the work runs on a background thread (ExecutorService), because Room
 * and network calls are not allowed on the main thread.
 *
 * IMPORTANT: the callbacks are called on that background thread,
 * so in an Activity wrap UI code in runOnUiThread(...).
 */
public class FoodRepository {

    /** Answer of a barcode lookup. */
    public interface ProductCallback {
        void onProductFound(FoodProduct product, boolean fromCache);

        void onProductNotFound(String barcode);

        void onError(String message);
    }

    /** Answer of a search by name. */
    public interface SearchCallback {
        void onResults(List<FoodProduct> products, boolean fromCache);

        void onError(String message);
    }

    private static final int SEARCH_PAGE_SIZE = 25;

    // 2 background threads are enough for this app
    private static final ExecutorService executor = Executors.newFixedThreadPool(2);

    private final Context appContext;
    private final FoodDao foodDao;
    private final OpenFoodFactsApi api;

    public FoodRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.foodDao = NutriPlanDatabase.getInstance(appContext).foodDao();
        this.api = ApiClient.getOpenFoodFactsApi();
    }

    // ---------------------------------------------------------------------
    // Barcode lookup
    // ---------------------------------------------------------------------

    public void getProductByBarcode(String barcode, ProductCallback callback) {
        executor.execute(() -> {
            // 1. Room first
            FoodProduct cached = foodDao.getByBarcode(barcode);
            if (cached != null) {
                callback.onProductFound(cached, true);
                return;
            }

            // 2. No cache and no internet: we cannot do anything
            if (!NetworkUtils.isOnline(appContext)) {
                callback.onError("No internet connection. Connect and try again.");
                return;
            }

            // 3. Ask Open Food Facts (execute() is a synchronous call, OK because we are in the background)
            try {
                Response<ProductResponse> response =
                        api.getProduct(barcode, OpenFoodFactsApi.FIELDS).execute();
                ProductResponse body = response.body();

                if (response.code() == 404
                        || (body != null && (body.status != 1 || body.product == null))) {
                    // 4. Unknown barcode
                    callback.onProductNotFound(barcode);
                    return;
                }
                if (!response.isSuccessful() || body == null) {
                    callback.onError("Open Food Facts error (code " + response.code() + ")");
                    return;
                }

                FoodProduct product = toFoodProduct(body.product, barcode);
                foodDao.insert(product); // save in the cache for next time
                callback.onProductFound(product, false);

            } catch (IOException e) {
                // Timeout, no DNS, connection lost...
                callback.onError("Network problem: " + e.getMessage());
            } catch (RuntimeException e) {
                // Unexpected JSON, etc.
                callback.onError("Could not read the product: " + e.getMessage());
            }
        });
    }

    // ---------------------------------------------------------------------
    // Search by name
    // ---------------------------------------------------------------------

    /**
     * Online: searches Open Food Facts and caches the results.
     * Offline (or if the API fails): searches only in the products already cached.
     */
    public void searchByName(String text, SearchCallback callback) {
        executor.execute(() -> {
            if (NetworkUtils.isOnline(appContext)) {
                try {
                    Response<SearchResponse> response = api.searchProducts(
                            text, SEARCH_PAGE_SIZE, OpenFoodFactsApi.FIELDS).execute();
                    SearchResponse body = response.body();

                    if (response.isSuccessful() && body != null && body.products != null) {
                        List<FoodProduct> results = new ArrayList<>();
                        for (OffProduct off : body.products) {
                            // Skip products without barcode or name, they are useless in a list
                            if (off.code == null || off.code.isEmpty()
                                    || off.productName == null || off.productName.trim().isEmpty()) {
                                continue;
                            }
                            results.add(toFoodProduct(off, off.code));
                        }
                        foodDao.insertAll(results);
                        callback.onResults(results, false);
                        return;
                    }
                    // else: fall through to the offline search below
                } catch (IOException | RuntimeException e) {
                    // fall through to the offline search below
                }
            }

            // Offline search in Room
            List<FoodProduct> local = foodDao.searchByName(text);
            if (local.isEmpty() && !NetworkUtils.isOnline(appContext)) {
                callback.onError("No internet connection and nothing saved for \"" + text + "\".");
            } else {
                callback.onResults(local, true);
            }
        });
    }

    // ---------------------------------------------------------------------
    // Conversion Open Food Facts JSON -> our FoodProduct / NutritionInfo
    // ---------------------------------------------------------------------

    private FoodProduct toFoodProduct(OffProduct off, String barcode) {
        FoodProduct product = new FoodProduct();
        product.setBarcode(barcode);
        product.setName(off.productName);
        product.setBrand(off.brands);
        product.setImageUrl(off.imageFrontUrl);
        product.setNutriScore(off.nutriscoreGrade);
        product.setAllergens(readAllergens(off));
        product.setLastUpdated(System.currentTimeMillis());

        NutritionInfo info = new NutritionInfo();
        JsonObject n = off.nutriments;
        if (n != null) {
            Double kcal = readDouble(n, "energy-kcal_100g");
            if (kcal == null) {
                // Some products only have kJ: 1 kcal = 4.184 kJ
                Double kj = readDouble(n, "energy_100g");
                if (kj != null) {
                    kcal = kj / 4.184;
                }
            }
            info.setEnergyKcal(kcal);
            info.setProteins(readDouble(n, "proteins_100g"));
            info.setCarbohydrates(readDouble(n, "carbohydrates_100g"));
            info.setSugars(readDouble(n, "sugars_100g"));
            info.setFat(readDouble(n, "fat_100g"));
            info.setSaturatedFat(readDouble(n, "saturated-fat_100g"));
            info.setFiber(readDouble(n, "fiber_100g"));
            info.setSalt(readDouble(n, "salt_100g"));
        }
        product.setNutrition(info);
        return product;
    }

    /** Turns ["en:milk", "en:gluten"] into "milk, gluten". */
    private String readAllergens(OffProduct off) {
        if (off.allergensTags != null && off.allergensTags.length > 0) {
            StringBuilder sb = new StringBuilder();
            for (String tag : off.allergensTags) {
                if (tag == null) continue;
                String clean = tag.contains(":") ? tag.substring(tag.indexOf(':') + 1) : tag;
                if (sb.length() > 0) sb.append(", ");
                sb.append(clean.replace('-', ' '));
            }
            return sb.toString();
        }
        return off.allergensText;
    }

    /** Reads a number from the JSON, works if it is sent as a number or as text. */
    private Double readDouble(JsonObject obj, String key) {
        if (!obj.has(key)) {
            return null;
        }
        JsonElement element = obj.get(key);
        if (element == null || !element.isJsonPrimitive()) {
            return null;
        }
        try {
            return Double.parseDouble(element.getAsString().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
