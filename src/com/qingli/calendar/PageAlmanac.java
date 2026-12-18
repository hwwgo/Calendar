package com.qingli.calendar;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** 黄历页：红字农历大标题 + 宜忌胶囊 + 收听条 + 黄帝纪元详表 */
public final class PageAlmanac {

    private static final int CREAM = 0xFFFDF9F0;
    private static final int CREAM_LINE = 0xFFEFE0C4;
    private static final int RED = 0xFFD03D3D;
    private static final int GOLD = 0xFFC28237;
    private static final int INK = 0xFF333333;
    private static final int SUB = 0xFF6B6B6B;
    private static final int GREEN = 0xFF389229;
    private static final int DARK = 0xFF444444;

    private PageAlmanac() {
    }

    public static ScrollView build(MainActivity a) {
        PagerScroll s = new PagerScroll(a);
        LinearLayout c = Ui.column(a);
        c.setBackgroundColor(0xFFFFFFFF);
        s.addView(c, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return s;
    }

    /** 按指定日期渲染黄历内容（用于生成相邻一天的滑动预览），不改动当前选中日期 */
    public static void renderFor(MainActivity a, ScrollView s, int y, int m, int d) {
        int oy = a.selY, om = a.selM, od = a.selD;
        a.selY = y;
        a.selM = m;
        a.selD = d;
        try {
            render(a, s);
        } finally {
            a.selY = oy;
            a.selM = om;
            a.selD = od;
        }
    }

    public static void render(MainActivity a, ScrollView s) {
        LinearLayout c = (LinearLayout) s.getChildAt(0);
        c.removeAllViews();
        c.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 16));
        Almanac al = Almanac.of(a.selY, a.selM, a.selD);

        /* 1. 日期行：只有居中的日期，点开手动选择 */
        LinearLayout.LayoutParams drlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        drlp.topMargin = Ui.dp(a, 8);
        c.addView(dateNav(a, al), drlp);

        /* 2. 红字农历大标题，两侧纹饰 */
        LinearLayout titleRow = Ui.row(a);
        titleRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams trlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        trlp.topMargin = Ui.dp(a, 4);
        c.addView(titleRow, trlp);
        titleRow.addView(new Ornament(a, false),
                Ui.lp(Ui.dp(a, 26), Ui.dp(a, 22)));
        TextView big = Ui.tv(a, al.lunar.md(), 38f, RED);
        big.setTypeface(Typeface.create("serif", Typeface.NORMAL));
        big.setLetterSpacing(0.07f);
        big.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams blp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.leftMargin = Ui.dp(a, 6);
        blp.rightMargin = Ui.dp(a, 6);
        titleRow.addView(big, blp);
        titleRow.addView(new Ornament(a, true),
                Ui.lp(Ui.dp(a, 26), Ui.dp(a, 22)));

        /* 3. 干支 / 属相 / 第几周 */
        String weekLine = al.ganZhiYear + "年 " + al.ganZhiMonth + "月 " + al.ganZhiDay
                + "日 [属" + al.zodiac + "] " + al.weekName + " 第" + week(a, a.prefs) + "周";
        TextView gz = Ui.tv(a, weekLine, 13.5f, 0xFF4A4A4A);
        gz.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        glp.topMargin = Ui.dp(a, 6);
        c.addView(gz, glp);

        /* 4. 宜忌卡 */
        LinearLayout yj = creamCard(a);
        addCard(c, yj, 12);
        yj.addView(chipRow(a, "宜", al.yi, GREEN));
        LinearLayout.LayoutParams jlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        jlp.topMargin = Ui.dp(a, 7);
        yj.addView(chipRow(a, "忌", al.ji, DARK), jlp);
        yj.addView(buttonRow(a, al), topMargin(a, 9));

        /* 5. 黄帝纪元详表 */
        c.addView(huangDiCard(a, al), topMargin(a, 10));

