package com.example.nutriplan.data.model;

import java.util.ArrayList;
import java.util.List;

/** The shopping list, saved at users/{uid}/shoppingLists/current. */
public class ShoppingList {

    private List<ShoppingItem> items = new ArrayList<>();
    private long updatedAt;

    // Empty constructor needed by Firestore
    public ShoppingList() {
    }

    public List<ShoppingItem> getItems() { return items; }
    public void setItems(List<ShoppingItem> items) { this.items = items; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
}
