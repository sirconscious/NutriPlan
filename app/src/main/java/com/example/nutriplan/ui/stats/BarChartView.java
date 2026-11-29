package com.example.nutriplan.ui.stats;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

/**
 * A very simple bar chart drawn by hand on a Canvas (no library needed).
 * One bar per day = calories eaten. The dashed red line = daily target.
 * Green bar: under the target, orange bar: over the target.
 */
public class BarChartView extends View {

    private String[] labels = new String[0];
    private float[] values = new float[0];
    private float target = 0;

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint targetPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    // Constructor used when the view is in an XML layout
    public BarChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        float density = getResources().getDisplayMetrics().density;

        textPaint.setColor(Color.GRAY);
        textPaint.setTextSize(11 * density);
        textPaint.setTextAlign(Paint.Align.CENTER);

        targetPaint.setColor(Color.RED);
        targetPaint.setStrokeWidth(2 * density);
        targetPaint.setStyle(Paint.Style.STROKE);
        targetPaint.setPathEffect(new DashPathEffect(new float[]{10 * density, 6 * density}, 0));
    }

    /** Gives new data to the chart and redraws it. */
    public void setData(String[] labels, float[] values, float target) {
        this.labels = labels;
        this.values = values;
        this.target = target;
        invalidate(); // asks Android to call onDraw again
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (values.length == 0) {
            return;
        }

        float density = getResources().getDisplayMetrics().density;
        float labelSpace = 20 * density; // space under the bars for the dates
        float topSpace = 18 * density;   // space above the bars for the numbers
        float chartHeight = getHeight() - labelSpace - topSpace;
        float slotWidth = (float) getWidth() / values.length;
        float barWidth = slotWidth * 0.6f;

        // The highest value decides the scale (at least the target)
        float max = target;
        for (float v : values) {
            max = Math.max(max, v);
        }
        if (max <= 0) {
            max = 1;
        }

        for (int i = 0; i < values.length; i++) {
            float barHeight = values[i] / max * chartHeight;
            float left = i * slotWidth + (slotWidth - barWidth) / 2;
            float bottom = topSpace + chartHeight;
            float top = bottom - barHeight;
            float centerX = left + barWidth / 2;

            barPaint.setColor(target > 0 && values[i] > target
                    ? Color.rgb(245, 124, 0)    // orange: over the target
                    : Color.rgb(67, 160, 71));  // green: ok
            canvas.drawRect(left, top, left + barWidth, bottom, barPaint);

            if (values[i] > 0) {
                canvas.drawText(String.valueOf(Math.round(values[i])), centerX, top - 4 * density, textPaint);
            }
            if (i < labels.length) {
                canvas.drawText(labels[i], centerX, getHeight() - 4 * density, textPaint);
            }
        }

        // Dashed target line
        if (target > 0) {
            float y = topSpace + chartHeight - target / max * chartHeight;
            canvas.drawLine(0, y, getWidth(), y, targetPaint);
        }
    }
}
