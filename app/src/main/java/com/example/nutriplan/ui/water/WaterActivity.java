package com.example.nutriplan.ui.water;

import android.os.Bundle;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.nutriplan.R;
import com.example.nutriplan.data.DataCallback;
import com.example.nutriplan.data.WaterRepository;
import com.example.nutriplan.data.model.WaterLog;
import com.example.nutriplan.util.DateUtils;

/** Water log: + / - one glass (250 ml), saved in Firestore for today. */
public class WaterActivity extends AppCompatActivity {

    private TextView tvWaterCount;
    private ProgressBar pbWater;

    private final WaterRepository repository = new WaterRepository();
    private WaterLog waterLog; // null until loaded

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_water);

        tvWaterCount = findViewById(R.id.tvWaterCount);
        pbWater = findViewById(R.id.pbWater);
        Button btnPlus = findViewById(R.id.btnWaterPlus);
        Button btnMinus = findViewById(R.id.btnWaterMinus);

        btnPlus.setOnClickListener(v -> changeGlasses(1));
        btnMinus.setOnClickListener(v -> changeGlasses(-1));

        repository.loadDay(DateUtils.today(), callback);
    }

    private void changeGlasses(int change) {
        if (waterLog == null) {
            return; // still loading
        }
        int newValue = Math.max(0, waterLog.getGlasses() + change);
        waterLog.setGlasses(newValue);
        showLog(); // show it now, then save
        repository.save(waterLog, callback);

        if (change > 0 && newValue == waterLog.getGoalGlasses()) {
            Toast.makeText(this, R.string.water_goal_reached, Toast.LENGTH_SHORT).show();
        }
    }

    private final DataCallback<WaterLog> callback = new DataCallback<WaterLog>() {
        @Override
        public void onSuccess(WaterLog log) {
            waterLog = log;
            showLog();
        }

        @Override
        public void onError(String message) {
            Toast.makeText(WaterActivity.this, message, Toast.LENGTH_LONG).show();
        }
    };

    private void showLog() {
        tvWaterCount.setText(getString(R.string.water_count, waterLog.getGlasses(), waterLog.getGoalGlasses()));
        pbWater.setMax(waterLog.getGoalGlasses());
        pbWater.setProgress(Math.min(waterLog.getGlasses(), waterLog.getGoalGlasses()));
    }
}
