package com.qingli.calendar;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/** 桌面组件用到的位图绘制：天气图标、定位/日历小图标 */
final class WidgetArt {

    private WidgetArt() {
    }

    private static float dp(Context c, float v) {
        return v * c.getResources().getDisplayMetrics().density;
    }

    /* ---------------- 天气图标 ---------------- */

    private static Path cloud(float u, float dx, float dy) {
        Path p = new Path();
        float x = dx * u, y = dy * u;
        p.moveTo(6.5f * u + x, 16.6f * u + y);
        p.cubicTo(5.1f * u + x, 16.6f * u + y, 4.2f * u + x, 15.5f * u + y,
                4.6f * u + x, 14.3f * u + y);
        p.cubicTo(5.0f * u + x, 13.1f * u + y, 6.3f * u + x, 12.4f * u + y,
                7.5f * u + x, 12.7f * u + y);
        p.cubicTo(7.9f * u + x, 10.6f * u + y, 9.8f * u + x, 9.4f * u + y,
                11.8f * u + x, 9.8f * u + y);
        p.cubicTo(13.6f * u + x, 10.2f * u + y, 14.9f * u + x, 11.4f * u + y,
                15.0f * u + x, 12.8f * u + y);
        p.cubicTo(16.9f * u + x, 12.6f * u + y, 18.4f * u + x, 13.9f * u + y,
                18.4f * u + x, 15.4f * u + y);
        p.cubicTo(18.4f * u + x, 16.2f * u + y, 18.0f * u + x, 16.6f * u + y,
                17.2f * u + x, 16.6f * u + y);
        p.close();
        return p;
    }

    /** 0 晴 1 多云 2 阴 3 雨 4 雪 5 雷 6 雾 */
    static Bitmap weather(Context c, int type, int size) {
        return weather(c, type, size, false);
    }

