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
            + "allergens_from_ingredients,allergens_tags,nutriments,"
            + "quantity,product_quantity,product_quantity_unit,serving_quantity,serving_size";

    /** Get one product with its barcode (example: 3017624010701 = Nutella). */
    @GET("api/v2/product/{barcode}.json")
    Call<ProductResponse> getProduct(@Path("barcode") String barcode,
                                     @Query("fields") String fields);

    /**
     * Search products by name with the NEW Open Food Facts search API
     * (search.openfoodfacts.org). It is fast, so we try it first.
     * A full URL in @GET is allowed by Retrofit (it ignores BASE_URL here).
     */
    @GET("https://search.openfoodfacts.org/search")
    Call<SearchResponse> searchProductsNew(@Query("q") String query,
                                           @Query("page_size") int pageSize,
                                           @Query("fields") String fields);

    /**
     * Search products by name with the OLD search (/cgi/search.pl).
     * It is slower and often busy, so we only use it as a backup.
     */
    @GET("cgi/search.pl?search_simple=1&action=process&json=1")
    Call<SearchResponse> searchProducts(@Query("search_terms") String searchTerms,
                                        @Query("page_size") int pageSize,
                                        @Query("fields") String fields);
}
