package com.qingli.calendar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** 手绘天气图标：0晴 1多云 2阴 3雨 4雪 5雷 6雾 */
public class WeatherIcon extends View {

    private final int type;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int color = 0xFF7C8590;
    private int sizeDp = 26;
    /** 彩色模式：晴=金黄、云=白蓝、雨=蓝、雷=黄闪电；调用 setIconColor 则切回单色 */
    private boolean colorful = true;
    /** 夜晚：晴天/少云改画弯月 */
    private boolean night = false;

    public WeatherIcon(Context c, int type) {
        super(c);
        this.type = type;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        fill.setStyle(Paint.Style.FILL);
    }

    public void setIconColor(int c) {
        color = c;
        colorful = false;
        invalidate();
    }

    public void setNight(boolean n) {
        if (night != n) {
            night = n;
            invalidate();
        }
    }

    public void setSizeDp(int dp) {
        sizeDp = dp;
        requestLayout();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int px = Ui.dp(getContext(), sizeDp);
        setMeasuredDimension(resolveSize(px, widthSpec), resolveSize(px, heightSpec));
    }

    private Path cloud(float u, float dy) {
        Path p = new Path();
        p.moveTo(6.5f * u, (16.6f + dy) * u);
        p.cubicTo(5.1f * u, (16.6f + dy) * u, 4.2f * u, (15.5f + dy) * u, 4.6f * u, (14.3f + dy) * u);
        p.cubicTo(5.0f * u, (13.1f + dy) * u, 6.3f * u, (12.4f + dy) * u, 7.5f * u, (12.7f + dy) * u);
        p.cubicTo(7.9f * u, (10.6f + dy) * u, 9.8f * u, (9.4f + dy) * u, 11.8f * u, (9.8f + dy) * u);
        p.cubicTo(13.6f * u, (10.2f + dy) * u, 14.9f * u, (11.4f + dy) * u, 15.0f * u, (12.8f + dy) * u);
        p.cubicTo(16.9f * u, (12.6f + dy) * u, 18.4f * u, (13.9f + dy) * u, 18.4f * u, (15.4f + dy) * u);
        p.cubicTo(18.4f * u, (16.2f + dy) * u, 18.0f * u, (16.6f + dy) * u, 17.2f * u, (16.6f + dy) * u);
        p.close();
        return p;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float s = Math.min(getWidth(), getHeight());
        float u = s / 24f;
        canvas.save();
        canvas.translate((getWidth() - s) / 2f, (getHeight() - s) / 2f);
        if (colorful) {
            canvas.scale(1.08f, 1.08f, 12 * u, 12 * u);
            drawColorful(canvas, u);
        } else {
            drawMono(canvas, u);
        }
        canvas.restore();
    }

    /* ---------------- 彩色 ---------------- */

