package com.example.nutriplan.data.local;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.example.nutriplan.data.model.FoodProduct;

/**
 * The local Room database of the app.
 *
 * For now it only holds the Food cache. Teammates can add their own
 * entities here later (remember to increase the version number).
 * Version 2: FoodProduct got unit / quantity columns.
 */
@Database(entities = {FoodProduct.class}, version = 2, exportSchema = false)
public abstract class NutriPlanDatabase extends RoomDatabase {

    private static final String DATABASE_NAME = "nutriplan.db";

    // Only one instance for the whole app (singleton)
    private static volatile NutriPlanDatabase instance;

    public abstract FoodDao foodDao();

    public static NutriPlanDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (NutriPlanDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                            context.getApplicationContext(),
                            NutriPlanDatabase.class,
                            DATABASE_NAME
                    )
                            // The table is only a cache of Open Food Facts, so when we change it
                            // (new version number) we simply delete it and download again.
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return instance;
    }
}
