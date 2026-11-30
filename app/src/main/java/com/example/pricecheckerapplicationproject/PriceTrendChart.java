package com.example.pricecheckerapplicationproject;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

public final class PriceTrendChart extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final double[] values;
    private final boolean darkMode;
    private final int accent;
    private final int muted;
    private final int grid;

    public PriceTrendChart(Context context, double[] values, boolean darkMode, int accent) {
        super(context);
        this.values = values.clone();
        this.darkMode = darkMode;
        this.accent = accent;
        this.muted = darkMode ? 0xFF9BA7B8 : 0xFF8A94A6;
        this.grid = darkMode ? 0xFF293444 : 0xFFE9EDF3;
        setContentDescription("Illustrative price trend chart");
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float left = dp(12);
        float right = getWidth() - dp(12);
        float top = dp(12);
        float bottom = getHeight() - dp(30);
        if (values.length < 2 || right <= left || bottom <= top) return;

        paint.setStrokeWidth(dp(1));
        paint.setColor(grid);
        paint.setStyle(Paint.Style.STROKE);
        for (int i = 0; i < 4; i++) {
            float y = top + (bottom - top) * i / 3f;
            canvas.drawLine(left, y, right, y, paint);
        }

        double min = values[0];
        double max = values[0];
        for (double value : values) {
            min = Math.min(min, value);
            max = Math.max(max, value);
        }
        double spread = Math.max(1, max - min);
        Path line = new Path();
        Path area = new Path();
        for (int i = 0; i < values.length; i++) {
            float x = left + (right - left) * i / (values.length - 1f);
            float y = bottom - (float) ((values[i] - min) / spread) * (bottom - top) * 0.82f
                    - (bottom - top) * 0.08f;
            if (i == 0) {
                line.moveTo(x, y);
                area.moveTo(x, bottom);
                area.lineTo(x, y);
            } else {
                line.lineTo(x, y);
                area.lineTo(x, y);
            }
        }
        area.lineTo(right, bottom);
        area.close();

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(darkMode ? 0x333C7DFF : 0x223C7DFF);
        canvas.drawPath(area, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(3));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setColor(accent);
        canvas.drawPath(line, paint);

        float lastX = right;
        float lastY = bottom - (float) ((values[values.length - 1] - min) / spread) * (bottom - top) * 0.82f
                - (bottom - top) * 0.08f;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(accent);
        canvas.drawCircle(lastX, lastY, dp(5), paint);
        paint.setColor(darkMode ? 0xFF18212E : 0xFFFFFFFF);
        canvas.drawCircle(lastX, lastY, dp(2.5f), paint);

        paint.setTextSize(dp(11));
        paint.setTypeface(android.graphics.Typeface.create("sans-serif-medium", 0));
        paint.setColor(muted);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawText("30 DAYS AGO", left, getHeight() - dp(8), paint);
        String today = "TODAY";
        float labelWidth = paint.measureText(today);
        canvas.drawText(today, right - labelWidth, getHeight() - dp(8), paint);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
