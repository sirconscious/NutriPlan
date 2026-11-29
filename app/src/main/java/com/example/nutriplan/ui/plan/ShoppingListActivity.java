package com.example.nutriplan.ui.plan;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nutriplan.R;
import com.example.nutriplan.data.DataCallback;
import com.example.nutriplan.data.MealPlanRepository;
import com.example.nutriplan.data.model.ShoppingItem;
import com.example.nutriplan.data.model.ShoppingList;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Shopping list (made from the meal plan, or items added by hand). */
public class ShoppingListActivity extends AppCompatActivity {

    private TextView tvEmpty;

    private final MealPlanRepository repository = new MealPlanRepository();
    private final List<ShoppingItem> items = new ArrayList<>();
    private ShoppingItemAdapter adapter;
    private ShoppingList shoppingList = new ShoppingList();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shopping_list);

        tvEmpty = findViewById(R.id.tvEmpty);
        ListView lvShopping = findViewById(R.id.lvShopping);
        Button btnAddItem = findViewById(R.id.btnAddItem);
        Button btnClearChecked = findViewById(R.id.btnClearChecked);

        // Ticking a box saves the whole list
        adapter = new ShoppingItemAdapter(this, items, item -> save());
        lvShopping.setAdapter(adapter);

        btnAddItem.setOnClickListener(v -> showAddDialog());
        btnClearChecked.setOnClickListener(v -> clearChecked());

        load();
    }

    private void load() {
        repository.loadShoppingList(listCallback);
    }

    private void save() {
        shoppingList.setItems(new ArrayList<>(items));
        repository.saveShoppingList(shoppingList, listCallback);
    }

    private final DataCallback<ShoppingList> listCallback = new DataCallback<ShoppingList>() {
        @Override
        public void onSuccess(ShoppingList list) {
            shoppingList = list;
            items.clear();
            items.addAll(list.getItems());
            adapter.notifyDataSetChanged();
            tvEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        }

        @Override
        public void onError(String message) {
            Toast.makeText(ShoppingListActivity.this, message, Toast.LENGTH_LONG).show();
        }
    };

    private void showAddDialog() {
        EditText etName = new EditText(this);
        etName.setHint(R.string.hint_food_name);
        int padding = (int) (20 * getResources().getDisplayMetrics().density);
        etName.setPadding(padding, padding, padding, padding);

        new AlertDialog.Builder(this)
                .setTitle(R.string.btn_add_item)
                .setView(etName)
                .setPositiveButton(R.string.add, (dialog, which) -> {
                    String name = etName.getText().toString().trim();
                    if (name.isEmpty()) {
                        return;
                    }
                    items.add(new ShoppingItem(name, 0));
                    save();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void clearChecked() {
        Iterator<ShoppingItem> it = items.iterator();
        while (it.hasNext()) {
            if (it.next().isChecked()) {
                it.remove();
            }
        }
        save();
    }
}
