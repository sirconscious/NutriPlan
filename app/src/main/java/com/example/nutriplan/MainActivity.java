package com.example.nutriplan;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.nutriplan.ui.food.FoodSearchActivity;
import com.example.nutriplan.ui.food.ScanActivity;

/**
 * Temporary main menu.
 * There is no login screen yet, so this screen simply opens the Food screens.
 * TODO (team): replace/extend with the real home screen after login.
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        Button btnScan = findViewById(R.id.btnScan);
        Button btnSearch = findViewById(R.id.btnSearch);

        // Explicit Intents to open the Food screens
        btnScan.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, ScanActivity.class)));
        btnSearch.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, FoodSearchActivity.class)));
    }
}