        /* 6. 免责说明 */
        TextView foot = Ui.tv(a, "黄历内容依据传统历法推算，仅供文化参考", 10.5f, 0xFFADB0B4);
        foot.setGravity(Gravity.CENTER);
        c.addView(foot, topMargin(a, 10));
    }


    /* ==================== 左右滑动翻一天（仿日历宫格动画） ==================== */

    /**
     * 黄历页容器：横向拖动时当天内容跟手移动并淡出，相邻一天从另一侧跟进来淡入；
     * 松手过半或轻甩即翻页，否则回弹。在 dispatchTouchEvent 层拦截，孩子控件（按钮等）也不会吞掉横滑。
     */
    public static class PagerScroll extends ScrollView {
        private final MainActivity act;
        private final Paint bmpPaint = new Paint(Paint.FILTER_BITMAP_FLAG);

        private float downX, downY, lastMoveX;
        private long lastMoveT;
        private float dragX;
        private float curAlpha = 1f;
        private float inAlpha = 0f;
        private int dir;             // +1 下一天（向左拖），-1 上一天
        private boolean dragging;    // 正在跟手
        private boolean blocked;     // 到达 1901~2099 边界
        private boolean settling;    // 松手后的翻页/回弹动画中
        private int lock;            // 0 未定 / 1 竖向滚动 / 2 横向翻页
        private Bitmap neighbor;     // 相邻一天的离屏快照
        private ValueAnimator anim;
        private int pendingCommit;   // 翻页动画进行中要落位的方向，0 表示回弹中

        PagerScroll(MainActivity a) {
            super(a);
            act = a;
            setBackgroundColor(0xFFFFFFFF);
            setFillViewport(false);
            setVerticalScrollBarEnabled(false);
        }

        @Override
        public boolean dispatchTouchEvent(MotionEvent ev) {
            int action = ev.getActionMasked();
            if (settling) {
                if (action == MotionEvent.ACTION_DOWN) {
                    /* 像日历宫格一样：上一次翻页/回弹还没结束又按下，立刻把它落位，
                       直接开始新手势，连续快速滑动不会被吞掉 */
                    finishSettlingAtOnce();
                } else if (anim == null) {   // 兜底自愈，绝不留在动画中无法滑动
                    settling = false;
                    clearTransform();
                    recycleNeighbor();
                } else {
                    return true;
                }
            }
            switch (action) {
                case MotionEvent.ACTION_DOWN:
                    downX = lastMoveX = ev.getX();
                    downY = ev.getY();
                    lastMoveT = ev.getEventTime();
                    dragX = 0f;
                    dir = 0;
                    dragging = false;
                    blocked = false;
                    lock = 0;
                    clearTransform();
                    return super.dispatchTouchEvent(ev);

                case MotionEvent.ACTION_MOVE: {
                    if (dragging) {
                        lastMoveX = ev.getX();
                        lastMoveT = ev.getEventTime();
                        applyDrag(ev.getX() - downX);
                        return true;
                    }
                    if (lock == 1) return super.dispatchTouchEvent(ev);
                    float dx = ev.getX() - downX;
                    float dy = ev.getY() - downY;
                    float slop = 8f * getResources().getDisplayMetrics().density;
                    if (Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy) * 1.15f) {
                        lock = 2;
                        cancelChild(ev);
                        startDrag(dx);
                        return true;
                    }
                    if (Math.abs(dy) > slop) lock = 1;
                    return super.dispatchTouchEvent(ev);
                }

                case MotionEvent.ACTION_UP:
                    if (dragging) {
                        finishDrag(ev);
                        return true;
                    }
                    if (lock == 1) lock = 0;
                    return super.dispatchTouchEvent(ev);

                case MotionEvent.ACTION_CANCEL:
                    if (dragging) {
                        dragging = false;
                        if (blocked) finishBlocked();
                        else settleBack();
                        return true;
                    }
                    lock = 0;
                    return super.dispatchTouchEvent(ev);
            }
            return super.dispatchTouchEvent(ev);
        }

        /** 立刻结束未完成的翻页/回弹动画：翻页直接落位，回弹直接归位 */
        private void finishSettlingAtOnce() {
            ValueAnimator a = anim;
            anim = null;
            if (a != null) a.cancel();
            int d = pendingCommit;
            pendingCommit = 0;
            settling = false;
            dragging = false;
            blocked = false;
            lock = 0;
            dir = 0;
            if (d != 0 && act.canShiftDay(d)) act.applyDayFromPager(d);
            clearTransform();
            recycleNeighbor();
        }

        /** 把触摸从子控件上取消，避免其点击/按压状态残留 */
        private void cancelChild(MotionEvent ev) {
            MotionEvent c = MotionEvent.obtain(ev);
            c.setAction(MotionEvent.ACTION_CANCEL);
            super.dispatchTouchEvent(c);
            c.recycle();
        }

        private void startDrag(float dx) {
            dir = dx < 0 ? 1 : -1;
            dragging = true;
            if (!act.canShiftDay(dir)) {
                blocked = true;
                dir = 0;
                return;
            }
            recycleNeighbor();
            neighbor = snapshotNeighbor(dir);
            applyDrag(dx);
        }

        private void applyDrag(float dx) {
            float w = Math.max(1f, getWidth());
            float raw = blocked ? 0f : dx * 0.78f;
            raw = Math.max(-w, Math.min(w, raw));
            if (dir > 0) raw = Math.min(0f, raw);
            else if (dir < 0) raw = Math.max(0f, raw);
            setDrag(raw);
        }

        private void finishDrag(MotionEvent ev) {
            dragging = false;
            if (blocked) {
                finishBlocked();
                return;
            }
            float dx = ev.getX() - downX;
            float vx = (ev.getX() - lastMoveX)
                    / Math.max(1f, ev.getEventTime() - lastMoveT);
            float w = Math.max(1f, getWidth());
            float den = getResources().getDisplayMetrics().density;
            boolean flip = Math.abs(dragX) > w * 0.16f
                    || (Math.abs(dx) > 22f * den && Math.abs(vx) > 0.45f);
            if (flip && act.canShiftDay(dir)) commit(dir);
            else settleBack();
        }

        private void finishBlocked() {
            blocked = false;
            dir = 0;
            lock = 0;
            clearTransform();
            recycleNeighbor();
        }

        private void setDrag(float x) {
            dragX = x;
            float w = Math.max(1f, getWidth());
            float p = Math.min(1f, Math.abs(x) / w);
            curAlpha = 1f - 0.30f * p;
            float n = Math.min(1f, p / 0.5f);
            inAlpha = n * n * (3f - 2f * n);     // smoothstep，与宫格切月一致
            View content = getChildCount() > 0 ? getChildAt(0) : null;
            if (content != null) {
                content.setTranslationX(dragX);
                content.setAlpha(curAlpha);
            }
            invalidate();
        }

        private void clearTransform() {
            dragX = 0f;
            curAlpha = 1f;
            inAlpha = 0f;
            View content = getChildCount() > 0 ? getChildAt(0) : null;
            if (content != null) {
                content.setTranslationX(0f);
                content.setAlpha(1f);
            }
            invalidate();
        }

        private void settleBack() {
            if (recycleIfIdle()) return;
            pendingCommit = 0;
            settling = true;
            final ValueAnimator va = ValueAnimator.ofFloat(dragX, 0f);
            va.setDuration(200);
            va.setInterpolator(new DecelerateInterpolator());
            va.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator a) {
                    setDrag((Float) a.getAnimatedValue());
                }
            });
            va.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator a) {
                    if (anim != va) return;
                    anim = null;
                    settling = false;
                    lock = 0;
                    dir = 0;
                    clearTransform();
                    recycleNeighbor();
                }
            });
            anim = va;
            va.start();
        }

        private void commit(final int delta) {
            pendingCommit = delta;
            final float w = Math.max(1f, getWidth());
            final float target = -delta * w;
            float remain = Math.min(1f, Math.abs(target - dragX) / w);
            long dur = 120 + (long) (170 * remain);
            settling = true;
            final ValueAnimator va = ValueAnimator.ofFloat(dragX, target);
            va.setDuration(dur);
            va.setInterpolator(new DecelerateInterpolator());
            va.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator a) {
                    setDrag((Float) a.getAnimatedValue());
                }
            });
            va.addListener(new AnimatorListenerAdapter() {
                private boolean cancelled;

                @Override
                public void onAnimationCancel(Animator a) {
                    cancelled = true;
                }

                @Override
                public void onAnimationEnd(Animator a) {
                    if (cancelled || anim != va) return;
                    anim = null;
                    pendingCommit = 0;
                    settling = false;
                    dragging = false;
                    lock = 0;
                    dir = 0;
                    act.applyDayFromPager(delta);   // 换到相邻一天并重绘整页
                    clearTransform();
                    recycleNeighbor();
                }
            });
            anim = va;
            va.start();
        }

        private boolean recycleIfIdle() {
            if (Math.abs(dragX) < 0.5f) {
                lock = 0;
                dir = 0;
                clearTransform();
                recycleNeighbor();
                return true;
            }
            return false;
        }

        /** 页面切走/离开时立刻中止横滑，避免残留位移或卡在半途 */
        public void cancelMotion() {
            ValueAnimator a = anim;
            anim = null;
            if (a != null) a.cancel();
            settling = false;
            dragging = false;
            blocked = false;
            pendingCommit = 0;
            lock = 0;
            dir = 0;
            clearTransform();
            recycleNeighbor();
        }

        private void recycleNeighbor() {
            if (neighbor != null) {
                neighbor.recycle();
                neighbor = null;
            }
        }

        @Override
        protected void onDetachedFromWindow() {
            cancelMotion();
            super.onDetachedFromWindow();
        }

        /** 把相邻一天的黄历页渲染成离屏快照，拖动时从另一侧淡入 */
        private Bitmap snapshotNeighbor(int delta) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return null;
            try {
                int[] ymd = Lunar.fromJDN(Lunar.toJDN(act.selY, act.selM, act.selD) + delta);
                ScrollView tmp = new ScrollView(act);
                tmp.setBackgroundColor(0xFFFFFFFF);
                tmp.setFillViewport(false);
                LinearLayout root = Ui.column(act);
                root.setBackgroundColor(0xFFFFFFFF);
                tmp.addView(root, new ScrollView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                renderFor(act, tmp, ymd[0], ymd[1], ymd[2]);
                tmp.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
                tmp.layout(0, 0, w, h);
                Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                Canvas cv = new Canvas(bmp);
                cv.drawColor(0xFFFFFFFF);
                tmp.draw(cv);
                return bmp;
            } catch (Throwable t) {
                return null;
            }
        }

        @Override
        protected void dispatchDraw(Canvas canvas) {
            if (neighbor != null && inAlpha > 0.004f && dir != 0) {
                float off = dragX + (dir == 1 ? getWidth() : -getWidth());
                bmpPaint.setAlpha(Math.max(0, Math.min(255, Math.round(255f * inAlpha))));
                canvas.drawBitmap(neighbor, off, 0, bmpPaint);
            }
            super.dispatchDraw(canvas);
        }
    }

    /* ==================== 宜忌 ==================== */

    private static LinearLayout chipRow(MainActivity a, String tag, String[] items, int color) {
        LinearLayout row = Ui.row(a);
        row.setGravity(Gravity.TOP);
        TextView badge = Ui.tv(a, tag, 13f, 0xFFFFFFFF);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(Ui.round(color, 5, a));
        LinearLayout.LayoutParams blp = Ui.lp(Ui.dp(a, 24), Ui.dp(a, 24));
        blp.topMargin = Ui.dp(a, 1);
        row.addView(badge, blp);

        Ui.FlowLayout flow = new Ui.FlowLayout(a, 5);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        flp.leftMargin = Ui.dp(a, 8);
        row.addView(flow, flp);
        for (String it : items) {
            TextView chip = Ui.tv(a, it, 13f, color);
            chip.setPadding(Ui.dp(a, 7), Ui.dp(a, 3), Ui.dp(a, 7), Ui.dp(a, 3));
            chip.setBackground(Ui.round(0x00FFFFFF, 4, 0.9f, color, a));
            flow.addView(chip);
        }
        return row;
    }

    private static View buttonRow(final MainActivity a, final Almanac al) {
        LinearLayout row = Ui.row(a);
        TextView sign = flatButton(a, "🍵 每日一签", 0xFFC28237, 0xFFFDF3E3, 0xFFE8C9A0);
        sign.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSign(a, al);
            }
        });
        TextView lucky = flatButton(a, "🔔 吉日查询", 0xFFE0705F, 0xFFFDECEF, 0xFFF3C3C8);
        lucky.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showLuckyDays(a, al);
            }
        });
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, Ui.dp(a, 34), 1f);
        l1.rightMargin = Ui.dp(a, 5);
        row.addView(sign, l1);
        LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(0, Ui.dp(a, 34), 1f);
        l2.leftMargin = Ui.dp(a, 5);
        row.addView(lucky, l2);
        return row;
    }

    private static TextView flatButton(MainActivity a, String text, int color, int bg, int line) {
        TextView t = Ui.tv(a, text, 14f, color);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.round(bg, 6, 0.9f, line, a));
        return t;
    }

    /* ==================== 日期导航 ==================== */

    /** 只留居中的日期：点开手动选择（昨天/明天按钮已去掉，改由整页左右滑动） */
    private static View dateNav(final MainActivity a, Almanac al) {
        LinearLayout row = Ui.row(a);
        row.setGravity(Gravity.CENTER);

        LinearLayout center = Ui.row(a);
        center.setGravity(Gravity.CENTER);
        center.setClickable(true);
        center.setBackground(Ui.round(0xFFF7F2E7, 14, 0.9f, 0xFFEADFC9, a));
        center.setPadding(Ui.dp(a, 14), Ui.dp(a, 5), Ui.dp(a, 14), Ui.dp(a, 5));
        TextView date = Ui.tv(a, al.year + "年" + al.month + "月" + al.day + "日", 13.5f, 0xFF6E6961);
        center.addView(date);
        Ui.Icon chev = new Ui.Icon(a, Ui.Icon.CHEVRON_DOWN);
        chev.setColor(0xFF8C8C8C);
        chev.setStroke(1.8f);
        LinearLayout.LayoutParams clp = Ui.lp(Ui.dp(a, 11), Ui.dp(a, 11));
        clp.leftMargin = Ui.dp(a, 4);
        center.addView(chev, clp);
        center.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                a.pickDayFromAlmanac();
            }
        });
        row.addView(center);
        return row;
    }

    /* ==================== 黄帝纪元 ==================== */

    private static View huangDiCard(MainActivity a, Almanac al) {
        LinearLayout card = creamCard(a);
        TextView title = Ui.tv(a, "黄帝纪元" + cn(al.huangDiYear), 16, 0xFF985F1C);
        title.setGravity(Gravity.CENTER);
        title.setLetterSpacing(0.03f);
        card.addView(title);

        View l1 = new View(a);
        l1.setBackgroundColor(0xFFD9A05B);
        LinearLayout.LayoutParams l1p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 1.4f));
        l1p.topMargin = Ui.dp(a, 7);
        card.addView(l1, l1p);
        View l2 = new View(a);
        l2.setBackgroundColor(0xFFE3C18C);
        LinearLayout.LayoutParams l2p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 0.7f));
        l2p.topMargin = Ui.dp(a, 2.5f);
        card.addView(l2, l2p);

        /* 四列：五行 / 值神 / 冲煞 / 星宿 */
        LinearLayout r1 = Ui.row(a);
        card.addView(r1, topMargin(a, 2));
        addCell(a, r1, "五行", RED, al.naYin, INK, 1f, false);
        addCell(a, r1, "值神", RED, al.zhiShen, INK, 1f, true);
        addCell(a, r1, "冲煞", RED, al.chongShort + " " + al.sha, INK, 1f, true);
        addCell(a, r1, "星宿", RED, al.xiuFull, INK, 1f, true);
        card.addView(hline(a));

        /* 三列：财神喜神 / 罗盘 / 福神阳贵 */
        LinearLayout r2 = Ui.row(a);
        r2.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(r2);
        LinearLayout left = Ui.column(a);
        r2.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        left.addView(kv(a, "财神", GOLD, al.caiShen));
        left.addView(kv(a, "喜神", GOLD, al.xiShen));
        LinearLayout mid = Ui.column(a);
        mid.setGravity(Gravity.CENTER);
        mid.addView(new LuoPan(a), Ui.lp(Ui.dp(a, 92), Ui.dp(a, 92)));
        r2.addView(mid, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.1f));
        LinearLayout right = Ui.column(a);
        r2.addView(right, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        right.addView(kv(a, "福神", GOLD, al.fuShen));
        right.addView(kv(a, "阳贵", GOLD, al.yangGui));
        card.addView(hline(a));

        /* 三列：胎神 / 彭祖百忌 / 建除十二神 */
        LinearLayout r3 = Ui.row(a);
        r3.setGravity(Gravity.TOP);
        card.addView(r3);
        addCell(a, r3, "今日胎神", RED, al.taiShen, INK, 1f, false);
        addCell(a, r3, "彭祖百忌", RED,
                split4(al.pengZuGan) + "\n" + split4(al.pengZuZhi), INK, 1.05f, true);
        addCell(a, r3, "建除十二神", RED, al.jianChu + "日", INK, 1f, true);
        card.addView(hline(a));

        /* 三列：吉神宜趋 / 空 / 凶神宜忌 */
        LinearLayout r4 = Ui.row(a);
        r4.setGravity(Gravity.TOP);
        card.addView(r4);
        addCell(a, r4, "吉神宜趋", RED, twoLines(al.jiShen), INK, 1f, false);
        LinearLayout blank = Ui.column(a);
        r4.addView(blank, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.05f));
        addCell(a, r4, "凶神宜忌", RED, twoLines(al.xiongShen), INK, 1f, true);
        return card;
    }

    /** 一列：小标题 + 内容，左侧可加竖分隔线 */
    private static void addCell(MainActivity a, LinearLayout row, String label, int labelColor,
                                String value, int valueColor, float weight, boolean divider) {
        LinearLayout col = Ui.column(a);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 7));
        if (divider) col.setBackground(new LeftLine(CREAM_LINE, a.getResources()
                .getDisplayMetrics().density * 0.7f));
        TextView l = Ui.tv(a, label, 14f, labelColor);
        l.setGravity(Gravity.CENTER);
        l.setLetterSpacing(0.02f);
        col.addView(l, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView v = Ui.tv(a, value, 13.5f, valueColor);
        v.setGravity(Gravity.CENTER);
        v.setLineSpacing(Ui.dp(a, 1.5f), 1f);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vlp.topMargin = Ui.dp(a, 3);
        col.addView(v, vlp);
        row.addView(col, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, weight));
    }

    /** 只在左边缘画一条竖线，高度跟着单元格走 */
    static class LeftLine extends android.graphics.drawable.Drawable {
        private final Paint p = new Paint();
        private final float w;

        LeftLine(int color, float width) {
            p.setColor(color);
            w = width;
        }

        @Override
        public void draw(Canvas canvas) {
            canvas.drawRect(0, 0, w, getBounds().height(), p);
        }

        @Override
        public void setAlpha(int alpha) {
            p.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter cf) {
            p.setColorFilter(cf);
        }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }
    }

    private static View kv(MainActivity a, String label, int labelColor, String value) {
        LinearLayout row = Ui.row(a);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, Ui.dp(a, 7), 0, Ui.dp(a, 7));
        TextView l = Ui.tv(a, label, 14f, labelColor);
        row.addView(l);
        TextView v = Ui.tv(a, value, 13.5f, INK);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vlp.leftMargin = Ui.dp(a, 6);
        row.addView(v, vlp);
        return row;
    }

    private static View hline(MainActivity a) {
        View v = new View(a);
        v.setBackgroundColor(CREAM_LINE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 0.7f));
        lp.topMargin = Ui.dp(a, 2);
        lp.bottomMargin = Ui.dp(a, 2);
        v.setLayoutParams(lp);
        return v;
    }

    private static LinearLayout creamCard(MainActivity a) {
        LinearLayout card = Ui.column(a);
        card.setBackground(Ui.round(CREAM, 10, 0.9f, 0xFFEBB877, a));
        card.setPadding(Ui.dp(a, 10), Ui.dp(a, 9), Ui.dp(a, 10), Ui.dp(a, 8));
        return card;
    }

    static LinearLayout card(MainActivity a) {
        LinearLayout card = Ui.column(a);
        card.setBackground(Ui.round(0xFFFFFFFF, 16, a));
        card.setPadding(Ui.dp(a, 16), Ui.dp(a, 15), Ui.dp(a, 16), Ui.dp(a, 15));
        return card;
    }

    static void addCard(LinearLayout parent, View card) {
        addCard(parent, card, 10);
    }

    private static void addCard(LinearLayout parent, View card, int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(parent.getContext(), topDp);
        parent.addView(card, lp);
    }

    private static LinearLayout.LayoutParams topMargin(MainActivity a, int dp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(a, dp);
        return lp;
    }

    /** 四个词排成两行，避免在窄列里断在半个词上 */
    private static String twoLines(String[] items) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.length; i++) {
            if (i > 0) sb.append(i % 2 == 0 ? "\n" : " ");
            sb.append(items[i]);
        }
        return sb.toString();
    }

    private static String split4(String s) {
        if (s.length() <= 4) return s;
        return s.substring(0, 4) + "\n" + s.substring(4);
    }

    /** 4723 → 四千七百二十三 */
    private static String cn(int v) {
        String num = "零一二三四五六七八九";
        String[] unit = {"", "十", "百", "千"};
        StringBuilder sb = new StringBuilder();
        char[] cs = String.valueOf(v).toCharArray();
        int n = cs.length;
        boolean zero = false;
        for (int i = 0; i < n; i++) {
            int d = cs[i] - '0';
            int pos = n - 1 - i;
            if (d == 0) {
                zero = true;
                continue;
            }
            if (zero && sb.length() > 0) sb.append("零");
            zero = false;
            sb.append(num.charAt(d)).append(unit[pos]);
        }
        return sb.toString();
    }

    private static int week(MainActivity a, Prefs prefs) {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setFirstDayOfWeek(prefs.mondayFirst()
                ? java.util.Calendar.MONDAY : java.util.Calendar.SUNDAY);
        cal.setMinimalDaysInFirstWeek(1);
        cal.set(a.selY, a.selM - 1, a.selD);
        return cal.get(java.util.Calendar.WEEK_OF_YEAR);
    }

    /* ==================== 每日一签 / 吉日查询 ==================== */

    private static final String[] SIGNS = {
            "上上签 · 云开月出，所求得成", "上签 · 顺水行舟，一日千里",
            "中签 · 守拙待时，静中得力", "上签 · 春回大地，旧事转新",
            "中上签 · 积小成大，勿急勿躁", "上上签 · 贵人相助，诸事亨通",
            "中签 · 缓步徐行，终至其所", "上签 · 雨过天晴，心事渐明"
    };

    /** 宜忌卡上的「每日一签」 */
    private static void showSign(MainActivity a, Almanac al) {
        String sign = SIGNS[Math.abs((al.year * 372 + al.month * 31 + al.day)) % SIGNS.length];
        showDialog(a, "今日一签", al.lunar.md() + "\n\n" + sign + "\n\n"
                + "宜" + TextUtils.join(" ", al.yi) + "\n忌" + TextUtils.join(" ", al.ji));
    }

    private static void showLuckyDays(MainActivity a, Almanac al) {
        List<String> list = new ArrayList<>();
        int days = daysIn(al.year, al.month);
        for (int d = al.day; d <= days && list.size() < 6; d++) {
            Almanac t = Almanac.of(al.year, al.month, d);
            if (t.zhiShenGood && !t.jianChu.equals("破")) {
                list.add(t.month + "月" + t.day + "日  " + t.zhiShen + "  " + t.jianChu + "日");
            }
        }
        String body = list.isEmpty() ? "本月余下日子无黄道吉日，另择他月为宜。"
                : "本月余下黄道吉日：\n\n" + TextUtils.join("\n", list);
        showDialog(a, "吉日查询", body);
    }

    private static int daysIn(int y, int m) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.set(y, m - 1, 1);
        return c.getActualMaximum(java.util.Calendar.DAY_OF_MONTH);
    }

    private static void showDialog(MainActivity a, String title, String body) {
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout root = Ui.column(a);
        root.setBackground(Ui.round(0xFFFFFDF9, 18, a));
        root.setPadding(Ui.dp(a, 20), Ui.dp(a, 18), Ui.dp(a, 20), Ui.dp(a, 16));
        TextView t = Ui.tv(a, title, 16f, 0xFF985F1C);
        t.setGravity(Gravity.CENTER);
        root.addView(t);
        TextView b = Ui.tv(a, body, 14f, 0xFF444444);
        b.setLineSpacing(Ui.dp(a, 5), 1f);
        b.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = Ui.dp(a, 12);
        root.addView(b, blp);
        TextView ok = Ui.tv(a, "知道了", 14.5f, 0xFFFFFFFF);
        ok.setGravity(Gravity.CENTER);
        ok.setBackground(Ui.round(0xFFFF833F, 8, a));
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 40));
        olp.topMargin = Ui.dp(a, 16);
        root.addView(ok, olp);
        ok.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                d.dismiss();
            }
        });
        d.setContentView(root);
        d.show();
    }

    /* ==================== 装饰纹样 ==================== */

    /** 标题两侧的红色羽状纹饰 */
    static class Ornament extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final boolean flip;

        Ornament(Context c, boolean flip) {
            super(c);
            this.flip = flip;
            p.setColor(0xFFD98F97);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight();
            float d = getResources().getDisplayMetrics().density;
            canvas.save();
            if (flip) canvas.scale(-1f, 1f, w / 2f, 0f);
            p.setStrokeWidth(1.6f * d);
            for (int i = 0; i < 3; i++) {
                float y0 = h * 0.84f - i * h * 0.24f;
                Path path = new Path();
                path.moveTo(w * 0.18f, y0);
                path.quadTo(w * 0.52f, y0 - h * 0.16f, w * 0.84f, h * 0.14f + i * h * 0.09f);
                canvas.drawPath(path, p);
            }
            p.setStyle(Paint.Style.FILL);
            canvas.drawCircle(w * 0.16f, h * 0.82f, 1.6f * d, p);
            canvas.restore();
        }
    }

    /** 简化罗盘：外圈二十四山、内圈八卦、中心古神罗盘 */
    static class LuoPan extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private static final String[] SHAN = {"壬", "子", "癸", "丑", "艮", "寅", "甲", "卯",
                "乙", "辰", "巽", "巳", "丙", "午", "丁", "未", "坤", "申", "庚", "酉",
                "辛", "戌", "乾", "亥"};
        private static final String[] GUA = {"乾", "坎", "艮", "震", "巽", "离", "坤", "兑"};
        private final RectF oval = new RectF();

        LuoPan(Context c) {
            super(c);
            p.setTypeface(Typeface.create("serif", Typeface.NORMAL));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight();
            float cx = w / 2f, cy = h / 2f;
            float R = Math.min(w, h) / 2f - 1f;
            float d = getResources().getDisplayMetrics().density;

            canvas.drawCircle(cx, cy, R, fill(0xFFFDF6EC));
            canvas.drawCircle(cx, cy, R, stroke(0xFFD03D3D, 1f * d));

            /* 外圈：24 格，红白相间 */
            float r0 = R * 0.70f, r1 = R * 0.99f;
            oval.set(cx - r1, cy - r1, cx + r1, cy + r1);
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 24; i++) {
                p.setColor(i % 2 == 0 ? 0xFFD03D3D : 0xFFFDF6EC);
                canvas.drawArc(oval, -90 + i * 15 - 7.5f, 15f, true, p);
            }
            canvas.drawCircle(cx, cy, r0, fill(0xFFFDF6EC));
            canvas.drawCircle(cx, cy, r1, stroke(0xFFD03D3D, 0.7f * d));
            canvas.drawCircle(cx, cy, r0, stroke(0xFFD03D3D, 0.6f * d));

            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(4.2f * d);
            float rm = (r0 + r1) / 2f;
            for (int i = 0; i < 24; i++) {
                double a = Math.toRadians(-90 + i * 15);
                p.setColor(i % 2 == 0 ? 0xFFFFFFFF : 0xFFB5432F);
                canvas.drawText(SHAN[i], cx + (float) Math.cos(a) * rm,
                        cy + (float) Math.sin(a) * rm + 1.5f * d, p);
            }

            /* 内圈：八卦 */
            float rg = R * 0.51f;
            canvas.drawCircle(cx, cy, R * 0.70f, stroke(0xFFD03D3D, 0.7f * d));
            p.setTextSize(6f * d);
            for (int i = 0; i < 8; i++) {
                double a = Math.toRadians(-90 + i * 45);
                p.setColor(0xFFD03D3D);
                canvas.drawText(GUA[i], cx + (float) Math.cos(a) * rg,
                        cy + (float) Math.sin(a) * rg + 2.2f * d, p);
            }

            /* 中心 */
            canvas.drawCircle(cx, cy, R * 0.40f, fill(0xFFFBEEDC));
            canvas.drawCircle(cx, cy, R * 0.40f, stroke(0xFFD03D3D, 0.6f * d));
            p.setColor(0xFFB5432F);
            p.setTextSize(5.2f * d);
            canvas.drawText("古神", cx, cy - 0.6f * d, p);
            canvas.drawText("罗盘", cx, cy + 5.2f * d, p);
        }

        private Paint fill(int color) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(color);
            return p;
        }

        private Paint stroke(int color, float width) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(width);
            p.setColor(color);
            return p;
        }
    }
}
