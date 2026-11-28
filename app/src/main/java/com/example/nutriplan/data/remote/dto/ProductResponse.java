package com.example.nutriplan.data.remote.dto;

import com.google.gson.annotations.SerializedName;

/**
 * Answer of GET /api/v2/product/{barcode}.json
 *
 * status = 1 means the product was found, status = 0 means it does not exist.
 */
public class ProductResponse {

    @SerializedName("code")
    public String code;

    @SerializedName("status")
    public int status;

    @SerializedName("status_verbose")
    public String statusVerbose;

    @SerializedName("product")
    public OffProduct product;
}
