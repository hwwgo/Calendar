package com.qingli.calendar;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.RelativeSizeSpan;
import android.content.Context;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 天气页：借鉴「小云天气」的天空蓝头图 + 白卡片布局 */
public final class PageWeather {

    /** 头图蓝色与日历顶栏统一，保持全应用颜色风格一致 */
    private static final int HERO = Ui.TOPBAR;
    private static final int PAGE_BG = 0xFFF2F3F5;
    private static final int TXT_DARK = 0xFF2C3137;
    private static final int TXT_MID = 0xFF60676F;
    private static final int TXT_LIGHT = 0xFF8D949C;
    private static final int ACCENT = 0xFF4A9BF5;
    private static final int BADGE_GREEN = 0xFF6FD1A1;
    private static final int BADGE_BLUE = 0xFF82B7F2;

    private PageWeather() {
    }

    public static LinearLayout build(final MainActivity a) {
        FrameLayout frame = new FrameLayout(a);
        frame.setBackgroundColor(PAGE_BG);

        /* 下拉露出的顶部区域用头图同款蓝，和头图顶部无缝衔接，不再有白/灰断层 */
        View headFill = new View(a);
        headFill.setBackgroundColor(HERO);
        frame.addView(headFill, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 220), Gravity.TOP));

        PullScroll s = new PullScroll(a);
        s.setTag("weatherScroll");
        s.setVerticalScrollBarEnabled(false);
        s.setBackgroundColor(0x00000000);
        LinearLayout c = Ui.column(a);
        c.setPadding(0, 0, 0, Ui.dp(a, 20));
        s.addView(c, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        frame.addView(s, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        /* 下雨时的整页雨丝动画（不拦截触摸，位于下拉提示之下） */
        RainOverlay rainFx = new RainOverlay(a);
        rainFx.setTag("rainOverlay");
        frame.addView(rainFx, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        /* 下拉提示：无背景，直接浮在头图蓝上；文字白色，加载时左侧轮流出现小天气图标 */
        LinearLayout tipRow = Ui.row(a);
        tipRow.setGravity(Gravity.CENTER);
        FrameLayout iconBox = new FrameLayout(a);
        iconBox.setVisibility(View.GONE);
        LinearLayout.LayoutParams ibp = new LinearLayout.LayoutParams(
                Ui.dp(a, 22), Ui.dp(a, 22));
        ibp.rightMargin = Ui.dp(a, 6);
        tipRow.addView(iconBox, ibp);
        TextView tip = Ui.tv(a, "下拉刷新", 16.5f, 0xFFFFFFFF);
        tip.setGravity(Gravity.CENTER);
        tip.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tip.setBackground(null);
        tipRow.addView(tip, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        tlp.topMargin = 0;
        frame.addView(tipRow, tlp);
        s.bindTip(tipRow, tip, iconBox);

        LinearLayout wrap = Ui.column(a);
        wrap.addView(frame, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return wrap;
    }

    /** 下拉刷新：只有从顶部真正向下拖才触发，轻点或横向滑动不会误触发 */
    static final class PullScroll extends ScrollView {
        private static final int[] LOAD_ICONS = {0, 1, 2, 3, 5};
        private final MainActivity act;
        private LinearLayout tipRow;
        private TextView tip;
        private FrameLayout tipIcon;
        private int loadIdx;
        private boolean cycling;
        private float downY;
        private float downX;
        private float pullPx;
        private boolean pulling;
        private boolean refreshing;
        private android.animation.ValueAnimator anim;

        /** 加载动画：几个小天气图标轮流出现 */
        private final Runnable loadTick = new Runnable() {
            @Override
            public void run() {
                if (!cycling || tipIcon == null) return;
                Context ctx = getContext();
                tipIcon.removeAllViews();
                WeatherIcon ic = new WeatherIcon(ctx, LOAD_ICONS[loadIdx % LOAD_ICONS.length]);
                loadIdx++;
                ic.setSizeDp(22);
                tipIcon.addView(ic, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                ic.setAlpha(0f);
                ic.setScaleX(0.55f);
                ic.setScaleY(0.55f);
                ic.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(220).start();
                postDelayed(this, 380);
            }
        };

        PullScroll(MainActivity a) {
            super(a);
            act = a;
            setOverScrollMode(OVER_SCROLL_NEVER);
        }

        void bindTip(LinearLayout row, TextView t, FrameLayout iconBox) {
            tipRow = row;
            tip = t;
            tipIcon = iconBox;
            tipRow.setTranslationY(-Ui.dp(getContext(), 40));
            tipRow.setAlpha(0f);
        }

        private void startLoadAnim() {
            stopLoadAnim();
            cycling = true;
            loadIdx = 0;
            if (tipIcon != null) tipIcon.setVisibility(View.VISIBLE);
            removeCallbacks(loadTick);
            loadTick.run();
        }

        private void stopLoadAnim() {
            cycling = false;
            removeCallbacks(loadTick);
        }

        private void hideLoadIcon() {
            if (tipIcon != null) {
                tipIcon.removeAllViews();
                tipIcon.setVisibility(View.GONE);
            }
        }

        private float threshold() {
            return Ui.dp(getContext(), 54);
        }

        /** 手指移动超过这个距离、且以竖直向下为主，才开始算「下拉」 */
        private float startSlop() {
            return Ui.dp(getContext(), 18);
        }

        private void resetDown(MotionEvent ev) {
            downY = ev.getY();
            downX = ev.getX();
            pulling = false;
            if (anim != null) anim.cancel();
        }

        private boolean startPullIfNeeded(MotionEvent ev) {
            if (pulling || refreshing || getScrollY() > 0) return pulling;
            float dy = ev.getY() - downY;
            float dx = ev.getX() - downX;
            if (dy > startSlop() && dy > Math.abs(dx) * 1.5f) {
                pulling = true;
                setPull(Math.min(Ui.dp(getContext(), 96),
                        Math.max(0f, (dy - startSlop()) * 0.5f)));
                return true;
            }
            return false;
        }

        @Override
        public boolean onInterceptTouchEvent(MotionEvent ev) {
            int action = ev.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                resetDown(ev);
            } else if (action == MotionEvent.ACTION_MOVE) {
                if (startPullIfNeeded(ev)) return true;
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                if (pulling) {
                    finishPull();
                    return true;
                }
            }
            boolean r = super.onInterceptTouchEvent(ev);
            return r || pulling;
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            int action = ev.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                resetDown(ev);
            } else if (action == MotionEvent.ACTION_MOVE) {
                if (!pulling && !refreshing && getScrollY() == 0) {
                    float dy = ev.getY() - downY;
                    float dx = ev.getX() - downX;
                    if (dy > startSlop() && dy > Math.abs(dx) * 1.5f) pulling = true;
                }
                if (pulling) {
                    float dy = Math.max(0f, ev.getY() - downY - startSlop());
                    setPull(Math.min(Ui.dp(getContext(), 96), dy * 0.5f));
                    return true;
                }
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                if (pulling) {
                    finishPull();
                    return true;
                }
                pulling = false;
            }
            return super.onTouchEvent(ev);
        }

        private void finishPull() {
            pulling = false;
            if (pullPx >= threshold()) startRefresh();
            else animateTo(0);
        }

        private void setPull(float p) {
            pullPx = p;
            if (getChildCount() == 0) return;
            getChildAt(0).setTranslationY(p);
            if (tipRow == null) return;
            /* 垂直居中在露出的顶部区域内（提示行高约 24dp） */
            tipRow.setTranslationY(p * 0.5f - Ui.dp(getContext(), 12));
            tipRow.setAlpha(Math.min(1f, p / threshold()));
            if (!refreshing && pulling && tip != null) {
                tip.setText(p >= threshold() ? "松开刷新" : "下拉刷新");
            }
            if (p <= 0.5f && !refreshing) {
                stopLoadAnim();
                hideLoadIcon();
                if (tip != null) tip.setText("下拉刷新");
            }
        }

        private void animateTo(final float target) {
            if (anim != null) anim.cancel();
            anim = android.animation.ValueAnimator.ofFloat(pullPx, target);
            anim.setDuration(180);
            anim.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(android.animation.ValueAnimator v) {
                    setPull((Float) v.getAnimatedValue());
                }
            });
            anim.start();
        }

        private void startRefresh() {
            if (refreshing) return;
            refreshing = true;
            if (tip != null) {
                tip.setText("正在加载中");
                tipRow.setAlpha(1f);
            }
            startLoadAnim();
            setPull(Math.max(pullPx, Ui.dp(getContext(), 46)));
            /* 上一次请求还没回来：等它，不要卡住转圈 */
            if (WeatherRepo.LOADING) {
                postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        refreshing = false;
                        stopLoadAnim();
                        animateTo(0);
                    }
                }, 900);
                return;
            }
            WeatherRepo.load(act, true, new WeatherRepo.Callback() {
                @Override
                public void onDone(boolean ok) {
                    if (act.isFinishing() || act.isDestroyed()) return;
                    stopLoadAnim();
                    hideLoadIcon();
                    if (tip != null) {
                        tip.setText(ok ? "刷新成功" : "刷新失败，请检查网络");
                        tipRow.setAlpha(1f);
                    }
                    act.refresh();
                    /* 结果提示多停留一会儿，方便看清成功还是失败 */
                    long hold = ok ? 1400 : 3000;
                    postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            refreshing = false;
                            stopLoadAnim();
                            animateTo(0);
                        }
                    }, hold);
                }
            });
        }
    }

    public static void render(final MainActivity a, LinearLayout page) {
        FrameLayout frame = (FrameLayout) page.getChildAt(0);
        ScrollView s = (ScrollView) frame.findViewWithTag("weatherScroll");
        LinearLayout c = (LinearLayout) s.getChildAt(0);
        c.removeAllViews();
        View rainView = frame.findViewWithTag("rainOverlay");
        RainOverlay rainFx = rainView instanceof RainOverlay ? (RainOverlay) rainView : null;

        if (!WeatherRepo.hasData()) {
            if (rainFx != null) rainFx.setRaining(false);
            renderEmpty(a, c);
            return;
        }
        if (rainFx != null) rainFx.setRaining(WeatherRepo.isRainingNow());

        WeatherRepo.Current cur = WeatherRepo.CURRENT;
        final List<WeatherRepo.Hour> hours = WeatherRepo.upcomingHours(24);
        final List<WeatherRepo.Day> days = WeatherRepo.DAYS;

        int todayIdx = -1;
        String todayKey = fmt(a.todayY, a.todayM, a.todayD);
        for (int i = 0; i < days.size(); i++) {
            if (todayKey.equals(days.get(i).date)) {
                todayIdx = i;
                break;
            }
        }
        if (todayIdx < 0) todayIdx = 0;
        WeatherRepo.Day today = todayIdx < days.size() ? days.get(todayIdx) : null;

        /* ==================== 蓝色头图 ==================== */
        LinearLayout hero = Ui.column(a);
        GradientDrawable heroBg = new GradientDrawable();
        heroBg.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
        /* 头图上半段到数据卡区域保持品牌蓝，渐变起点下移到 74% 左右，
           保证半透明数据卡里的白色文字清晰可读，再在底部柔和过渡到页面浅灰 */
        heroBg.setColors(new int[]{HERO, HERO, 0xFF6AB2F7, 0xFF7EBCF7, 0xFF98C8F6,
                        0xFFB0D3F6, 0xFFD9E7F5, PAGE_BG},
                new float[]{0f, 0.74f, 0.80f, 0.86f, 0.91f, 0.94f, 0.97f, 1f});
        hero.setBackground(heroBg);
        hero.setPadding(0, 0, 0, 0);
        c.addView(hero, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        if (cur != null) {
            /* 大天气图标 */
            WeatherIcon bigIcon = new WeatherIcon(a, WeatherRepo.iconType(cur.code));
            boolean curNight = cur.isDay == 0 || (cur.isDay < 0 && WeatherRepo.isNightNow());
            bigIcon.setNight(curNight);
            bigIcon.setSizeDp(104);
            LinearLayout.LayoutParams ilp = Ui.lp(Ui.dp(a, 104), Ui.dp(a, 104));
            ilp.gravity = Gravity.CENTER_HORIZONTAL;
            ilp.topMargin = Ui.dp(a, -12);
            hero.addView(bigIcon, ilp);

            /* 大温度 + 天气现象 */
            /* 大温度永远相对整行水平居中；天气描述贴在温度右侧，不影响温度位置 */
            FrameLayout tempRow = new FrameLayout(a);
            String deg = Math.round(cur.temp) + "°";
            SpannableStringBuilder tempSb = new SpannableStringBuilder(deg);
            tempSb.setSpan(new RelativeSizeSpan(0.42f), deg.length() - 1, deg.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            final GradientText temp = new GradientText(a, 0xFFFFFFFF, 0xFF67B8E3);
            temp.setText(tempSb);
            temp.setTextSize(108f);
            temp.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
            temp.setIncludeFontPadding(false);
            FrameLayout.LayoutParams tplp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tplp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            tempRow.addView(temp, tplp);
            final TextView desc = Ui.tv(a, WeatherRepo.desc(cur.code), 24f, 0xE6FFFFFF);
            FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dlp.gravity = Gravity.BOTTOM | Gravity.START;
            dlp.bottomMargin = Ui.dp(a, 14);
            tempRow.addView(desc, dlp);
            final int descGap = Ui.dp(a, 12);
            final int descEdge = Ui.dp(a, 4);
            temp.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
                @Override
                public void onLayoutChange(View v, int l, int t, int r, int b,
                                           int ol, int ot, int or, int ob) {
                    View parent = (View) temp.getParent();
                    if (parent == null) return;
                    int x = (parent.getWidth() - temp.getWidth()) / 2
                            + temp.getWidth() + descGap;
                    int maxX = parent.getWidth() - desc.getWidth() - descEdge;
                    desc.setTranslationX(Math.min(x, maxX));
                }
            });
            LinearLayout.LayoutParams trlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            trlp.topMargin = Ui.dp(a, -6);
            hero.addView(tempRow, trlp);

            /* 体感胶囊：微凉潮湿 */
            TextView pill = Ui.tv(a, comfortPill(cur), 13.5f, 0xF0FFFFFF);
            pill.setGravity(Gravity.CENTER);
            pill.setBackground(Ui.round(0x22FFFFFF, 17, 0.9f, 0x55FFFFFF, a));
            pill.setPadding(Ui.dp(a, 16), Ui.dp(a, 6), Ui.dp(a, 16), Ui.dp(a, 6));
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            plp.gravity = Gravity.CENTER_HORIZONTAL;
            plp.topMargin = Ui.dp(a, 4);
            hero.addView(pill, plp);

            /* 半透明数据卡：体感 / 风 / 湿度 / 降水 / 气压 + 建议 */
            LinearLayout statsCard = Ui.column(a);
            statsCard.setBackground(Ui.round(0x24FFFFFF, 14, 0.8f, 0x2EFFFFFF, a));
            statsCard.setPadding(Ui.dp(a, 6), Ui.dp(a, 10), Ui.dp(a, 6), Ui.dp(a, 9));
            LinearLayout.LayoutParams sclp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            sclp.leftMargin = Ui.dp(a, 12);
            sclp.rightMargin = Ui.dp(a, 12);
            sclp.topMargin = Ui.dp(a, 14);
            hero.addView(statsCard, sclp);

            LinearLayout stats = Ui.row(a);
            stats.setBaselineAligned(false);
            statsCard.addView(stats);
            String windLabel = cur.wind >= 1 && cur.windDir >= 0
                    ? WeatherRepo.windName(cur.windDir) + "风" : "风力";
            String windVal = WeatherRepo.windLevel(cur.wind);
            stats.addView(stat(a, "体感", Math.round(cur.feels) + "°", false), weight());
            stats.addView(stat(a, windLabel, windVal, false), weight());
            stats.addView(stat(a, "湿度", Math.round(cur.humidity) + "%", false), weight());
            stats.addView(stat(a, "降水", (today != null ? today.pop : 0) + "%", false), weight());
            stats.addView(stat(a, "气压",
                    cur.pressure > 0 ? Math.round(cur.pressure) + "hPa" : "--", true), weight());

            View div = new View(a);
            div.setBackgroundColor(0x2EFFFFFF);
            LinearLayout.LayoutParams divlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 0.8f));
            divlp.leftMargin = Ui.dp(a, 8);
            divlp.rightMargin = Ui.dp(a, 8);
            divlp.topMargin = Ui.dp(a, 7);
            divlp.bottomMargin = Ui.dp(a, 7);
            statsCard.addView(div, divlp);

            TextView tip = Ui.tv(a, advice(cur, today), 11.5f, 0xDEFFFFFF);
            tip.setSingleLine(true);
            tip.setEllipsize(TextUtils.TruncateAt.END);
            tip.setPadding(Ui.dp(a, 8), 0, Ui.dp(a, 8), 0);
            statsCard.addView(tip);
        }

        /* 三日切换小卡：昨 / 今 / 明 */
        List<Integer> tabIdxs = new ArrayList<>();
        if (todayIdx - 1 >= 0) tabIdxs.add(todayIdx - 1);
        tabIdxs.add(todayIdx);
        if (todayIdx + 1 < days.size()) tabIdxs.add(todayIdx + 1);
        LinearLayout tabs = Ui.row(a);
        tabs.setBaselineAligned(false);
        LinearLayout.LayoutParams tabsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tabsLp.leftMargin = Ui.dp(a, 8);
        tabsLp.rightMargin = Ui.dp(a, 8);
        tabsLp.topMargin = Ui.dp(a, 16);
        hero.addView(tabs, tabsLp);
        for (int k = 0; k < tabIdxs.size(); k++) {
            final int di = tabIdxs.get(k);
            WeatherRepo.Day d = days.get(di);
            boolean isToday = di == todayIdx;
            boolean isPast = di < todayIdx;
            FrameLayout cell = new FrameLayout(a);
            boolean first = k == 0, last = k == tabIdxs.size() - 1;
            /* 三个标签拼成一整条：外侧上角是半圆弧，今天白底并带圆角下沿，彼此之间不留缝 */
            float tl = first ? 14 : 0, tr = last ? 14 : 0;
            float bl = first ? 14 : (isToday ? 14 : 0);
            float br = last ? 14 : (isToday ? 14 : 0);
            cell.setBackground(roundCorners(isToday ? 0xFFFFFFFF : 0xFFE8EEF1,
                    tl, tr, br, bl, a));
            LinearLayout body = Ui.column(a);
            body.setGravity(Gravity.CENTER_HORIZONTAL);
            body.setPadding(Ui.dp(a, 4), Ui.dp(a, 20), Ui.dp(a, 4), Ui.dp(a, 9));
            TextView range = Ui.medium(a, Math.round(d.tmin) + "° ~ " + Math.round(d.tmax) + "°",
                    15f, TXT_DARK);
            range.setGravity(Gravity.CENTER);
            body.addView(range, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            String ds = WeatherRepo.desc(d.code);
            TextView ddesc = Ui.tv(a, ds, 13f,
                    isRain(d.code) ? ACCENT : (isToday ? TXT_DARK : TXT_MID));
            ddesc.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams ddlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            ddlp.topMargin = Ui.dp(a, 4);
            body.addView(ddesc, ddlp);
            cell.addView(body, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            String badge = isToday ? "今" : (isPast ? "昨" : "明");
            TextView b = Ui.medium(a, badge, 11f, 0xFFFFFFFF);
            b.setGravity(Gravity.CENTER);
            b.setPadding(Ui.dp(a, 7), Ui.dp(a, 2), Ui.dp(a, 7), Ui.dp(a, 2));
            int bc = isToday ? BADGE_GREEN : BADGE_BLUE;
            if (isToday) {
                b.setBackground(roundCorners(bc, 0, 4, 0, 10, a));
            } else if (first) {
                b.setBackground(roundCorners(bc, 14, 0, 10, 0, a));
            } else {
                b.setBackground(roundCorners(bc, 0, 14, 0, 10, a));
            }
            FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.gravity = (isToday ? Gravity.TOP | Gravity.END : Gravity.TOP | Gravity.START);
            cell.addView(b, blp);

            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tabs.addView(cell, clp);
        }

        /* ==================== 未来 2 小时降雨量白卡（有降雨时才显示） ==================== */
        float[] rain20 = WeatherRepo.next15Precip(9);
        if (rain20.length >= 2) {
            boolean hasPrecip = false;
            for (float v : rain20) if (v > 0.02f) hasPrecip = true;
            boolean rainyNow = cur != null && isRain(cur.code);
            if (hasPrecip || rainyNow) {
                LinearLayout rainCard = whiteCard(a);
                addCard(c, rainCard, 12, 3, 8);
                TextView rainTitle = Ui.medium(a,
                        rainTitle(rain20, cur != null ? cur.code : 0), 15f, TXT_DARK);
                rainTitle.setPadding(Ui.dp(a, 6), Ui.dp(a, 2), Ui.dp(a, 6), 0);
                rainCard.addView(rainTitle);
                RainChart chart = new RainChart(a);
                chart.setValues(rainLevels(rain20));
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 142));
                rlp.topMargin = Ui.dp(a, 6);
                rainCard.addView(chart, rlp);
            }
        }

        /* ==================== 逐小时白卡 ==================== */
        if (!hours.isEmpty()) {
            LinearLayout card = whiteCard(a);
            addCard(c, card, 12, 3, 8);
            card.addView(summaryPill(a, hourSummary(hours)));

            HorizontalScrollView hhs = new HorizontalScrollView(a);
            hhs.setHorizontalScrollBarEnabled(false);
            hhs.setClipToPadding(false);
            LinearLayout hcontent = Ui.column(a);
            final int cellW = 56;
            int totalW = hours.size() * cellW;
            hhs.addView(hcontent, new FrameLayout.LayoutParams(
                    Ui.dp(a, totalW), ViewGroup.LayoutParams.WRAP_CONTENT));

            LinearLayout.LayoutParams hslp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            hslp.topMargin = Ui.dp(a, 8);
            card.addView(hhs, hslp);

            SimpleDateFormat hourFmt = new SimpleDateFormat("yyyy-MM-dd'T'HH:00", Locale.US);
            hourFmt.setTimeZone(java.util.TimeZone.getTimeZone("Asia/Shanghai"));
            String nowKey = hourFmt.format(new Date());
            int nowIdx = -1;
            for (int i = 0; i < hours.size(); i++) {
                if (hours.get(i).time.equals(nowKey)) {
                    nowIdx = i;
                    break;
                }
            }

            LinearLayout topStrip = Ui.row(a);
            topStrip.setBaselineAligned(false);
            hcontent.addView(topStrip, new LinearLayout.LayoutParams(
                    Ui.dp(a, totalW), ViewGroup.LayoutParams.WRAP_CONTENT));

            for (int i = 0; i < hours.size(); i++) {
                WeatherRepo.Hour h = hours.get(i);
                boolean nowHour = i == nowIdx || (nowIdx < 0 && i == 0);
                String hh = h.time.length() >= 13 ? h.time.substring(11, 13) : "00";
                int hhInt = 0;
                try {
                    hhInt = Integer.parseInt(hh);
                } catch (Exception ignored) {
                }
                LinearLayout cell = Ui.column(a);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                if (nowHour) cell.setBackgroundColor(Ui.CARD_HL);
                cell.setPadding(Ui.dp(a, 1), Ui.dp(a, 6), Ui.dp(a, 1), Ui.dp(a, 2));

                TextView time = Ui.tv(a, nowHour ? "现在" : String.format(Locale.US, "%02d:00", hhInt),
                        12f, nowHour ? TXT_DARK : TXT_MID);
                if (nowHour) time.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                time.setGravity(Gravity.CENTER);
                cell.addView(time, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                WeatherIcon ic = new WeatherIcon(a, WeatherRepo.iconType(h.code));
                boolean hNight = h.isDay == 0;
                if (h.isDay < 0) hNight = hhInt < 6 || hhInt >= 18;
                ic.setNight(hNight);
                ic.setSizeDp(30);
                LinearLayout.LayoutParams ilp = Ui.lp(Ui.dp(a, 30), Ui.dp(a, 30));
                ilp.gravity = Gravity.CENTER_HORIZONTAL;
                ilp.topMargin = Ui.dp(a, 7);
                cell.addView(ic, ilp);

                TextView hd = Ui.tv(a, WeatherRepo.desc(h.code), 12.5f,
                        isRain(h.code) ? ACCENT : (nowHour ? TXT_DARK : TXT_MID));
                hd.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams hdlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                hdlp.topMargin = Ui.dp(a, 5);
                cell.addView(hd, hdlp);

                TextView tmp = Ui.medium(a, Math.round(h.temp) + "°", 13.5f, TXT_DARK);
                tmp.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams tlp2 = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                tlp2.topMargin = Ui.dp(a, 3);
                cell.addView(tmp, tlp2);

                topStrip.addView(cell, new LinearLayout.LayoutParams(
                        Ui.dp(a, cellW), ViewGroup.LayoutParams.WRAP_CONTENT));
            }

            HourCurve curve = new HourCurve(a);
            curve.setData(hours, cellW, 0, nowIdx < 0 ? 0 : nowIdx);
            LinearLayout.LayoutParams cvlp = new LinearLayout.LayoutParams(
                    Ui.dp(a, totalW), Ui.dp(a, 22));
            cvlp.topMargin = 0;
            hcontent.addView(curve, cvlp);

            LinearLayout windStrip = Ui.row(a);
            windStrip.setBaselineAligned(false);
            hcontent.addView(windStrip, new LinearLayout.LayoutParams(
                    Ui.dp(a, totalW), ViewGroup.LayoutParams.WRAP_CONTENT));
            for (int i = 0; i < hours.size(); i++) {
                WeatherRepo.Hour h = hours.get(i);
                boolean nowHour = i == nowIdx || (nowIdx < 0 && i == 0);
                LinearLayout cell = Ui.column(a);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                if (nowHour) cell.setBackgroundColor(Ui.CARD_HL);
                cell.setPadding(Ui.dp(a, 1), Ui.dp(a, 2), Ui.dp(a, 1), Ui.dp(a, 8));
                addWindCell(a, cell, h.wind, h.windDir);
                windStrip.addView(cell, new LinearLayout.LayoutParams(
                        Ui.dp(a, cellW), ViewGroup.LayoutParams.WRAP_CONTENT));
            }
        }

        /* ==================== 多日预报白卡 ==================== */
        LinearLayout card = whiteCard(a);
        addCard(c, card, 12, 2, 12);
        card.addView(summaryPill(a, daySummary(days, todayIdx)));

        int dayCellW = 56;
        /* 从昨天开始：昨天 1 天 + 今天 1 天 + 未来 15 天，共 17 列 */
        int startIdx = Math.max(0, todayIdx - 1);
        int dayCount = days.size() - startIdx;
        if (dayCount > 0) {
            HorizontalScrollView hs = new HorizontalScrollView(a);
            hs.setHorizontalScrollBarEnabled(false);
            hs.setClipToPadding(false);
            LinearLayout dayBox = Ui.column(a);
            int totalW = dayCount * dayCellW;
            hs.addView(dayBox, new FrameLayout.LayoutParams(
                    Ui.dp(a, totalW), ViewGroup.LayoutParams.WRAP_CONTENT));
            LinearLayout.LayoutParams hslp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            hslp.topMargin = Ui.dp(a, 10);
            card.addView(hs, hslp);

            LinearLayout topStrip = Ui.row(a);
            topStrip.setBaselineAligned(false);
            dayBox.addView(topStrip, new LinearLayout.LayoutParams(
                    Ui.dp(a, totalW), ViewGroup.LayoutParams.WRAP_CONTENT));
            for (int i = startIdx; i < days.size(); i++) {
                WeatherRepo.Day d = days.get(i);
                int[] ymd = parse(d.date);
                if (ymd == null) continue;
                boolean isToday = i == todayIdx;
                String name;
                if (isToday) name = "今天";
                else if (i == todayIdx + 1) name = "明天";
                else if (i == todayIdx - 1) name = "昨天";
                else name = Lunar.weekName(Lunar.dayOfWeek(ymd[0], ymd[1], ymd[2]));
                LinearLayout cell = Ui.column(a);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                if (isToday) cell.setBackgroundColor(Ui.CARD_HL);
                cell.setPadding(Ui.dp(a, 1), Ui.dp(a, 2), Ui.dp(a, 1), 0);
                TextView nm = Ui.tv(a, name, 13f, isToday ? TXT_DARK : 0xFF555C63);
                if (isToday) nm.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                nm.setGravity(Gravity.CENTER);
                cell.addView(nm, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                TextView md = Ui.tv(a, ymd[1] + "/" + ymd[2], 11f, TXT_LIGHT);
                md.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams mdlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                mdlp.topMargin = Ui.dp(a, 3);
                cell.addView(md, mdlp);
                TextView dd = Ui.tv(a, WeatherRepo.desc(d.code), 12.5f,
                        isRain(d.code) ? ACCENT : (isToday ? TXT_DARK : TXT_MID));
                dd.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams ddlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                ddlp.topMargin = Ui.dp(a, 4);
                cell.addView(dd, ddlp);
                WeatherIcon ic = new WeatherIcon(a, WeatherRepo.iconType(d.code));
                ic.setSizeDp(28);
                LinearLayout.LayoutParams ilp = Ui.lp(Ui.dp(a, 28), Ui.dp(a, 28));
                ilp.gravity = Gravity.CENTER_HORIZONTAL;
                ilp.topMargin = Ui.dp(a, 6);
                cell.addView(ic, ilp);
                topStrip.addView(cell, new LinearLayout.LayoutParams(
                        Ui.dp(a, dayCellW), ViewGroup.LayoutParams.WRAP_CONTENT));
            }

            if (dayCount >= 2) {
                DayCurve dc = new DayCurve(a);
                dc.setData(days, startIdx, dayCount, dayCellW, 0, todayIdx - startIdx);
                LinearLayout.LayoutParams dclp = new LinearLayout.LayoutParams(
                        Ui.dp(a, totalW), Ui.dp(a, 82));
                dclp.topMargin = 0;
                dayBox.addView(dc, dclp);
            }

            LinearLayout bottomStrip = Ui.row(a);
            bottomStrip.setBaselineAligned(false);
            dayBox.addView(bottomStrip, new LinearLayout.LayoutParams(
                    Ui.dp(a, totalW), ViewGroup.LayoutParams.WRAP_CONTENT));
            for (int i = startIdx; i < days.size(); i++) {
                WeatherRepo.Day d = days.get(i);
                boolean isToday = i == todayIdx;
                LinearLayout cell = Ui.column(a);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                if (isToday) cell.setBackgroundColor(Ui.CARD_HL);
                cell.setPadding(Ui.dp(a, 1), 0, Ui.dp(a, 1), Ui.dp(a, 4));
                WeatherIcon ic = new WeatherIcon(a, WeatherRepo.iconType(d.code));
                ic.setSizeDp(28);
                LinearLayout.LayoutParams biclp = Ui.lp(Ui.dp(a, 28), Ui.dp(a, 28));
                biclp.gravity = Gravity.CENTER_HORIZONTAL;
                cell.addView(ic, biclp);
                TextView dd = Ui.tv(a, WeatherRepo.desc(d.code), 12.5f,
                        isRain(d.code) ? ACCENT : TXT_DARK);
                dd.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams ddlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                ddlp.topMargin = Ui.dp(a, 6);
                cell.addView(dd, ddlp);
                double wind = d.wind >= 0 ? d.wind : (cur != null ? cur.wind : 0);
                double dir = d.wind >= 0 ? d.windDir : (cur != null ? cur.windDir : -1);
                LinearLayout windCell = Ui.column(a);
                windCell.setGravity(Gravity.CENTER_HORIZONTAL);
                LinearLayout.LayoutParams wclp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                wclp.topMargin = Ui.dp(a, 6);
                addWindCell(a, windCell, wind, dir);
                cell.addView(windCell, wclp);
                bottomStrip.addView(cell, new LinearLayout.LayoutParams(
                        Ui.dp(a, dayCellW), ViewGroup.LayoutParams.WRAP_CONTENT));
            }
        }

        String footText = "数据来源 Open-Meteo · 昨天、今天及未来 15 天";
        long updatedAt = new Prefs(a).weatherTime();
        if (updatedAt > 0) {
            footText += " · 更新于 "
                    + new SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(new Date(updatedAt));
        }
        TextView foot = Ui.tv(a, footText, 10.5f, TXT_LIGHT);
        foot.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams flp2 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flp2.topMargin = Ui.dp(a, 4);
        c.addView(foot, flp2);
    }

    /* ==================== 空状态 ==================== */

    private static void renderEmpty(final MainActivity a, LinearLayout c) {
        LinearLayout hero = Ui.column(a);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{HERO, 0xFFACD2F6});
        hero.setBackground(bg);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(Ui.dp(a, 16), Ui.dp(a, 46), Ui.dp(a, 16), Ui.dp(a, 60));
        c.addView(hero, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        WeatherIcon icon = new WeatherIcon(a, 1);
        icon.setSizeDp(96);
        hero.addView(icon, Ui.lp(Ui.dp(a, 96), Ui.dp(a, 96)));

        TextView t = Ui.tv(a, WeatherRepo.LOADING ? "正在获取天气…" : "暂无天气数据", 18, 0xFFFFFFFF);
        t.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(a, 18);
        hero.addView(t, tlp);

        TextView sub = Ui.tv(a, "天气需要联网获取，请检查网络连接", 12.5f, 0xD9FFFFFF);
        sub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(a, 8);
        hero.addView(sub, slp);

        TextView retry = Ui.medium(a, "重新获取", 14.5f, HERO);
        retry.setGravity(Gravity.CENTER);
        retry.setBackground(Ui.round(0xFFFFFFFF, 20, a));
        retry.setPadding(Ui.dp(a, 28), Ui.dp(a, 10), Ui.dp(a, 28), Ui.dp(a, 10));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Ui.dp(a, 22);
        retry.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                WeatherRepo.load(a, true, new WeatherRepo.Callback() {
                    @Override
                    public void onDone(boolean ok) {
                        a.refresh();
                    }
                });
            }
        });
        hero.addView(retry, rlp);
    }

    /* ==================== 文案 ==================== */

    private static String comfortPill(WeatherRepo.Current cur) {
        int feels = (int) Math.round(cur.feels);
        String c;
        if (feels <= 0) c = "严寒";
        else if (feels < 10) c = "寒冷";
        else if (feels < 18) c = "微凉";
        else if (feels < 26) c = "舒适";
        else if (feels < 32) c = "偏热";
        else c = "炎热";
        if (cur.humidity >= 75) c += "潮湿";
        else if (cur.humidity > 0 && cur.humidity <= 35) c += "干燥";
        else c += "清爽";
        return c;
    }

    private static String comfortWord(int feels) {
        if (feels <= 0) return "严寒";
        if (feels < 10) return "寒冷";
        if (feels < 18) return "微凉";
        if (feels < 26) return "舒适";
        if (feels < 32) return "偏热";
        return "炎热";
    }

    private static String advice(WeatherRepo.Current cur, WeatherRepo.Day today) {
        int feels = (int) Math.round(cur.feels);
        String dress;
        if (feels <= 0) dress = "羽绒服保暖";
        else if (feels < 10) dress = "厚外套加毛衣";
        else if (feels < 18) dress = "长袖打底，随身外套";
        else if (feels < 26) dress = "薄长袖或短袖";
        else dress = "短袖清凉，注意防晒";
        StringBuilder sb = new StringBuilder();
        if (cur.humidity >= 75) sb.append("潮湿，");
        else if (cur.humidity > 0 && cur.humidity <= 35) sb.append("干燥，");
        boolean rain = isRain(cur.code) || (today != null && today.pop >= 50);
        if (rain) sb.append("有雨，出门记得带伞");
        else sb.append("体感").append(comfortWord(feels)).append("，适宜出行");
        sb.append("    [穿衣] ").append(dress);
        return sb.toString();
    }

    private static String hourSummary(List<WeatherRepo.Hour> hours) {
        if (hours.isEmpty()) return "";
        WeatherRepo.Hour h0 = hours.get(0);
        String d0 = WeatherRepo.desc(h0.code);
        int change = -1;
        for (int i = 1; i < hours.size(); i++) {
            if (hours.get(i).code != h0.code) {
                change = i;
                break;
            }
        }
        double lo = h0.temp, hi = h0.temp;
        for (WeatherRepo.Hour h : hours) {
            lo = Math.min(lo, h.temp);
            hi = Math.max(hi, h.temp);
        }
        StringBuilder sb = new StringBuilder(d0);
        if (change > 0) {
            String d1 = WeatherRepo.desc(hours.get(change).code);
            int hh = 0;
            try {
                hh = Integer.parseInt(hours.get(change).time.substring(11, 13));
            } catch (Exception ignored) {
            }
            if (change <= 2) sb.append("，随后转").append(d1);
            else sb.append("，预计").append(hh).append("时前后转").append(d1);
        } else {
            sb.append("，未来几小时以").append(d0).append("为主");
        }
        sb.append("，气温 ").append(Math.round(lo)).append("° ~ ").append(Math.round(hi)).append("°");
        return sb.toString();
    }

    private static String daySummary(List<WeatherRepo.Day> days, int todayIdx) {
        StringBuilder sb = new StringBuilder();
        int i = todayIdx + 1;
        int found = 0;
        while (i < days.size() && found < 2) {
            WeatherRepo.Day d = days.get(i);
            if (isRain(d.code) || d.pop >= 50) {
                int start = i;
                while (i < days.size() && (isRain(days.get(i).code) || days.get(i).pop >= 50)) i++;
                int len = i - start;
                if (found > 0) sb.append("，");
                else sb.append("预报");
                if (start == todayIdx + 1) sb.append("明天");
                else {
                    int[] ymd = parse(days.get(start).date);
                    sb.append(ymd != null ? Lunar.weekName(Lunar.dayOfWeek(ymd[0], ymd[1], ymd[2])) : "");
                }
                sb.append("连续").append(len).append("天有雨");
                found++;
            } else {
                i++;
            }
        }
        if (found > 0) return sb.toString();
        if (todayIdx < days.size()) {
            WeatherRepo.Day d = days.get(todayIdx);
            int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
            for (int k = todayIdx; k < Math.min(days.size(), todayIdx + 7); k++) {
                lo = Math.min(lo, (int) Math.floor(days.get(k).tmin));
                hi = Math.max(hi, (int) Math.ceil(days.get(k).tmax));
            }
            return "未来几天以" + WeatherRepo.desc(d.code) + "为主，气温 "
                    + lo + "° ~ " + hi + "°";
        }
        return "暂无预报";
    }

    /** 竖向渐变文字：顶部亮白、底部融入天空蓝，跟参考图里的温度数字一致 */
    private static final class GradientText extends TextView {
        private final int topColor, bottomColor;

        GradientText(Context c, int topColor, int bottomColor) {
            super(c);
            this.topColor = topColor;
            this.bottomColor = bottomColor;
            /* 必须显式设成不透明的白色：否则系统默认文字颜色自带的半透明会乘到
               渐变上，让整个温度发灰、顶部变不成纯白 */
            setTextColor(0xFFFFFFFF);
            setAlpha(1f);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            Paint p = getPaint();
            int h = Math.max(1, getHeight());
            int mid = blend(topColor, bottomColor, 0.42f);
            /* 先把画笔颜色和透明度重置为不透明，再挂渐变着色器 */
            p.setColor(0xFFFFFFFF);
            p.setAlpha(255);
            p.setShader(new LinearGradient(0, 0, 0, h,
                    new int[]{topColor, topColor, mid, bottomColor},
                    new float[]{0f, 0.36f, 0.66f, 1f},
                    Shader.TileMode.CLAMP));
            super.onDraw(canvas);
        }

        private static int blend(int c1, int c2, float f) {
            int a = Math.round(((c1 >>> 24) & 0xFF) * (1 - f) + ((c2 >>> 24) & 0xFF) * f);
            int r = Math.round(((c1 >> 16) & 0xFF) * (1 - f) + ((c2 >> 16) & 0xFF) * f);
            int g = Math.round(((c1 >> 8) & 0xFF) * (1 - f) + ((c2 >> 8) & 0xFF) * f);
            int b = Math.round((c1 & 0xFF) * (1 - f) + (c2 & 0xFF) * f);
            return (a << 24) | (r << 16) | (g << 8) | b;
        }
    }

    /* ==================== 视图工具 ==================== */

    /** 15 分钟降水量（mm）换算成图表纵轴等级：小=1、中=2、大=3 */
    private static float[] rainLevels(float[] mm15) {
        float[] lv = new float[mm15.length];
        for (int i = 0; i < mm15.length; i++) {
            float mmh = mm15[i] * 4f;
            if (mmh <= 0f) {
                lv[i] = 0f;
            } else if (mmh <= 2.5f) {
                lv[i] = 0.55f + 0.45f * (mmh / 2.5f);          // 小
            } else if (mmh <= 8f) {
                lv[i] = 1f + (mmh - 2.5f) / 5.5f;              // 中
            } else {
                lv[i] = 2f + Math.min(1f, (mmh - 8f) / 8f);    // 大
            }
        }
        return lv;
    }

    /** 仿照参考图的提示语：根据未来 2 小时雨势描述变大 / 变停 / 开始下雨 */
    private static String rainTitle(float[] p, int curCode) {
        boolean nowRain = p[0] > 0.03f || isRain(curCode);
        if (nowRain) {
            int stop = -1;
            int maxI = -1;
            float maxV = 0f;
            for (int i = 1; i < p.length; i++) {
                if (p[i] > maxV) {
                    maxV = p[i];
                    maxI = i;
                }
                if (stop < 0 && p[i] <= 0.02f) stop = i;
            }
            if (stop > 0) return "现在有雨，预计约 " + rainWhen(stop * 15) + "后雨会停";
            if (maxI > 0 && maxV > Math.max(p[0] * 1.6f, p[0] + 0.12f))
                return "现在有雨，不过 " + rainWhen(maxI * 15) + "后雨会再次变大";
            if (maxI > 0 && maxV < p[0] * 0.55f)
                return "现在有雨，" + rainWhen(maxI * 15) + "后雨势逐渐减弱";
            return "现在有雨，未来 2 小时雨势较平稳";
        }
        for (int i = 0; i < p.length; i++) {
            if (p[i] > 0.03f) return "预计约 " + rainWhen(i * 15) + "后开始下雨";
        }
        return "未来 2 小时可能有降雨";
    }

    private static String rainWhen(int minutes) {
        if (minutes <= 0) return "现在";
        if (minutes < 60) return minutes + " 分钟";
        if (minutes % 60 == 0) return (minutes / 60) + " 小时";
        if (minutes % 30 == 0) return String.format(Locale.US, "%.1f 小时", minutes / 60f);
        return (minutes / 60) + " 小时 " + (minutes % 60) + " 分钟";
    }

    private static boolean isRain(int code) {
        return WeatherRepo.iconType(code) == 3;
    }

    private static LinearLayout.LayoutParams weight() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    }

    /** 数据卡里的一列：上面小标签、下面白色数值 */
    /** 风向与风力统一为固定两行：第一行风向（无风向留空占位），第二行风力，保证每列对齐 */
    private static void addWindCell(MainActivity a, LinearLayout cell, double wind, double dir) {
        String lv = WeatherRepo.windLevel(wind);
        boolean hasDir = wind >= 1 && dir >= 0 && !lv.equals("微风");
        TextView dirTv = Ui.tv(a, hasDir ? WeatherRepo.windName(dir) + "风" : "", 11f, TXT_MID);
        dirTv.setGravity(Gravity.CENTER);
        cell.addView(dirTv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 15)));
        TextView lvTv = Ui.tv(a, lv, 11f, TXT_MID);
        lvTv.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(a, 2);
        cell.addView(lvTv, lp);
    }

    private static LinearLayout stat(MainActivity a, String label, String value, boolean smallUnit) {
        LinearLayout col = Ui.column(a);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView l = Ui.tv(a, label, 11f, 0xFFD1ECF8);
        l.setGravity(Gravity.CENTER);
        col.addView(l, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 15)));
        TextView v = Ui.medium(a, value, 15f, 0xFFFFFFFF);
        if (smallUnit && value != null && value.endsWith("hPa")) {
            SpannableStringBuilder sb = new SpannableStringBuilder(value);
            sb.setSpan(new RelativeSizeSpan(0.68f), value.length() - 3, value.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            v.setText(sb);
        }
        v.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams vlp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        vlp.topMargin = Ui.dp(a, 3);
        col.addView(v, vlp);
        return col;
    }

    private static TextView summaryPill(MainActivity a, String text) {
        TextView t = Ui.tv(a, text, 13f, ACCENT);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setBackground(Ui.round(0xFFF4F6F9, 9, a));
        t.setPadding(Ui.dp(a, 11), Ui.dp(a, 8), Ui.dp(a, 11), Ui.dp(a, 8));
        return t;
    }

    private static LinearLayout whiteCard(MainActivity a) {
        LinearLayout card = Ui.column(a);
        card.setBackground(Ui.round(0xFFFFFFFF, 16, a));
        card.setPadding(Ui.dp(a, 12), Ui.dp(a, 12), Ui.dp(a, 12), Ui.dp(a, 12));
        return card;
    }

    private static void addCard(LinearLayout parent, View card, int sideDp, int topDp, int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Ui.dp(parent.getContext(), sideDp);
        lp.rightMargin = Ui.dp(parent.getContext(), sideDp);
        lp.topMargin = Ui.dp(parent.getContext(), topDp);
        lp.bottomMargin = Ui.dp(parent.getContext(), bottomDp);
        parent.addView(card, lp);
    }

    private static GradientDrawable roundCorners(int color, float tl, float tr, float br, float bl,
                                                 MainActivity a) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadii(new float[]{
                Ui.dp(a, tl), Ui.dp(a, tl),
                Ui.dp(a, tr), Ui.dp(a, tr),
                Ui.dp(a, br), Ui.dp(a, br),
                Ui.dp(a, bl), Ui.dp(a, bl)});
        return g;
    }

    private static String fmt(int y, int m, int d) {
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d);
    }

    private static int[] parse(String date) {
        try {
            String[] p = date.split("-");
            return new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])};
        } catch (Exception e) {
            return null;
        }
    }
}
