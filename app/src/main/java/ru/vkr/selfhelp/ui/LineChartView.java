package ru.vkr.selfhelp.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

import ru.vkr.selfhelp.R;

/**
 * Простой линейный график без сторонних библиотек.
 * Рисует одну или две серии точек.
 */
public class LineChartView extends View {

    public static class Series {
        public final List<Float> values = new ArrayList<>();
        public int color = Color.parseColor("#5F7A58");
        public String label = "";

        public Series(int color, String label) {
            this.color = color;
            this.label = label;
        }
    }

    private final List<Series> series = new ArrayList<>();
    private float minValue = 0f;
    private float maxValue = 10f;

    private final Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public LineChartView(Context context) {
        super(context);
        init();
    }

    public LineChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public LineChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        axisPaint.setColor(Color.parseColor("#E3D6BF"));
        axisPaint.setStrokeWidth(2f);

        gridPaint.setColor(Color.parseColor("#E3D6BF"));
        gridPaint.setStrokeWidth(1f);
        gridPaint.setAlpha(120);

        textPaint.setColor(Color.parseColor("#8A7B68"));
        textPaint.setTextSize(26f);

        linePaint.setStrokeWidth(4f);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);

        dotPaint.setStyle(Paint.Style.FILL);
    }

    public void setRange(float min, float max) {
        this.minValue = min;
        this.maxValue = max;
        invalidate();
    }

    public void setSeries(List<Series> list) {
        series.clear();
        if (list != null) series.addAll(list);
        invalidate();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);

        int w = getWidth();
        int h = getHeight();
        float padLeft = 60f;
        float padRight = 20f;
        float padTop = 20f;
        float padBottom = 40f;

        float innerW = w - padLeft - padRight;
        float innerH = h - padTop - padBottom;

        if (innerW <= 0 || innerH <= 0) return;

        // Сетка
        float range = maxValue - minValue;
        if (range <= 0) range = 1f;

        for (int i = 0; i <= 4; i++) {
            float y = padTop + innerH * i / 4f;
            canvas.drawLine(padLeft, y, padLeft + innerW, y, gridPaint);
            float value = maxValue - range * i / 4f;
            canvas.drawText(String.valueOf(Math.round(value)),
                    padLeft - 12f - textPaint.measureText(String.valueOf(Math.round(value))),
                    y + 9f, textPaint);
        }

        // Оси
        canvas.drawLine(padLeft, padTop, padLeft, padTop + innerH, axisPaint);
        canvas.drawLine(padLeft, padTop + innerH, padLeft + innerW, padTop + innerH, axisPaint);

        // Серии
        int maxLen = 0;
        for (Series s : series) {
            maxLen = Math.max(maxLen, s.values.size());
        }
        if (maxLen == 0) {
            canvas.drawText(getContext().getString(R.string.chart_no_data),
                    padLeft + 10f, padTop + innerH / 2f, textPaint);
            return;
        }

        float stepX = maxLen > 1 ? innerW / (maxLen - 1) : 0f;

        for (Series s : series) {
            if (s.values.isEmpty()) continue;

            Path path = new Path();
            linePaint.setColor(s.color);
            dotPaint.setColor(s.color);

            for (int i = 0; i < s.values.size(); i++) {
                float v = s.values.get(i);
                float x = padLeft + stepX * i;
                float norm = (v - minValue) / range;
                norm = Math.max(0f, Math.min(1f, norm));
                float y = padTop + innerH * (1f - norm);

                if (i == 0) {
                    path.moveTo(x, y);
                } else {
                    path.lineTo(x, y);
                }
            }
            canvas.drawPath(path, linePaint);

            for (int i = 0; i < s.values.size(); i++) {
                float v = s.values.get(i);
                float x = padLeft + stepX * i;
                float norm = (v - minValue) / range;
                norm = Math.max(0f, Math.min(1f, norm));
                float y = padTop + innerH * (1f - norm);
                canvas.drawCircle(x, y, 6f, dotPaint);
            }
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = (int) (200 * getResources().getDisplayMetrics().density);
        setMeasuredDimension(width, height);
    }
}
