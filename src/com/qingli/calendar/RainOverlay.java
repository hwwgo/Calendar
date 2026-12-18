package com.qingli.calendar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;

import java.util.Random;

/** 天气页降雨动画：一条条白色雨线从上往下落，不拦截任何触摸事件 */
public class RainOverlay extends View {

    private static final int COUNT = 46;
    private final float[] xs = new float[COUNT];
    private final float[] ys = new float[COUNT];
    private final float[] speeds = new float[COUNT];
    private final float[] lens = new float[COUNT];
    private final float[] widths = new float[COUNT];
    private final int[] alphas = new int[COUNT];
    private final Random rnd = new Random(20261216L);
    private final Paint shade = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint core = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean raining;
    private boolean running;
    private long lastTick;
    private int initW = -1;
    private int initH = -1;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            long now = SystemClock.uptimeMillis();
            float dt = lastTick == 0 ? 0.016f : Math.min(0.05f, (now - lastTick) / 1000f);
            lastTick = now;
            int h = getHeight();
            int w = getWidth();
            if (w > 0 && h > 0) {
                ensureDrops(w, h);
                for (int i = 0; i < COUNT; i++) {
                    ys[i] += speeds[i] * dt;
                    if (ys[i] - lens[i] > h) respawn(i, w, h, true);
                }
                invalidate();
            }
            postDelayed(this, 16);
        }
    };

    public RainOverlay(Context c) {
        super(c);
        shade.setStyle(Paint.Style.STROKE);
        shade.setStrokeCap(Paint.Cap.ROUND);
        core.setStyle(Paint.Style.STROKE);
        core.setStrokeCap(Paint.Cap.ROUND);
        setClickable(false);
        setFocusable(false);
        setVisibility(GONE);
    }

    public void setRaining(boolean r) {
        if (raining == r) {
            updateRunning();
            return;
        }
        raining = r;
        super.setVisibility(r ? VISIBLE : GONE);
        updateRunning();
    }

    public boolean isRaining() {
        return raining;
    }

    private void updateRunning() {
        boolean should = raining && isAttachedToWindow()
                && getVisibility() == VISIBLE && getWindowVisibility() == VISIBLE;
        if (should && !running) {
            running = true;
            lastTick = 0;
            int w = getWidth(), h = getHeight();
            if (w > 0 && h > 0) ensureDrops(w, h);
            postDelayed(tick, 16);
        } else if (!should && running) {
            running = false;
            removeCallbacks(tick);
        }
    }

    private void ensureDrops(int w, int h) {
        if (w == initW && h == initH) return;
        initW = w;
        initH = h;
        for (int i = 0; i < COUNT; i++) respawn(i, w, h, false);
    }

    private void respawn(int i, int w, int h, boolean fromTop) {
        float d = getResources().getDisplayMetrics().density;
        xs[i] = rnd.nextFloat() * w;
        lens[i] = (26f + rnd.nextFloat() * 44f) * d;
        speeds[i] = (620f + rnd.nextFloat() * 820f) * d;
        widths[i] = 0.7f + rnd.nextFloat() * 0.8f;
        alphas[i] = 70 + rnd.nextInt(100);
        if (fromTop) {
            ys[i] = -lens[i] - rnd.nextFloat() * h * 0.12f;
        } else {
            ys[i] = rnd.nextFloat() * (h + lens[i]) - lens[i];
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!raining || getWidth() <= 0 || getHeight() <= 0) return;
        float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < COUNT; i++) {
            float x = xs[i];
            float y1 = ys[i] - lens[i];
            float y2 = ys[i];
            /* 底层淡蓝灰线：在浅色卡片上也能看见；上层白线：在蓝色头图上更像截图里的雨丝 */
            shade.setColor(0xFF8FB4DC);
            shade.setAlpha((int) (alphas[i] * 0.45f));
            shade.setStrokeWidth(2.4f * d * widths[i]);
            canvas.drawLine(x, y1, x, y2, shade);
            core.setColor(0xFFFFFFFF);
            core.setAlpha(alphas[i]);
            core.setStrokeWidth(1.15f * d * widths[i]);
            canvas.drawLine(x, y1, x, y2, core);
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        updateRunning();
    }

    @Override
    protected void onDetachedFromWindow() {
        running = false;
        removeCallbacks(tick);
        super.onDetachedFromWindow();
    }

    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        updateRunning();
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        updateRunning();
    }
}
