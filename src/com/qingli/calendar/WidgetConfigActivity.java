package com.qingli.calendar;

import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetManager;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/** 组件样式：背景颜色（黑 / 蓝 / 自定义）+ 透明度；添加组件时弹出，也可从「我的」进入 */
public class WidgetConfigActivity extends Activity {

    private static final int BLACK = 0xFF18222E;
    private static final int BLUE = 0xFF1E4F86;
    private static final int ACCENT = 0xFF3C7FD0;
    private static final int CUSTOM_DEFAULT = 0xFF3B5A78;

    private int widgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private Prefs prefs;
    private int alpha, color, origAlpha, origColor;

    private View blackIn, blueIn, customIn;
    private FrameLayout blackBox, blueBox, customBox;
    private TextView blackLb, blueLb, customLb;
    private TextView pct;
    private SeekBar bar;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        widgetId = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID);
        prefs = new Prefs(this);
        alpha = origAlpha = prefs.widgetAlpha();
        color = origColor = prefs.widgetBgColor();

        WindowManager.LayoutParams wlp = getWindow().getAttributes();
        wlp.dimAmount = 0.45f;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        setContentView(buildUi());
        syncUi();
    }

    private View buildUi() {
        FrameLayout root = new FrameLayout(this);
        root.setPadding(dp(20), dp(20), dp(20), dp(20));
        root.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cancel();
            }
        });

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFFFFFFFF);
        bg.setCornerRadius(dp(20));
        card.setBackground(bg);
        card.setPadding(dp(18), dp(8), dp(18), dp(18));
        card.setClickable(true);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.gravity = Gravity.CENTER;
        root.addView(card, clp);

        /* 标题栏：✕ ｜ 设置插件样式 ｜ ✓ */
        FrameLayout head = new FrameLayout(this);
        card.addView(head, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));

        TextView close = new TextView(this);
        close.setText("✕");
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        close.setTextColor(0xFF5B636D);
        close.setGravity(Gravity.CENTER);
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cancel();
            }
        });
        head.addView(close, new FrameLayout.LayoutParams(dp(44), dp(44),
                Gravity.START | Gravity.CENTER_VERTICAL));

        TextView title = new TextView(this);
        title.setText("设置插件样式");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        title.setTextColor(0xFF23282F);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setGravity(Gravity.CENTER);
        head.addView(title, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(44), Gravity.CENTER));

        TextView ok = new TextView(this);
        ok.setText("✓");
        ok.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
        ok.setTextColor(ACCENT);
        ok.setGravity(Gravity.CENTER);
        ok.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        ok.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
            }
        });
        head.addView(ok, new FrameLayout.LayoutParams(dp(44), dp(44),
                Gravity.END | Gravity.CENTER_VERTICAL));

        /* 三个色块：黑色透明 / 蓝色透明 / 自定义 */
        LinearLayout swatches = new LinearLayout(this);
        swatches.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(6);
        card.addView(swatches, slp);

        FrameLayout[] boxes = new FrameLayout[3];
        View[] ins = new View[3];
        TextView[] labels = new TextView[3];
        String[] names = {"黑色透明", "蓝色透明", "自定义"};
        int[] defs = {BLACK, BLUE, CUSTOM_DEFAULT};
        for (int i = 0; i < 3; i++) {
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.leftMargin = dp(8);
            swatches.addView(col, lp);

            FrameLayout box = new FrameLayout(this);
            box.setBackground(boxBg(false));
            col.addView(box, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(66)));

            View in = new View(this);
            FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            ilp.setMargins(dp(3), dp(3), dp(3), dp(3));
            box.addView(in, ilp);

            TextView lb = new TextView(this);
            lb.setText(names[i]);
            lb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            lb.setTextColor(0xFF6C7681);
            lb.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            llp.topMargin = dp(7);
            col.addView(lb, llp);

            boxes[i] = box;
            ins[i] = in;
            labels[i] = lb;
        }
        blackBox = boxes[0];
        blueBox = boxes[1];
        customBox = boxes[2];
        blackIn = ins[0];
        blueIn = ins[1];
        customIn = ins[2];
        blackLb = labels[0];
        blueLb = labels[1];
        customLb = labels[2];

        blackBox.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                apply(alpha, BLACK);
            }
        });
        blueBox.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                apply(alpha, BLUE);
            }
        });
        customBox.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickCustom(isPreset(color) ? CUSTOM_DEFAULT : color);
            }
        });

        /* 透明度 */
        bar = new SeekBar(this);
        bar.setMax(100);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = dp(12);
        card.addView(bar, blp);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) apply(progress, color);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        pct = new TextView(this);
        pct.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        pct.setTextColor(0xFF23282F);
        pct.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        pct.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.topMargin = dp(2);
        card.addView(pct, plp);

        TextView tip = new TextView(this);
        tip.setText("透明度 0% 时背景完全透明，只剩文字浮在壁纸上");
        tip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        tip.setTextColor(0xFF9AA3AD);
        tip.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = dp(8);
        card.addView(tip, tlp);

        return root;
    }

    private GradientDrawable boxBg(boolean selected) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFFF4F5F7);
        g.setCornerRadius(dp(10));
        if (selected) g.setStroke(dp(2), ACCENT);
        return g;
    }

    private boolean isPreset(int c) {
        return (c & 0xFFFFFF) == (BLACK & 0xFFFFFF) || (c & 0xFFFFFF) == (BLUE & 0xFFFFFF);
    }

    private void syncUi() {
        blackIn.setBackground(colorBg(BLACK));
        blueIn.setBackground(colorBg(BLUE));
        customIn.setBackground(colorBg(isPreset(color) ? CUSTOM_DEFAULT : color));

        boolean isBlack = (color & 0xFFFFFF) == (BLACK & 0xFFFFFF);
        boolean isBlue = (color & 0xFFFFFF) == (BLUE & 0xFFFFFF);
        blackBox.setBackground(boxBg(isBlack));
        blueBox.setBackground(boxBg(isBlue));
        customBox.setBackground(boxBg(!isBlack && !isBlue));

        blackLb.setTextColor(isBlack ? ACCENT : 0xFF6C7681);
        blueLb.setTextColor(isBlue ? ACCENT : 0xFF6C7681);
        customLb.setTextColor(!isBlack && !isBlue ? ACCENT : 0xFF6C7681);

        if (bar.getProgress() != alpha) bar.setProgress(alpha);
        pct.setText("透明度调整 " + alpha + "%");
    }

    /** 色块显示底色本身，透明度交给下面的滑块 */
    private GradientDrawable colorBg(int c) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF000000 | (c & 0xFFFFFF));
        g.setCornerRadius(dp(7));
        return g;
    }

    /** 立即生效：写偏好 + 刷组件 + 同步界面 */
    private void apply(int a, int c) {
        alpha = Math.max(0, Math.min(100, a));
        color = 0xFF000000 | (c & 0xFFFFFF);
        prefs.setWidgetAlpha(alpha);
        prefs.setWidgetBgColor(color);
        WidgetRenderer.updateAll(this);
        syncUi();
    }

    private void save() {
        apply(alpha, color);
        Intent out = new Intent();
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            out.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
        }
        setResult(RESULT_OK, out);
        finish();
    }

    private void cancel() {
        prefs.setWidgetAlpha(origAlpha);
        prefs.setWidgetBgColor(origColor);
        WidgetRenderer.updateAll(this);
        Intent out = new Intent();
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            out.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
        }
        setResult(RESULT_CANCELED, out);
        finish();
    }

    /* ---------------- 自定义颜色 ---------------- */

    private void pickCustom(int start) {
        float[] hsv = new float[3];
        Color.colorToHSV(start | 0xFF000000, hsv);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), dp(2));

        final View preview = new View(this);
        final GradientDrawable pvg = new GradientDrawable();
        pvg.setColor(start | 0xFF000000);
        pvg.setCornerRadius(dp(10));
        preview.setBackground(pvg);
        box.addView(preview, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46)));

        final float[] cur = {hsv[0], hsv[1], hsv[2]};
        final int[] picked = {start | 0xFF000000};

        final TextView hueV = label(box, "色相 " + Math.round(hsv[0]) + "°");
        final SeekBar hue = new SeekBar(this);
        GradientDrawable hueBg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF,
                        0xFF0000FF, 0xFFFF00FF, 0xFFFF0000});
        hueBg.setCornerRadius(dp(6));
        hue.setBackground(hueBg);
        hue.setMax(360);
        hue.setProgress(Math.round(hsv[0]));
        box.addView(hue);

        final TextView satV = label(box, "饱和度 " + Math.round(hsv[1] * 100) + "%");
        final SeekBar sat = new SeekBar(this);
        sat.setMax(100);
        sat.setProgress(Math.round(hsv[1] * 100));
        box.addView(sat);

        final TextView valV = label(box, "明度 " + Math.round(hsv[2] * 100) + "%");
        final SeekBar val = new SeekBar(this);
        val.setMax(100);
        val.setProgress(Math.max(1, Math.round(hsv[2] * 100)));
        box.addView(val);

        SeekBar.OnSeekBarChangeListener l = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
                cur[0] = hue.getProgress();
                cur[1] = sat.getProgress() / 100f;
                cur[2] = Math.max(0.08f, val.getProgress() / 100f);
                picked[0] = Color.HSVToColor(new float[]{cur[0], cur[1], cur[2]});
                pvg.setColor(picked[0]);
                preview.setBackground(pvg);
                hueV.setText("色相 " + Math.round(cur[0]) + "°");
                satV.setText("饱和度 " + Math.round(cur[1] * 100) + "%");
                valV.setText("明度 " + Math.round(cur[2] * 100) + "%");
                sat.setBackground(grad(new float[]{cur[0], 0, cur[2]},
                        new float[]{cur[0], 1, cur[2]}));
                val.setBackground(grad(new float[]{cur[0], cur[1], 0.06f},
                        new float[]{cur[0], cur[1], 1f}));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        };
        hue.setOnSeekBarChangeListener(l);
        sat.setOnSeekBarChangeListener(l);
        val.setOnSeekBarChangeListener(l);
        sat.setBackground(grad(new float[]{hsv[0], 0, hsv[2]},
                new float[]{hsv[0], 1, hsv[2]}));
        val.setBackground(grad(new float[]{hsv[0], hsv[1], 0.06f},
                new float[]{hsv[0], hsv[1], 1f}));

        AlertDialog dlg = new AlertDialog.Builder(this,
                android.R.style.Theme_Material_Light_Dialog_Alert)
                .setTitle("自定义背景色")
                .setView(box)
                .setNegativeButton("取消", null)
                .setPositiveButton("确定", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        apply(alpha, picked[0]);
                    }
                })
                .create();
        dlg.show();
        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ACCENT);
        dlg.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(0xFF6C7681);
    }

    private TextView label(LinearLayout parent, String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        t.setTextColor(0xFF6C7681);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        parent.addView(t, lp);
        return t;
    }

    private GradientDrawable grad(float[] a, float[] b) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.HSVToColor(a), Color.HSVToColor(b)});
        g.setCornerRadius(dp(6));
        return g;
    }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
