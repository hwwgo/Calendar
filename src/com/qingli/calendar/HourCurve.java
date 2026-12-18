package com.qingli.calendar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** 逐小时温度曲线：小云天气风格，黄色细线 + 每个整点一个圆点 */
public class HourCurve extends View {

    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotIn = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hl = new Paint();
    private final Path path = new Path();

    private final List<Float> temps = new ArrayList<>();
    private float cellW, gap;
    private int nowIdx = -1;

    public HourCurve(Context c) {
        super(c);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(Ui.dp(c, 1.8f));
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
        line.setColor(0xFFFFD86B);

        dot.setStyle(Paint.Style.FILL);
        dot.setColor(0xFFFFD86B);
        dotIn.setStyle(Paint.Style.FILL);
        dotIn.setColor(0xFFFFF3C4);
        hl.setStyle(Paint.Style.FILL);
        hl.setColor(Ui.CARD_HL);
    }

    public void setData(List<WeatherRepo.Hour> hours, float cellWDp, float gapDp, int nowIndex) {
        temps.clear();
        nowIdx = nowIndex;
        cellW = Ui.dp(getContext(), cellWDp);
        gap = Ui.dp(getContext(), gapDp);
        for (int i = 0; i < hours.size(); i++) {
            temps.add((float) hours.get(i).temp);
        }
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(resolveSize(Ui.dp(getContext(), 100), widthSpec),
                resolveSize(Ui.dp(getContext(), 22), heightSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int n = temps.size();
        if (n < 2) return;

        float h = getHeight();
        /* 当前小时的高亮底色贯穿整列（含曲线区域），与上下两行连成一片 */
        if (nowIdx >= 0 && nowIdx < n) {
            float x0 = nowIdx * (cellW + gap);
            canvas.drawRect(x0, 0, x0 + cellW, h, hl);
        }
        float pad = Ui.dp(getContext(), 5);
        float top = pad, bottom = h - pad;
        if (bottom <= top) bottom = top + 1;

        float hi = temps.get(0), lo = temps.get(0);
        for (int i = 1; i < n; i++) {
            hi = Math.max(hi, temps.get(i));
            lo = Math.min(lo, temps.get(i));
        }
        float span = hi - lo;
        /* 温差很小的日子也把线画得近乎水平，跟参考图一样简洁 */
        boolean flat = span < 0.8f;

        float[] xs = new float[n], ys = new float[n];
        for (int i = 0; i < n; i++) {
            xs[i] = i * (cellW + gap) + cellW / 2f;
            float t = flat ? 0.5f : (hi - temps.get(i)) / span;
            ys[i] = top + t * (bottom - top);
        }

        path.reset();
        path.moveTo(xs[0], ys[0]);
        for (int i = 0; i < n - 1; i++) {
            float cx = (xs[i] + xs[i + 1]) / 2f;
            path.cubicTo(cx, ys[i], cx, ys[i + 1], xs[i + 1], ys[i + 1]);
        }
        canvas.drawPath(path, line);

        for (int i = 0; i < n; i++) {
            canvas.drawCircle(xs[i], ys[i], Ui.dp(getContext(), 2.7f), dot);
            canvas.drawCircle(xs[i], ys[i], Ui.dp(getContext(), 1.25f), dotIn);
        }
    }
}
