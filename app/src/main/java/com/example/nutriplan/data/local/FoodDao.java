package com.example.nutriplan.data.local;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.nutriplan.data.model.FoodProduct;

import java.util.List;

/**
 * Room DAO for the cached food products.
 *
 * These methods are blocking, so they must be called from a background
 * thread (FoodRepository takes care of that).
 */
@Dao
public interface FoodDao {

    /** Returns the cached product or null if we never saved it. */
    @Query("SELECT * FROM food_products WHERE barcode = :barcode LIMIT 1")
    FoodProduct getByBarcode(String barcode);

    /** Offline search: products whose name or brand contains the text. */
    @Query("SELECT * FROM food_products WHERE name LIKE '%' || :text || '%' "
            + "OR brand LIKE '%' || :text || '%' ORDER BY name LIMIT 50")
    List<FoodProduct> searchByName(String text);

    /** Saves a product. If the barcode already exists, the old row is replaced (refresh). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(FoodProduct product);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<FoodProduct> products);

    @Query("DELETE FROM food_products")
    void deleteAll();
}
