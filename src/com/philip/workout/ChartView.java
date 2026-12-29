package com.philip.workout;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import java.util.List;

/** Minimal bar chart (no library): values oldest→newest, PR bars highlighted. */
public class ChartView extends View {

    private List<Double> values;
    private List<Boolean> highlight;
    private final Paint barPaint = new Paint();
    private final Paint hiPaint = new Paint();
    private final Paint textPaint = new Paint();

    public ChartView(Context ctx) {
        super(ctx);
        barPaint.setColor(Ui.ACCENT);
        hiPaint.setColor(Ui.GREEN);
        textPaint.setColor(Ui.MUTED);
        textPaint.setTypeface(Ui.font(getContext()));
        float density = getResources().getDisplayMetrics().density;
        textPaint.setTextSize(12f * density);
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setData(List<Double> values, List<Boolean> highlight) {
        this.values = values;
        this.highlight = highlight;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        setMeasuredDimension(w, (int) (180 * getResources().getDisplayMetrics().density));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (values == null || values.isEmpty()) return;
        double max = 0, min = Double.MAX_VALUE;
        for (double v : values) {
            if (v > max) max = v;
            if (v < min) min = v;
        }
        if (max <= 0) return;
        // scale from a floor below min so differences are visible
        double floor = Math.max(0, min - (max - min) * 0.5 - max * 0.05);
        float w = getWidth();
        float h = getHeight();
        float labelH = 18f * getResources().getDisplayMetrics().density;
        float slot = w / values.size();
        float barW = Math.min(slot * 0.65f, 90f);
        for (int i = 0; i < values.size(); i++) {
            double v = values.get(i);
            float frac = (float) ((v - floor) / (max - floor));
            float barH = Math.max(8f, frac * (h - labelH - 10f));
            // RTL: oldest on the right
            float cx = w - slot * (i + 0.5f);
            boolean hi = highlight != null && i < highlight.size()
                    && Boolean.TRUE.equals(highlight.get(i));
            canvas.drawRect(cx - barW / 2, h - labelH - barH, cx + barW / 2,
                    h - labelH, hi ? hiPaint : barPaint);
            canvas.drawText(Ui.fmtWeight(v), cx,
                    h - 4f * getResources().getDisplayMetrics().density, textPaint);
        }
    }
}
