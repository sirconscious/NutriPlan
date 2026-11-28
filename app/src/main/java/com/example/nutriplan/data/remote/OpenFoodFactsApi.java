package com.example.nutriplan.data.remote;

import com.example.nutriplan.data.remote.dto.ProductResponse;
import com.example.nutriplan.data.remote.dto.SearchResponse;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * Retrofit interface for the Open Food Facts API.
 * Docs: https://openfoodfacts.github.io/openfoodfacts-server/api/
 *
 * No API key is needed. We only ask for the fields we use, so the answers stay small.
 */
public interface OpenFoodFactsApi {

    String BASE_URL = "https://world.openfoodfacts.org/";

    /** Fields we need for FoodProduct + NutritionInfo. */
    String FIELDS = "code,product_name,brands,image_front_url,nutriscore_grade,"
            + "allergens_from_ingredients,allergens_tags,nutriments";

    /** Get one product with its barcode (example: 3017624010701 = Nutella). */
    @GET("api/v2/product/{barcode}.json")
    Call<ProductResponse> getProduct(@Path("barcode") String barcode,
                                     @Query("fields") String fields);

    /** Search products by name (example: "yogurt"). */
    @GET("cgi/search.pl?search_simple=1&action=process&json=1")
    Call<SearchResponse> searchProducts(@Query("search_terms") String searchTerms,
                                        @Query("page_size") int pageSize,
                                        @Query("fields") String fields);
}
