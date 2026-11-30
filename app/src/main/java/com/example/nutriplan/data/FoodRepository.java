package com.example.nutriplan.data;

import android.content.Context;
import android.util.Log;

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
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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

    // "50 cl", "1,5 L", "330ml" -> liquid
    private static final Pattern LIQUID_PATTERN = Pattern.compile("\\d\\s*(ml|cl|l)\\b");
    // number + unit, e.g. "50 cl" -> group(1) = "50", group(2) = "cl"
    private static final Pattern QUANTITY_PATTERN =
            Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*(kg|g|ml|cl|l)\\b");

    // Logcat tags: filter on "FoodSearch" or "FoodRepository" in Android Studio
    private static final String TAG = "FoodRepository";
    private static final String TAG_SEARCH = "FoodSearch";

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
            boolean online = NetworkUtils.isOnline(appContext);
            if (cached != null && (hasCalories(cached) || !online)) {
                callback.onProductFound(cached, true);
                return;
            }
            // A cached product WITHOUT calories (e.g. saved from a search result, or by an
            // older version of the app) is downloaded again to get the full nutrition.
            if (cached != null) {
                Log.d(TAG, "cached " + barcode + " has no calories, downloading it again");
            }

            // 2. No cache and no internet: we cannot do anything
            if (!online) {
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
                Log.e(TAG, "product " + barcode + " failed", e);
                if (cached != null) {
                    callback.onProductFound(cached, true); // better than nothing
                    return;
                }
                callback.onError("Network problem: " + e.getMessage());
            } catch (RuntimeException e) {
                // Unexpected JSON, etc.
                Log.e(TAG, "product " + barcode + " could not be read", e);
                callback.onError("Could not read the product: " + e.getMessage());
            }
        });
    }

    // ---------------------------------------------------------------------
    // Search by name
    // ---------------------------------------------------------------------

    /**
     * Search by name:
     *   1. Online: try the new Open Food Facts search API, then the old one as a backup.
     *      The results are saved in Room.
     *   2. If both fail (or we are offline): search in the products saved in Room.
     *   3. If Room has nothing either: onError() with the real reason, so the
     *      screen can show it (not just "No product found").
     *
     * Look in Logcat with the tag "FoodSearch" to see what happens.
     */
    public void searchByName(String text, SearchCallback callback) {
        executor.execute(() -> {
            String problem = null; // reason of the failure, shown to the user if nothing works

            if (NetworkUtils.isOnline(appContext)) {
                // 1a. New search API
                try {
                    Response<SearchResponse> response = api.searchProductsNew(
                            text, SEARCH_PAGE_SIZE, OpenFoodFactsApi.FIELDS).execute();
                    List<FoodProduct> results = readSearchResponse("new search", response);
                    if (results != null) {
                        cacheSearchResults(results);
                        callback.onResults(results, false);
                        return;
                    }
                    problem = "Search server error (code " + response.code() + ")";
                } catch (IOException | RuntimeException e) {
                    Log.e(TAG_SEARCH, "new search failed", e);
                    problem = "Network problem: " + e.getMessage();
                }

                // 1b. Old search API (backup)
                try {
                    Response<SearchResponse> response = api.searchProducts(
                            text, SEARCH_PAGE_SIZE, OpenFoodFactsApi.FIELDS).execute();
                    List<FoodProduct> results = readSearchResponse("old search", response);
                    if (results != null) {
                        cacheSearchResults(results);
                        callback.onResults(results, false);
                        return;
                    }
                    problem = "Search server error (code " + response.code() + ")";
                } catch (IOException | RuntimeException e) {
                    Log.e(TAG_SEARCH, "old search failed", e);
                    problem = "Network problem: " + e.getMessage();
                }
            } else {
                Log.d(TAG_SEARCH, "offline, searching only in Room");
                problem = "No internet connection.";
            }

            // 2. Offline search in Room
            List<FoodProduct> local = foodDao.searchByName(text);
            Log.d(TAG_SEARCH, "Room results for \"" + text + "\": " + local.size());
            if (!local.isEmpty()) {
                callback.onResults(local, true);
            } else {
                // 3. Nothing anywhere: tell the user why
                callback.onError(problem + " Nothing saved on the phone for \"" + text + "\".");
            }
        });
    }

    /**
     * Saves search results in Room, but only the ones with calories.
     * (The search API sometimes sends less nutrition data than the product API,
     * and we do not want to replace a good cached product with a worse one.)
     */
    private void cacheSearchResults(List<FoodProduct> results) {
        List<FoodProduct> complete = new ArrayList<>();
        for (FoodProduct p : results) {
            if (hasCalories(p)) {
                complete.add(p);
            }
        }
        foodDao.insertAll(complete);
    }

    private static boolean hasCalories(FoodProduct product) {
        NutritionInfo n = product.getNutrition();
        return n != null && n.getEnergyKcal() != null && n.getEnergyKcal() > 0;
    }

    /**
     * Reads a search answer. Returns the list of products (can be empty if the
     * search really found nothing), or null if the answer is an error.
     */
    private List<FoodProduct> readSearchResponse(String which, Response<SearchResponse> response) {
        SearchResponse body = response.body();
        if (!response.isSuccessful() || body == null || body.getProducts() == null) {
            Log.e(TAG_SEARCH, which + ": HTTP " + response.code() + ", empty or bad answer");
            return null;
        }

        List<FoodProduct> results = new ArrayList<>();
        for (OffProduct off : body.getProducts()) {
            String name = off.getName();
            // Skip products without barcode or name, they are useless in a list
            if (off.code == null || off.code.isEmpty() || name == null || name.trim().isEmpty()) {
                continue;
            }
            results.add(toFoodProduct(off, off.code));
        }
        Log.d(TAG_SEARCH, which + ": " + body.getProducts().size() + " products received, "
                + results.size() + " with a name");
        return results;
    }

    // ---------------------------------------------------------------------
    // Conversion Open Food Facts JSON -> our FoodProduct / NutritionInfo
    // ---------------------------------------------------------------------

    private FoodProduct toFoodProduct(OffProduct off, String barcode) {
        FoodProduct product = new FoodProduct();
        product.setBarcode(barcode);
        product.setName(off.getName());
        product.setBrand(off.getBrands());
        product.setImageUrl(off.imageFrontUrl);
        product.setNutriScore(off.nutriscoreGrade);
        product.setAllergens(readAllergens(off));
        product.setLastUpdated(System.currentTimeMillis());

        // Package size and unit (g for food, ml for drinks)
        product.setQuantityText(off.quantity);
        product.setUnit(readUnit(off));
        product.setPackageQuantity(readQuantity(off.productQuantity, off.quantity));
        product.setServingQuantity(readQuantity(off.servingQuantity, off.servingSize));

        NutritionInfo info = new NutritionInfo();
        JsonObject n = off.nutriments;
        if (n != null) {
            info.setProteins(readDouble(n, "proteins_100g"));
            info.setCarbohydrates(readDouble(n, "carbohydrates_100g"));
            info.setSugars(readDouble(n, "sugars_100g"));
            info.setFat(readDouble(n, "fat_100g"));
            info.setSaturatedFat(readDouble(n, "saturated-fat_100g"));
            info.setFiber(readDouble(n, "fiber_100g"));
            info.setSalt(readDouble(n, "salt_100g"));

            Double kcal = readEnergyKcal(n, info);
            if (kcal == null) {
                Log.w(TAG, "no energy for " + barcode + ", nutriments = " + n);
            }
            info.setEnergyKcal(kcal);
        }
        product.setNutrition(info);
        return product;
    }

    /**
     * Calories per 100 g / 100 ml. Open Food Facts is not always complete
     * (drinks often only have kJ), so we try several fields in this order:
     *   1. energy-kcal_100g
     *   2. energy-kj_100g / 4.184   (1 kcal = 4.184 kJ)
     *   3. energy_100g / 4.184      (energy_100g is always in kJ)
     *   4. calculated from the macros: 4 x carbs + 4 x proteins + 9 x fat
     * Returns null if nothing is known.
     */
    private Double readEnergyKcal(JsonObject n, NutritionInfo info) {
        Double kcal = readDouble(n, "energy-kcal_100g");
        if (kcal != null && kcal > 0) {
            return kcal;
        }
        Double kj = readDouble(n, "energy-kj_100g");
        if (kj == null || kj <= 0) {
            kj = readDouble(n, "energy_100g");
        }
        if (kj != null && kj > 0) {
            return kj / 4.184;
        }

        // Last chance: calculate from the macros (sugars if carbs are missing)
        Double carbs = info.getCarbohydrates() != null ? info.getCarbohydrates() : info.getSugars();
        if (carbs != null || info.getProteins() != null || info.getFat() != null) {
            double fromMacros = 4 * zeroIfNull(carbs) + 4 * zeroIfNull(info.getProteins())
                    + 9 * zeroIfNull(info.getFat());
            if (fromMacros > 0) {
                return fromMacros;
            }
        }
        // The product really says 0 kcal (water, diet soda...)
        return kcal;
    }

    private static double zeroIfNull(Double value) {
        return value == null ? 0 : value;
    }

    /** "ml" if the product is a drink ("50 cl", "1.5 L", "330 ml"...), otherwise "g". */
    private String readUnit(OffProduct off) {
        if (off.productQuantityUnit != null) {
            String u = off.productQuantityUnit.trim().toLowerCase(Locale.ROOT);
            if (u.equals("ml") || u.equals("cl") || u.equals("l")) return FoodProduct.UNIT_ML;
            if (u.equals("g") || u.equals("kg")) return FoodProduct.UNIT_GRAMS;
        }
        if (off.quantity != null && LIQUID_PATTERN.matcher(off.quantity.toLowerCase(Locale.ROOT)).find()) {
            return FoodProduct.UNIT_ML;
        }
        return FoodProduct.UNIT_GRAMS;
    }

    /**
     * A quantity in g or ml: the number field if Open Food Facts has it,
     * otherwise we read the text ("50 cl" -> 500, "1,5 L" -> 1500, "250 g" -> 250).
     */
    private Double readQuantity(JsonElement number, String text) {
        if (number != null && number.isJsonPrimitive()) {
            try {
                double value = Double.parseDouble(number.getAsString().trim().replace(',', '.'));
                if (value > 0) return value;
            } catch (NumberFormatException e) {
                // try the text below
            }
        }
        if (text == null) {
            return null;
        }
        Matcher m = QUANTITY_PATTERN.matcher(text.toLowerCase(Locale.ROOT));
        if (!m.find()) {
            return null;
        }
        double value;
        try {
            value = Double.parseDouble(m.group(1).replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
        switch (m.group(2)) {
            case "kg":
            case "l":
                return value * 1000;
            case "cl":
                return value * 10;
            default: // g, ml
                return value;
        }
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
