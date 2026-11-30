package com.example.nutriplan.ui.food;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.nutriplan.R;
import com.example.nutriplan.data.model.FoodProduct;
import com.example.nutriplan.data.model.NutritionInfo;

import java.util.List;
import java.util.Locale;

/**
 * Custom ArrayAdapter for the search results ListView.
 * Each line uses the layout item_food.xml (name, brand, calories).
 */
public class FoodAdapter extends ArrayAdapter<FoodProduct> {

    public FoodAdapter(@NonNull Context context, @NonNull List<FoodProduct> products) {
        super(context, R.layout.item_food, products);
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        // Reuse the old row if Android gives us one (faster scrolling)
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_food, parent, false);
        }

        FoodProduct product = getItem(position);
        TextView tvName = convertView.findViewById(R.id.tvItemName);
        TextView tvBrand = convertView.findViewById(R.id.tvItemBrand);
        TextView tvKcal = convertView.findViewById(R.id.tvItemKcal);

        if (product != null) {
            tvName.setText(product.getDisplayName());
            tvBrand.setText(product.getBrand() != null ? product.getBrand() : "");

            NutritionInfo n = product.getNutrition();
            if (n != null && n.hasCalories()) {
                tvKcal.setText(String.format(Locale.getDefault(), "%.0f kcal / 100 %s",
                        n.getEnergyKcal(), product.getUnitOrGrams()));
            } else {
                tvKcal.setText("");
            }
        }
        return convertView;
    }
}
