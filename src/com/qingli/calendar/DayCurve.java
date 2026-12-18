package com.qingli.calendar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.TypedValue;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** 多天温度曲线：小云天气风格，最高温黄线、最低温薄荷绿线，点上标温度 */
public class DayCurve extends View {

    private final Paint lineHi = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lineLo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotHi = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotHiIn = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotLo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotLoIn = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hl = new Paint();
    private final Path p = new Path();

    private final List<Float> his = new ArrayList<>();
    private final List<Float> los = new ArrayList<>();
    private float cellW, gap;
    private int highlightIdx = -1;

    public DayCurve(Context c) {
        super(c);

        lineHi.setStyle(Paint.Style.STROKE);
        lineHi.setStrokeWidth(Ui.dp(c, 1.9f));
        lineHi.setStrokeCap(Paint.Cap.ROUND);
        lineHi.setStrokeJoin(Paint.Join.ROUND);
        lineHi.setColor(0xFFFFD86B);

        lineLo.setStyle(Paint.Style.STROKE);
        lineLo.setStrokeWidth(Ui.dp(c, 1.9f));
        lineLo.setStrokeCap(Paint.Cap.ROUND);
        lineLo.setStrokeJoin(Paint.Join.ROUND);
        lineLo.setColor(0xFF86D6BE);

        dotHi.setStyle(Paint.Style.FILL);
        dotHi.setColor(0xFFFFD86B);
        dotHiIn.setStyle(Paint.Style.FILL);
        dotHiIn.setColor(0xFFFFF3C4);

        dotLo.setStyle(Paint.Style.FILL);
        dotLo.setColor(0xFF86D6BE);
        dotLoIn.setStyle(Paint.Style.FILL);
        dotLoIn.setColor(0xFFD8F2EA);

        label.setColor(0xFF3E444B);
        label.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 11f,
                getResources().getDisplayMetrics()));
        label.setTextAlign(Paint.Align.CENTER);
        label.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL));
        hl.setStyle(Paint.Style.FILL);
        hl.setColor(Ui.CARD_HL);
    }

    public void setData(List<WeatherRepo.Day> days, int from, int count,
                        float cellWDp, float gapDp) {
        setData(days, from, count, cellWDp, gapDp, -1);
    }

    public void setData(List<WeatherRepo.Day> days, int from, int count,
                        float cellWDp, float gapDp, int highlight) {
        his.clear();
        los.clear();
        highlightIdx = highlight;
        cellW = Ui.dp(getContext(), cellWDp);
        gap = Ui.dp(getContext(), gapDp);
        for (int i = from; i < days.size() && i < from + count; i++) {
            his.add((float) days.get(i).tmax);
            los.add((float) days.get(i).tmin);
        }
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(resolveSize(Ui.dp(getContext(), 100), widthSpec),
                resolveSize(Ui.dp(getContext(), 82), heightSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int n = his.size();
        if (n < 2) return;

        float h = getHeight();
        /* 今天那一列的高亮底色贯穿整列（含曲线区域），与上下两行连成一片 */
        if (highlightIdx >= 0 && highlightIdx < n) {
            float x0 = highlightIdx * (cellW + gap);
            canvas.drawRect(x0, 0, x0 + cellW, h, hl);
        }
        float top = Ui.dp(getContext(), 18);
        float bottom = h - Ui.dp(getContext(), 20);
        if (bottom <= top) bottom = h;

        float hi = his.get(0), lo = los.get(0);
        for (int i = 1; i < n; i++) {
            hi = Math.max(hi, his.get(i));
            lo = Math.min(lo, los.get(i));
        }
        float span = hi - lo;
        if (span < 1f) span = 1f;

        float[] xs = new float[n];
        float[] yh = new float[n];
        float[] yl = new float[n];
        for (int i = 0; i < n; i++) {
            xs[i] = i * (cellW + gap) + cellW / 2f;
            yh[i] = top + (hi - his.get(i)) / span * (bottom - top);
            yl[i] = top + (hi - los.get(i)) / span * (bottom - top);
        }

        /* 最低温曲线（薄荷绿） */
        p.reset();
        p.moveTo(xs[0], yl[0]);
        for (int i = 0; i < n - 1; i++) {
            float cx = (xs[i] + xs[i + 1]) / 2f;
            p.cubicTo(cx, yl[i], cx, yl[i + 1], xs[i + 1], yl[i + 1]);
        }
        canvas.drawPath(p, lineLo);

        /* 最高温曲线（暖黄） */
        p.reset();
        p.moveTo(xs[0], yh[0]);
        for (int i = 0; i < n - 1; i++) {
            float cx = (xs[i] + xs[i + 1]) / 2f;
            p.cubicTo(cx, yh[i], cx, yh[i + 1], xs[i + 1], yh[i + 1]);
        }
        canvas.drawPath(p, lineHi);

        for (int i = 0; i < n; i++) {
            canvas.drawCircle(xs[i], yh[i], Ui.dp(getContext(), 3f), dotHi);
            canvas.drawCircle(xs[i], yh[i], Ui.dp(getContext(), 1.3f), dotHiIn);
            canvas.drawCircle(xs[i], yl[i], Ui.dp(getContext(), 3f), dotLo);
            canvas.drawCircle(xs[i], yl[i], Ui.dp(getContext(), 1.3f), dotLoIn);
        }

        /* 每个点上方标最高温、下方标最低温 */
        for (int i = 0; i < n; i++) {
            float y1 = Math.max(yh[i] - Ui.dp(getContext(), 7), Ui.dp(getContext(), 11));
            canvas.drawText(Math.round(his.get(i)) + "°", xs[i], y1, label);
            float y2 = Math.min(yl[i] + Ui.dp(getContext(), 15), h - Ui.dp(getContext(), 3));
            canvas.drawText(Math.round(los.get(i)) + "°", xs[i], y2, label);
        }
    }
}
