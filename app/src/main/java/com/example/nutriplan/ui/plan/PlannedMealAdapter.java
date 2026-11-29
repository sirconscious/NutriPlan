package com.example.nutriplan.ui.plan;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.nutriplan.R;
import com.example.nutriplan.data.model.PlannedMeal;

import java.util.List;
import java.util.Locale;

/** Custom ArrayAdapter for the planned meals (layout item_two_lines.xml). */
public class PlannedMealAdapter extends ArrayAdapter<PlannedMeal> {

    public PlannedMealAdapter(@NonNull Context context, @NonNull List<PlannedMeal> meals) {
        super(context, R.layout.item_two_lines, meals);
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_two_lines, parent, false);
        }
        PlannedMeal meal = getItem(position);
        TextView tvLine1 = convertView.findViewById(R.id.tvLine1);
        TextView tvLine2 = convertView.findViewById(R.id.tvLine2);
        if (meal != null) {
            tvLine1.setText(meal.getFoodName());
            String type = meal.getMealType() != null ? meal.getMealType().getLabel() : "";
            tvLine2.setText(String.format(Locale.getDefault(), "%s  ·  %.0f g", type, meal.getGrams()));
        }
        return convertView;
    }
}