    static Bitmap weather(Context c, int type, int size, boolean night) {
        Bitmap bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bm);
        float u = size / 24f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);

        int back = 0xFFBFD4EA;
        int front = 0xFFEFF6FE;

        switch (type) {
            case 0: {
                if (night) {
                    drawMoon(cv, p, u, 12f, 12f, 5.4f, 0xFFF3C467);
                } else {
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(0xFFF3C467);
                    cv.drawCircle(12 * u, 12 * u, 5.1f * u, p);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(1.9f * u);
                    for (int i = 0; i < 8; i++) {
                        double a = Math.PI / 4 * i;
                        float x1 = (float) (12 + Math.cos(a) * 7.6) * u;
                        float y1 = (float) (12 + Math.sin(a) * 7.6) * u;
                        float x2 = (float) (12 + Math.cos(a) * 9.8) * u;
                        float y2 = (float) (12 + Math.sin(a) * 9.8) * u;
                        cv.drawLine(x1, y1, x2, y2, p);
                    }
                }
                break;
            }
            case 1: {
                if (night) {
                    drawMoon(cv, p, u, 16.0f, 8.2f, 4.0f, 0xFFF3C467);
                } else {
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(0xFFF3C467);
                    cv.drawCircle(16.0f * u, 8.2f * u, 3.7f * u, p);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(1.4f * u);
                    for (int i = 0; i < 6; i++) {
                        double a = Math.PI / 3 * i - 0.3;
                        cv.drawLine((float) (16.0 + Math.cos(a) * 5.4) * u,
                                (float) (8.2 + Math.sin(a) * 5.4) * u,
                                (float) (16.0 + Math.cos(a) * 7.0) * u,
                                (float) (8.2 + Math.sin(a) * 7.0) * u, p);
                    }
                }
                p.setStyle(Paint.Style.FILL);
                p.setColor(back);
                cv.drawPath(cloud(u, 2.0f, 1.0f), p);
                p.setColor(front);
                cv.drawPath(cloud(u, 0, 2.4f), p);
                break;
            }
            case 2: {
                p.setStyle(Paint.Style.FILL);
                p.setColor(back);
                cv.drawPath(cloud(u, 1.8f, 0.8f), p);
                p.setColor(front);
                cv.drawPath(cloud(u, 0, 2.0f), p);
                break;
            }
            case 3: {
                p.setStyle(Paint.Style.FILL);
                p.setColor(back);
                cv.drawPath(cloud(u, 1.6f, 0.2f), p);
                p.setColor(front);
                cv.drawPath(cloud(u, 0, 1.2f), p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.9f * u);
                p.setColor(0xFFA8C6E6);
                cv.drawLine(9.2f * u, 18.6f * u, 7.9f * u, 21.6f * u, p);
                cv.drawLine(13.2f * u, 18.6f * u, 11.9f * u, 21.6f * u, p);
                cv.drawLine(17.2f * u, 18.6f * u, 15.9f * u, 21.6f * u, p);
                break;
            }
            case 4: {
                p.setStyle(Paint.Style.FILL);
                p.setColor(back);
                cv.drawPath(cloud(u, 1.6f, 0.2f), p);
                p.setColor(front);
                cv.drawPath(cloud(u, 0, 1.2f), p);
                p.setColor(0xFFFFFFFF);
                cv.drawCircle(8.8f * u, 20.2f * u, 1.5f * u, p);
                cv.drawCircle(13f * u, 20.2f * u, 1.5f * u, p);
                cv.drawCircle(17.2f * u, 20.2f * u, 1.5f * u, p);
                break;
            }
            case 5: {
                p.setStyle(Paint.Style.FILL);
                p.setColor(back);
                cv.drawPath(cloud(u, 1.6f, 0.2f), p);
                p.setColor(front);
                cv.drawPath(cloud(u, 0, 1.2f), p);
                Path bolt = new Path();
                bolt.moveTo(13.2f * u, 17.6f * u);
                bolt.lineTo(10.2f * u, 22.2f * u);
                bolt.lineTo(12.6f * u, 22.2f * u);
                bolt.lineTo(11.2f * u, 25f * u);
                bolt.lineTo(14.8f * u, 20.8f * u);
                bolt.lineTo(12.4f * u, 20.8f * u);
                bolt.close();
                p.setColor(0xFFF0C05A);
                cv.drawPath(bolt, p);
                break;
            }
            default: {
                p.setStyle(Paint.Style.FILL);
                p.setColor(back);
                cv.drawPath(cloud(u, 1.6f, 0f), p);
                p.setColor(front);
                cv.drawPath(cloud(u, 0, 1.0f), p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.7f * u);
                p.setColor(0xFFBFD4EA);
                cv.drawLine(7.6f * u, 20.4f * u, 16.4f * u, 20.4f * u, p);
                cv.drawLine(9.6f * u, 22.6f * u, 18.4f * u, 22.6f * u, p);
                break;
            }
        }
        return bm;
    }

    private static void drawMoon(Canvas cv, Paint p, float u, float cx, float cy, float r, int color) {
        Path m = new Path();
        m.setFillType(Path.FillType.EVEN_ODD);
        m.addCircle(cx * u, cy * u, r * u, Path.Direction.CW);
        m.addCircle((cx + r * 0.46f) * u, (cy - r * 0.22f) * u, r * 0.82f * u, Path.Direction.CW);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        cv.drawPath(m, p);
        p.setColor(0xFFFFE08A);
        cv.drawCircle((cx + r * 1.10f) * u, (cy - r * 0.78f) * u, Math.max(0.55f, r * 0.15f) * u, p);
        cv.drawCircle((cx + r * 1.26f) * u, (cy + r * 0.48f) * u, Math.max(0.42f, r * 0.11f) * u, p);
    }

    /* ---------------- 背景板 ---------------- */

    /** 圆角矩形背景板：颜色带 alpha，尺寸按组件实际像素来画，圆角不会变形 */
    static Bitmap panel(Context c, int w, int h, float radiusDp, int color) {
        int width = Math.max(1, w), height = Math.max(1, h);
        Bitmap bm = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bm);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        cv.drawRoundRect(new RectF(0, 0, width, height), dp(c, radiusDp), dp(c, radiusDp), p);
        return bm;
    }

    /* ---------------- 小图标 ---------------- */

    /** 定位针（描边挖空） */
    static Bitmap pin(Context c, int size, int color) {
        Bitmap bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bm);
        float u = size / 24f;
        Path p = new Path();
        p.setFillType(Path.FillType.EVEN_ODD);
        p.moveTo(12 * u, 2.4f * u);
        p.cubicTo(8.2f * u, 2.4f * u, 5.2f * u, 5.4f * u, 5.2f * u, 9.2f * u);
        p.cubicTo(5.2f * u, 13.8f * u, 9.6f * u, 19.6f * u, 11.2f * u, 21.5f * u);
        p.cubicTo(11.6f * u, 22f * u, 12.4f * u, 22f * u, 12.8f * u, 21.5f * u);
        p.cubicTo(14.4f * u, 19.6f * u, 18.8f * u, 13.8f * u, 18.8f * u, 9.2f * u);
        p.cubicTo(18.8f * u, 5.4f * u, 15.8f * u, 2.4f * u, 12 * u, 2.4f * u);
        p.close();
        p.addCircle(12 * u, 9.2f * u, 3.0f * u, Path.Direction.CW);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(color);
        cv.drawPath(p, paint);
        return bm;
    }

    /** 日历小图标：外框 + 两个挂钩 + 顶部横线 */
    static Bitmap calendar(Context c, int size, int color) {
        Bitmap bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bm);
        float u = size / 24f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.9f * u);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(color);
        RectF rf = new RectF(3.6f * u, 5.4f * u, 20.4f * u, 21f * u);
        cv.drawRoundRect(rf, 2.6f * u, 2.6f * u, p);
        cv.drawLine(8.4f * u, 3.2f * u, 8.4f * u, 7.4f * u, p);
        cv.drawLine(15.6f * u, 3.2f * u, 15.6f * u, 7.4f * u, p);
        p.setStrokeWidth(1.6f * u);
        cv.drawLine(3.6f * u, 10.4f * u, 20.4f * u, 10.4f * u, p);
        p.setStrokeWidth(1.8f * u);
        cv.drawLine(8.4f * u, 15.4f * u, 8.4f * u, 17.8f * u, p);
        cv.drawLine(12f * u, 15.4f * u, 12f * u, 17.8f * u, p);
        return bm;
    }

    /** 右上角圆钮：白色圆 + 一条灰横线 */
    static Bitmap button(Context c, int size) {
        Bitmap bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bm);
        float u = size / 24f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.argb(236, 255, 255, 255));
        cv.drawCircle(12 * u, 12 * u, 11f * u, p);
        p.setColor(0xFF8A929C);
        p.setStrokeWidth(1.9f * u);
        p.setStrokeCap(Paint.Cap.ROUND);
        cv.drawLine(7.2f * u, 12 * u, 16.8f * u, 12 * u, p);
        return bm;
    }
}
