package com.example.nutriplan.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Answer of the Open Food Facts text search (/cgi/search.pl). */
public class SearchResponse {

    @SerializedName("count")
    public int count;

    @SerializedName("products")
    public List<OffProduct> products;
}