    private void sun(Canvas canvas, float u, float cx, float cy, float r, float rayIn, float rayOut) {
        /* 光晕只在大图标上画，小图标里会糊成一块黄斑 */
        if (sizeDp >= 40) {
            fill.setColor(0x2EFFC53D);
            canvas.drawCircle(cx * u, cy * u, Math.min(10.4f, rayOut * 1.1f) * u, fill);
        }
        fill.setColor(0xFFFFC53D);
        canvas.drawCircle(cx * u, cy * u, r * u, fill);
        p.setColor(0xFFFFB020);
        p.setStrokeWidth(Math.max(1.2f, 1.7f * u));
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 4 * i + 0.2;
            canvas.drawLine((float) (cx + Math.cos(a) * rayIn) * u, (float) (cy + Math.sin(a) * rayIn) * u,
                    (float) (cx + Math.cos(a) * rayOut) * u, (float) (cy + Math.sin(a) * rayOut) * u, p);
        }
    }

    private void moon(Canvas canvas, float u, float cx, float cy, float r) {
        Path m = new Path();
        m.setFillType(Path.FillType.EVEN_ODD);
        m.addCircle(cx * u, cy * u, r * u, Path.Direction.CW);
        m.addCircle((cx + r * 0.46f) * u, (cy - r * 0.22f) * u, r * 0.82f * u, Path.Direction.CW);
        fill.setColor(0xFFFFD45E);
        canvas.drawPath(m, fill);
        fill.setColor(0xFFFFE08A);
        canvas.drawCircle((cx + r * 1.12f) * u, (cy - r * 0.78f) * u,
                Math.max(0.55f, r * 0.15f) * u, fill);
        canvas.drawCircle((cx + r * 1.28f) * u, (cy + r * 0.5f) * u,
                Math.max(0.42f, r * 0.11f) * u, fill);
    }

    private void cloudShape(Canvas canvas, float u, float dy, int body, int edge) {
        Path path = cloud(u, dy);
        fill.setColor(body);
        canvas.drawPath(path, fill);
        p.setColor(edge);
        p.setStrokeWidth(Math.max(0.9f, 1.25f * u));
        canvas.drawPath(path, p);
    }

    private void drawColorful(Canvas canvas, float u) {
        int white = 0xFFF2F9FF;
        int whiteEdge = 0xFF8FB6DD;
        int gray = 0xFFDCE8F6;
        int grayEdge = 0xFF9DBBD9;
        switch (type) {
            case 0:
                if (night) {
                    moon(canvas, u, 11.8f, 11.8f, 5.0f);
                } else {
                    sun(canvas, u, 12, 12, 4.9f, 7.2f, 9.4f);
                }
                break;
            case 1:
                if (night) {
                    moon(canvas, u, 15.6f, 8.6f, 3.5f);
                } else {
                    sun(canvas, u, 15.6f, 8.6f, 3.4f, 5.2f, 6.9f);
                }
                cloudShape(canvas, u, 2.4f, white, whiteEdge);
                break;
            case 2:
                cloudShape(canvas, u, -1.4f, gray, grayEdge);
                cloudShape(canvas, u, 2.2f, white, whiteEdge);
                break;
            case 3:
                cloudShape(canvas, u, 0.2f, gray, grayEdge);
                p.setColor(0xFF3D93D6);
                p.setStrokeWidth(Math.max(1.4f, 1.9f * u));
                canvas.drawLine(9f * u, 19.4f * u, 8f * u, 21.9f * u, p);
                canvas.drawLine(13f * u, 19.4f * u, 12f * u, 21.9f * u, p);
                canvas.drawLine(17f * u, 19.4f * u, 16f * u, 21.9f * u, p);
                break;
            case 4:
                cloudShape(canvas, u, 0.2f, white, whiteEdge);
                p.setColor(0xFF4E9FD8);
                p.setStrokeWidth(Math.max(1f, 1.3f * u));
                for (float fx : new float[]{8.6f, 12.6f, 16.6f}) {
                    for (int i = 0; i < 3; i++) {
                        double a = Math.PI / 3 * i;
                        canvas.drawLine((float) (fx - Math.cos(a) * 1.35) * u,
                                (float) (21 - Math.sin(a) * 1.35) * u,
                                (float) (fx + Math.cos(a) * 1.35) * u,
                                (float) (21 + Math.sin(a) * 1.35) * u, p);
                    }
                }
                break;
            case 5: {
                cloudShape(canvas, u, 0.2f, 0xFFC9DAEC, 0xFF8FADD0);
                Path bolt = new Path();
                bolt.moveTo(13.2f * u, 17.6f * u);
                bolt.lineTo(9.4f * u, 22.4f * u);
                bolt.lineTo(11.9f * u, 22.4f * u);
                bolt.lineTo(10.2f * u, 25.6f * u);
                bolt.lineTo(15.2f * u, 20.4f * u);
                bolt.lineTo(12.6f * u, 20.4f * u);
                bolt.close();
                fill.setColor(0xFFFFB300);
                canvas.drawPath(bolt, fill);
                break;
            }
            default:
                cloudShape(canvas, u, -1.2f, gray, grayEdge);
                p.setColor(0xFF9FB4C9);
                p.setStrokeWidth(Math.max(1.2f, 1.7f * u));
                canvas.drawLine(5.4f * u, 21f * u, 11f * u, 21f * u, p);
                canvas.drawLine(13.6f * u, 21f * u, 19.4f * u, 21f * u, p);
                canvas.drawLine(6.4f * u, 23.6f * u, 8.6f * u, 23.6f * u, p);
                break;
        }
    }

    /* ---------------- 单色线稿 ---------------- */

    private void drawMono(Canvas canvas, float u) {
        p.setColor(color);
        p.setStrokeWidth(1.6f * u);

        switch (type) {
            case 0: {
                if (night) {
                    Path m = new Path();
                    m.setFillType(Path.FillType.EVEN_ODD);
                    m.addCircle(12 * u, 12 * u, 5.2f * u, Path.Direction.CW);
                    m.addCircle(14.6f * u, 10.6f * u, 4.3f * u, Path.Direction.CW);
                    p.setStyle(Paint.Style.FILL);
                    canvas.drawPath(m, p);
                    p.setStyle(Paint.Style.STROKE);
                } else {
                    p.setStyle(Paint.Style.FILL);
                    canvas.drawCircle(12 * u, 12 * u, 4.6f * u, p);
                    p.setStyle(Paint.Style.STROKE);
                    for (int i = 0; i < 8; i++) {
                        double a = Math.PI / 4 * i;
                        float x1 = (float) (12 + Math.cos(a) * 7.4) * u;
                        float y1 = (float) (12 + Math.sin(a) * 7.4) * u;
                        float x2 = (float) (12 + Math.cos(a) * 9.6) * u;
                        float y2 = (float) (12 + Math.sin(a) * 9.6) * u;
                        canvas.drawLine(x1, y1, x2, y2, p);
                    }
                }
                break;
            }
            case 1: {
                if (night) {
                    Path m = new Path();
                    m.setFillType(Path.FillType.EVEN_ODD);
                    m.addCircle(16.2f * u, 8.4f * u, 3.9f * u, Path.Direction.CW);
                    m.addCircle(18.1f * u, 7.3f * u, 3.2f * u, Path.Direction.CW);
                    p.setStyle(Paint.Style.FILL);
                    canvas.drawPath(m, p);
                    p.setStyle(Paint.Style.STROKE);
                } else {
                    p.setStyle(Paint.Style.FILL);
                    canvas.drawCircle(16.2f * u, 8.4f * u, 3.5f * u, p);
                    p.setStyle(Paint.Style.STROKE);
                    for (int i = 0; i < 6; i++) {
                        double a = Math.PI / 3 * i - 0.4;
                        canvas.drawLine((float) (16.2 + Math.cos(a) * 5.2) * u, (float) (8.4 + Math.sin(a) * 5.2) * u,
                                (float) (16.2 + Math.cos(a) * 6.8) * u, (float) (8.4 + Math.sin(a) * 6.8) * u, p);
                    }
                }
                canvas.drawPath(cloud(u, 2.6f), p);
                break;
            }
            case 2: {
                canvas.drawPath(cloud(u, 1.4f), p);
                break;
            }
            case 3: {
                canvas.drawPath(cloud(u, 0.2f), p);
                canvas.drawLine(9f * u, 19.6f * u, 7.8f * u, 22.4f * u, p);
                canvas.drawLine(13f * u, 19.6f * u, 11.8f * u, 22.4f * u, p);
                canvas.drawLine(17f * u, 19.6f * u, 15.8f * u, 22.4f * u, p);
                break;
            }
            case 4: {
                canvas.drawPath(cloud(u, 0.2f), p);
                p.setStyle(Paint.Style.FILL);
                canvas.drawCircle(8.6f * u, 21f * u, 1.1f * u, p);
                canvas.drawCircle(12.6f * u, 21f * u, 1.1f * u, p);
                canvas.drawCircle(16.6f * u, 21f * u, 1.1f * u, p);
                p.setStyle(Paint.Style.STROKE);
                break;
            }
            case 5: {
                canvas.drawPath(cloud(u, 0.2f), p);
                Path bolt = new Path();
                bolt.moveTo(13.4f * u, 18.2f * u);
                bolt.lineTo(9.6f * u, 23.2f * u);
                bolt.lineTo(12.4f * u, 23.2f * u);
                bolt.lineTo(10.6f * u, 26f * u);
                canvas.drawPath(bolt, p);
                break;
            }
            default: {
                canvas.drawPath(cloud(u, -1.2f), p);
                canvas.drawLine(5.4f * u, 21f * u, 11f * u, 21f * u, p);
                canvas.drawLine(13.6f * u, 21f * u, 19.4f * u, 21f * u, p);
                canvas.drawLine(6.4f * u, 23.6f * u, 8.6f * u, 23.6f * u, p);
                break;
            }
        }
    }
}
