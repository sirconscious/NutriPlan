package com.example.nutriplan.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * Answer of the Open Food Facts search.
 *
 * - The new search API (search.openfoodfacts.org) puts the products in "hits".
 * - The old search (/cgi/search.pl) puts them in "products".
 * We accept both, getProducts() returns whichever is filled.
 */
public class SearchResponse {

    @SerializedName("count")
    public int count;

    @SerializedName("products")
    public List<OffProduct> products;

    @SerializedName("hits")
    public List<OffProduct> hits;

    public List<OffProduct> getProducts() {
        if (hits != null) {
            return hits;
        }
        return products;
    }
}
