package com.example.nutriplan.ui.journal;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.nutriplan.R;
import com.example.nutriplan.data.model.FoodEntry;

import java.util.List;
import java.util.Locale;

/** Custom ArrayAdapter for the foods of the journal (layout item_food_entry.xml). */
public class FoodEntryAdapter extends ArrayAdapter<FoodEntry> {

    public FoodEntryAdapter(@NonNull Context context, @NonNull List<FoodEntry> entries) {
        super(context, R.layout.item_food_entry, entries);
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_food_entry, parent, false);
        }
        FoodEntry entry = getItem(position);
        TextView tvMeal = convertView.findViewById(R.id.tvEntryMeal);
        TextView tvName = convertView.findViewById(R.id.tvEntryName);
        TextView tvDetails = convertView.findViewById(R.id.tvEntryDetails);

        if (entry != null) {
            tvMeal.setText(entry.getMealType() != null ? entry.getMealType().getLabel() : "");
            tvName.setText(entry.getFoodName());
            tvDetails.setText(String.format(Locale.getDefault(),
                    "%.0f %s  ·  %.0f kcal  ·  P %.1f g  C %.1f g  F %.1f g",
                    entry.getGrams(), entry.getUnit() != null ? entry.getUnit() : "g", entry.getCalories(), entry.getProteins(),
                    entry.getCarbohydrates(), entry.getFat()));
        }
        return convertView;
    }
}
