package com.qingli.calendar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.view.View;

/** 未来 2 小时降雨强度曲线：左侧「大 / 中 / 小」刻度，蓝色平滑曲线 + 渐变面积 */
public class RainChart extends View {

    private static final int LINE = 0xFF4A9BF5;
    private static final int GRID = 0xFFE6EBF1;
    private static final int LABEL = 0xFF8D949C;
    private static final float MAX_V = 3.15f;

    private float[] values = new float[0];
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path linePath = new Path();
    private final Path fillPath = new Path();

    public RainChart(Context c) {
        super(c);
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(Ui.dp(c, 0.8f));
        gridPaint.setColor(GRID);

        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(Ui.dp(c, 2.3f));
        linePaint.setColor(LINE);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);

        fillPaint.setStyle(Paint.Style.FILL);

        textPaint.setColor(LABEL);
        textPaint.setTextSize(11f * c.getResources().getDisplayMetrics().scaledDensity);
    }

    public void setValues(float[] v) {
        values = v == null ? new float[0] : v.clone();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        float d = getResources().getDisplayMetrics().density;
        float plotL = 27f * d;
        float plotR = w - 8f * d;
        float plotT = 10f * d;
        float plotB = h - 27f * d;
        float plotW = plotR - plotL;
        float plotH = plotB - plotT;

        /* 纵向三级刻度：大 / 中 / 小 */
        String[] yLabels = {"大", "中", "小"};
        float[] yVals = {3f, 2f, 1f};
        textPaint.setTextAlign(Paint.Align.RIGHT);
        float fontH = textPaint.getTextSize();
        for (int i = 0; i < yLabels.length; i++) {
            float y = plotB - yVals[i] / MAX_V * plotH;
            canvas.drawLine(plotL, y, plotR, y, gridPaint);
            canvas.drawText(yLabels[i], plotL - 8f * d, y + fontH * 0.36f, textPaint);
        }
        /* 顶部与底部边界细线 */
        canvas.drawLine(plotL, plotT, plotR, plotT, gridPaint);
        canvas.drawLine(plotL, plotB, plotR, plotB, gridPaint);

        /* 横向时间刻度：现在 / 0.5小时 / 1小时 / 1.5小时 / 2小时 */
        String[] xLabels = {"现在", "0.5小时", "1小时", "1.5小时", "2小时"};
        float xTextY = plotB + 18f * d;
        for (int i = 0; i < xLabels.length; i++) {
            float x = plotL + plotW * i / (xLabels.length - 1);
            if (i == 0) {
                textPaint.setTextAlign(Paint.Align.LEFT);
                canvas.drawText(xLabels[i], plotL, xTextY, textPaint);
            } else if (i == xLabels.length - 1) {
                textPaint.setTextAlign(Paint.Align.RIGHT);
                canvas.drawText(xLabels[i], plotR, xTextY, textPaint);
            } else {
                textPaint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText(xLabels[i], x, xTextY, textPaint);
            }
        }

        int n = values.length;
        if (n < 2 || plotW <= 0 || plotH <= 0) return;
        float[] xs = new float[n];
        float[] ys = new float[n];
        for (int i = 0; i < n; i++) {
            xs[i] = plotL + plotW * i / (n - 1);
            float v = Math.max(0f, Math.min(MAX_V, values[i]));
            ys[i] = plotB - v / MAX_V * plotH;
        }

        /* 平滑曲线：相邻点用二次贝塞尔衔接 */
        linePath.reset();
        linePath.moveTo(xs[0], ys[0]);
        for (int i = 1; i < n - 1; i++) {
            float mx = (xs[i] + xs[i + 1]) / 2f;
            float my = (ys[i] + ys[i + 1]) / 2f;
            linePath.quadTo(xs[i], ys[i], mx, my);
        }
        linePath.lineTo(xs[n - 1], ys[n - 1]);

        fillPath.reset();
        fillPath.set(linePath);
        fillPath.lineTo(xs[n - 1], plotB);
        fillPath.lineTo(xs[0], plotB);
        fillPath.close();
        fillPaint.setShader(new LinearGradient(0, plotT, 0, plotB,
                0x994A9BF5, 0x0D4A9BF5, Shader.TileMode.CLAMP));
        canvas.drawPath(fillPath, fillPaint);
        canvas.drawPath(linePath, linePaint);
    }
}
