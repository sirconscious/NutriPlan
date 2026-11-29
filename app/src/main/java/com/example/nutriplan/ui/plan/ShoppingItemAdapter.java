package com.example.nutriplan.ui.plan;

import android.content.Context;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;

import androidx.annotation.NonNull;

import com.example.nutriplan.R;
import com.example.nutriplan.data.model.ShoppingItem;

import java.util.List;
import java.util.Locale;

/**
 * Custom ArrayAdapter for the shopping list: each line is a CheckBox.
 * When a box is clicked we tell the Activity so it can save the list.
 */
public class ShoppingItemAdapter extends ArrayAdapter<ShoppingItem> {

    /** Called when the user ticks / unticks an item. */
    public interface OnItemCheckedListener {
        void onItemChecked(ShoppingItem item);
    }

    private final OnItemCheckedListener listener;

    public ShoppingItemAdapter(@NonNull Context context, @NonNull List<ShoppingItem> items,
                               OnItemCheckedListener listener) {
        super(context, R.layout.item_shopping, items);
        this.listener = listener;
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_shopping, parent, false);
        }
        CheckBox cbItem = (CheckBox) convertView;
        ShoppingItem item = getItem(position);
        if (item == null) {
            return convertView;
        }

        if (item.getGrams() > 0) {
            cbItem.setText(String.format(Locale.getDefault(), "%s (%.0f g)", item.getName(), item.getGrams()));
        } else {
            cbItem.setText(item.getName());
        }
        cbItem.setChecked(item.isChecked());
        updateStrike(cbItem, item.isChecked());

        // setOnClickListener (not setOnCheckedChangeListener) because rows are reused
        cbItem.setOnClickListener(v -> {
            item.setChecked(cbItem.isChecked());
            updateStrike(cbItem, item.isChecked());
            if (listener != null) {
                listener.onItemChecked(item);
            }
        });
        return convertView;
    }

    /** Checked items are crossed out. */
    private void updateStrike(CheckBox box, boolean checked) {
        if (checked) {
            box.setPaintFlags(box.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        } else {
            box.setPaintFlags(box.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
        }
    }
}
