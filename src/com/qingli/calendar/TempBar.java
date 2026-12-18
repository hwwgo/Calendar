package com.qingli.calendar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/** 温度区间条：标出某天在整体温区中的位置 */
public class TempBar extends View {

    private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private float start = 0f, end = 1f;

    public TempBar(Context c) {
        super(c);
        bg.setColor(0xFFE3EEF9);
        fg.setColor(0xFFD98E3A);
    }

    public void setRange(float s, float e) {
        start = Math.max(0f, Math.min(1f, s));
        end = Math.max(start + 0.06f, Math.min(1f, e));
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        if (w > 0) {
            fg.setShader(new LinearGradient(0, 0, w, 0,
                    0xFFF0C987, 0xFFD07E2A, Shader.TileMode.CLAMP));
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float h = getHeight();
        float r = h / 2f;
        rect.set(0, 0, getWidth(), h);
        canvas.drawRoundRect(rect, r, r, bg);
        float l = getWidth() * start;
        float rr = getWidth() * end;
        rect.set(l, 0, rr, h);
        canvas.drawRoundRect(rect, r, r, fg);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int h = Ui.dp(getContext(), 6);
        setMeasuredDimension(resolveSize(Ui.dp(getContext(), 56), widthSpec),
                resolveSize(h, heightSpec));
    }
}
