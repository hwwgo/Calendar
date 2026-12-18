package com.qingli.calendar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** UI 基础工具：颜色、尺寸、圆角背景、字体、线性图标。 */
public final class Ui {

    public static final int BLUE = 0xFF4A9BF5;
    public static final int BLUE_DEEP = 0xFF2E86F0;
    public static final int TOPBAR = 0xFF57A9F7;
    public static final int TXT = 0xFF2B3038;
    public static final int TXT_SUB = 0xFF7C8590;
    public static final int GREY = 0xFF9CA4AD;
    public static final int GREY_LIGHT = 0xFFC7CCD3;
    public static final int CREAM = 0xFFFCF6E9;
    public static final int CARD_BLUE = 0xFFEDF3FA;
    /** 天气表格里当前小时 / 今天的贯穿高亮底色 */
    public static final int CARD_HL = 0xFFF1F7FD;
    public static final int RED = 0xFFE8615A;
    public static final int GREEN = 0xFF3AA77A;

    private Ui() {
    }

    public static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics());
    }

    public static GradientDrawable round(int color, float radiusDp, Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static GradientDrawable round(int color, float radiusDp, float strokeDp, int strokeColor, Context c) {
        GradientDrawable d = round(color, radiusDp, c);
        d.setStroke(Math.max(1, dp(c, strokeDp)), strokeColor);
        return d;
    }

    public static GradientDrawable circle(int color, Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        return d;
    }

    public static TextView tv(Context c, String text, float sizeSp, int color) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(sizeSp);
        t.setTextColor(color);
        t.setIncludeFontPadding(false);
        return t;
    }

    /** 文字先描边再填充，等效「加粗」，不依赖系统是否装了中文粗体 */
    public static class BoldText extends TextView {
        private final float stroke;

        public BoldText(Context c, float strokeDp) {
            super(c);
            stroke = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, strokeDp,
                    c.getResources().getDisplayMetrics());
        }

        @Override
        protected void onDraw(Canvas canvas) {
            android.text.TextPaint tp = getPaint();
            tp.setStyle(Paint.Style.STROKE);
            tp.setStrokeWidth(stroke);
            tp.setStrokeJoin(Paint.Join.ROUND);
            super.onDraw(canvas);
            tp.setStyle(Paint.Style.FILL);
            super.onDraw(canvas);
        }
    }

    public static TextView medium(Context c, String text, float sizeSp, int color) {
        TextView t = tv(c, text, sizeSp, color);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams lp(int w, int h, float weight) {
        return new LinearLayout.LayoutParams(w, h, weight);
    }

    public static void margin(View v, int l, int t, int r, int b) {
        ViewGroup.LayoutParams p = v.getLayoutParams();
        if (p instanceof ViewGroup.MarginLayoutParams) {
            ((ViewGroup.MarginLayoutParams) p).setMargins(l, t, r, b);
        }
    }

    /** 线性图标 */
    public static class Icon extends View {
        public static final int CALENDAR = 0;
        public static final int ALMANAC = 1;
        public static final int WEATHER = 2;
        public static final int PROFILE = 3;
        public static final int PLUS = 4;
        public static final int CHEVRON_RIGHT = 5;
        public static final int CHEVRON_DOWN = 6;
        public static final int TODAY = 7;
        public static final int BELL = 8;
        public static final int LOCATION = 9;

        private final int type;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int color = 0xFF2B3038;
        private float stroke = 1.7f;
        private int sizeDp = 22;

        public Icon(Context c, int type) {
            super(c);
            this.type = type;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }

        public void setColor(int color) {
            this.color = color;
            invalidate();
        }

        public void setStroke(float dpVal) {
            this.stroke = dpVal;
            invalidate();
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            int px = dp(getContext(), sizeDp);
            setMeasuredDimension(resolveSize(px, widthSpec), resolveSize(px, heightSpec));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float s = Math.min(getWidth(), getHeight());
            float u = s / 24f;
            canvas.save();
            float dx = (getWidth() - s) / 2f;
            float dy = (getHeight() - s) / 2f;
            canvas.translate(dx, dy);
            paint.setColor(color);
            paint.setStrokeWidth(stroke * u);
            RectF r = new RectF();
            Path p = new Path();
            switch (type) {
                case CALENDAR:
                    r.set(3 * u, 5.5f * u, 21 * u, 21 * u);
                    canvas.drawRoundRect(r, 3.2f * u, 3.2f * u, paint);
                    canvas.drawLine(8 * u, 3.2f * u, 8 * u, 6.5f * u, paint);
                    canvas.drawLine(16 * u, 3.2f * u, 16 * u, 6.5f * u, paint);
                    canvas.drawLine(3.6f * u, 9.8f * u, 20.4f * u, 9.8f * u, paint);
                    paint.setStyle(Paint.Style.FILL);
                    canvas.drawCircle(8f * u, 13.6f * u, 1.15f * u, paint);
                    canvas.drawCircle(12f * u, 13.6f * u, 1.15f * u, paint);
                    canvas.drawCircle(16f * u, 13.6f * u, 1.15f * u, paint);
                    canvas.drawCircle(8f * u, 17.4f * u, 1.15f * u, paint);
                    canvas.drawCircle(12f * u, 17.4f * u, 1.15f * u, paint);
                    paint.setStyle(Paint.Style.STROKE);
                    break;
                case ALMANAC:
                    r.set(4.5f * u, 3.5f * u, 20 * u, 20.5f * u);
                    canvas.drawRoundRect(r, 2.4f * u, 2.4f * u, paint);
                    canvas.drawLine(8.6f * u, 3.8f * u, 8.6f * u, 20.2f * u, paint);
                    canvas.drawLine(11.4f * u, 8.6f * u, 17.2f * u, 8.6f * u, paint);
                    canvas.drawLine(11.4f * u, 12f * u, 17.2f * u, 12f * u, paint);
                    canvas.drawLine(11.4f * u, 15.4f * u, 15f * u, 15.4f * u, paint);
                    canvas.drawLine(6.4f * u, 7f * u, 6.4f * u, 16f * u, paint);
                    break;
                case WEATHER:
                    canvas.drawCircle(15.4f * u, 8.6f * u, 3.4f * u, paint);
                    canvas.drawLine(15.4f * u, 2.6f * u, 15.4f * u, 4f * u, paint);
                    canvas.drawLine(21f * u, 8.6f * u, 22.2f * u, 8.6f * u, paint);
                    p.reset();
                    p.moveTo(4.2f * u, 17.6f * u);
                    p.cubicTo(3.2f * u, 17.6f * u, 2.6f * u, 16.8f * u, 2.9f * u, 15.9f * u);
                    p.cubicTo(3.2f * u, 14.9f * u, 4.2f * u, 14.4f * u, 5.1f * u, 14.6f * u);
                    p.cubicTo(5.4f * u, 12.2f * u, 8f * u, 10.8f * u, 10.2f * u, 12f * u);
                    p.cubicTo(12.2f * u, 13f * u, 12.6f * u, 14.2f * u, 12.6f * u, 14.6f * u);
                    p.cubicTo(15.4f * u, 14.2f * u, 17.4f * u, 15.8f * u, 17.4f * u, 17.6f * u);
                    p.lineTo(4.2f * u, 17.6f * u);
                    canvas.drawPath(p, paint);
                    break;
                case PROFILE:
                    canvas.drawCircle(12 * u, 8.8f * u, 3.7f * u, paint);
                    p.reset();
                    p.moveTo(4.6f * u, 20.6f * u);
                    p.cubicTo(4.6f * u, 16.4f * u, 8f * u, 14.4f * u, 12 * u, 14.4f * u);
                    p.cubicTo(16f * u, 14.4f * u, 19.4f * u, 16.4f * u, 19.4f * u, 20.6f * u);
                    canvas.drawPath(p, paint);
                    break;
                case PLUS:
                    canvas.drawLine(12 * u, 4.6f * u, 12 * u, 19.4f * u, paint);
                    canvas.drawLine(4.6f * u, 12 * u, 19.4f * u, 12 * u, paint);
                    break;
                case CHEVRON_RIGHT:
                    p.reset();
                    p.moveTo(9.5f * u, 5.5f * u);
                    p.lineTo(16f * u, 12 * u);
                    p.lineTo(9.5f * u, 18.5f * u);
                    canvas.drawPath(p, paint);
                    break;
                case CHEVRON_DOWN:
                    p.reset();
                    p.moveTo(6.5f * u, 9.5f * u);
                    p.lineTo(12 * u, 15f * u);
                    p.lineTo(17.5f * u, 9.5f * u);
                    canvas.drawPath(p, paint);
                    break;
                case TODAY:
                    canvas.drawCircle(12 * u, 12 * u, 8.4f * u, paint);
                    canvas.drawCircle(12 * u, 12 * u, 2.2f * u, paint);
                    canvas.drawLine(12 * u, 3.6f * u, 12 * u, 1.8f * u, paint);
                    canvas.drawLine(12 * u, 22.2f * u, 12 * u, 20.4f * u, paint);
                    break;
                case BELL:
                    p.reset();
                    p.moveTo(5.6f * u, 17.4f * u);
                    p.cubicTo(7f * u, 15.8f * u, 7.2f * u, 13.6f * u, 7.2f * u, 11.4f * u);
                    p.cubicTo(7.2f * u, 8.6f * u, 9.4f * u, 6.2f * u, 12 * u, 6.2f * u);
                    p.cubicTo(14.6f * u, 6.2f * u, 16.8f * u, 8.6f * u, 16.8f * u, 11.4f * u);
                    p.cubicTo(16.8f * u, 13.6f * u, 17f * u, 15.8f * u, 18.4f * u, 17.4f * u);
                    p.lineTo(5.6f * u, 17.4f * u);
                    canvas.drawPath(p, paint);
                    canvas.drawLine(10.4f * u, 20f * u, 13.6f * u, 20f * u, paint);
                    break;
                case LOCATION:
                    p.reset();
                    p.moveTo(12 * u, 21 * u);
                    p.cubicTo(12 * u, 21 * u, 5.4f * u, 14.6f * u, 5.4f * u, 10.4f * u);
                    p.cubicTo(5.4f * u, 6.8f * u, 8.4f * u, 3.6f * u, 12 * u, 3.6f * u);
                    p.cubicTo(15.6f * u, 3.6f * u, 18.6f * u, 6.8f * u, 18.6f * u, 10.4f * u);
                    p.cubicTo(18.6f * u, 14.6f * u, 12 * u, 21 * u, 12 * u, 21 * u);
                    p.close();
                    canvas.drawPath(p, paint);
                    canvas.drawCircle(12 * u, 10.4f * u, 2.2f * u, paint);
                    break;
                default:
                    break;
            }
            canvas.restore();
        }
    }

    /** 带最大高度的滚动容器 */
    public static class MaxScrollView extends ScrollView {
        private int maxHeightPx = 0;

        public MaxScrollView(Context c) {
            super(c);
        }

        public void setMaxHeightDp(int dpVal) {
            maxHeightPx = dp(getContext(), dpVal);
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            super.onMeasure(widthSpec, heightSpec);
            if (maxHeightPx > 0 && getMeasuredHeight() > maxHeightPx) {
                setMeasuredDimension(getMeasuredWidth(), maxHeightPx);
            }
        }
    }

    /** 简易流式布局，用于标签自动换行 */
    public static class FlowLayout extends ViewGroup {
        private final int gapPx;

        public FlowLayout(Context c, int gapDp) {
            super(c);
            gapPx = dp(c, gapDp);
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            int width = MeasureSpec.getSize(widthSpec);
            int pl = getPaddingLeft(), pr = getPaddingRight();
            int avail = width - pl - pr;
            int lineW = 0, lineH = 0, totalH = getPaddingTop() + getPaddingBottom();
            for (int i = 0; i < getChildCount(); i++) {
                View child = getChildAt(i);
                if (child.getVisibility() == GONE) continue;
                measureChild(child, widthSpec, heightSpec);
                int w = child.getMeasuredWidth();
                int h = child.getMeasuredHeight();
                if (lineW + w > avail && lineW > 0) {
                    totalH += lineH + gapPx;
                    lineW = 0;
                    lineH = 0;
                }
                lineW += w + gapPx;
                lineH = Math.max(lineH, h);
            }
            totalH += lineH;
            setMeasuredDimension(width, resolveSize(totalH, heightSpec));
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            int width = getWidth();
            int pl = getPaddingLeft();
            int avail = width - pl - getPaddingRight();
            int x = 0, y = getPaddingTop(), lineH = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View child = getChildAt(i);
                if (child.getVisibility() == GONE) continue;
                int w = child.getMeasuredWidth();
                int h = child.getMeasuredHeight();
                if (x + w > avail && x > 0) {
                    y += lineH + gapPx;
                    x = 0;
                    lineH = 0;
                }
                child.layout(pl + x, y, pl + x + w, y + h);
                x += w + gapPx;
                lineH = Math.max(lineH, h);
            }
        }
    }

    public static int blend(int c1, int c2, float f) {
        return Color.rgb((int) (Color.red(c1) * (1 - f) + Color.red(c2) * f),
                (int) (Color.green(c1) * (1 - f) + Color.green(c2) * f),
                (int) (Color.blue(c1) * (1 - f) + Color.blue(c2) * f));
    }
}
