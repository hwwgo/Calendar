package com.qingli.calendar;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import java.util.HashMap;
import java.util.List;

/**
 * 月历宫格：日期 + 农历/节日 + 选中与今日高亮 + 事件圆点。
 * 左右滑动切月时，相邻月份会跟着一起移动并从透明淡入，避免出现白屏。
 */
public class MonthView extends View {

    public interface Listener {
        void onDaySelected(int y, int m, int d);

        void onMonthSwiped(int delta);
    }

    private int year = 2026;
    private int month = 12;
    private int selectedY, selectedM, selectedD;
    private int todayY, todayM, todayD;
    private Prefs prefs;
    private Listener listener;

    private final Paint pNum = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pSub = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pWeek = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pDot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pTag = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final RectF tmpR = new RectF();
    private final Path tmpPath = new Path();

    private final int headerH;
    private int cellH;

    /* 当前月 / 上月 / 下月的事件标记与标签，切月时只算一次 */
    private final HashMap<Long, EventItem> tags = new HashMap<>();
    private final HashMap<Long, EventItem> tagsPrev = new HashMap<>();
    private final HashMap<Long, EventItem> tagsNext = new HashMap<>();

    private float downX, downY;
    private long downTime;

    /* 切换动画状态 */
    private float animX = 0f;
    private float curAlpha = 1f;
    private float nbrAlpha = 0f;
    private boolean dragging = false;
    private ValueAnimator running;
    /** 正在等待动画结束后生效的切月方向（+1 下月 / -1 上月 / 0 无） */
    private int pendingDelta = 0;

    public MonthView(Context c) {
        super(c);
        headerH = Ui.dp(c, 30);
        cellH = Ui.dp(c, 70);
        pNum.setTextSize(sp(36));
        pNum.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        pNum.setTextAlign(Paint.Align.CENTER);
        pSub.setTextSize(sp(15.5f));
        pSub.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        pSub.setTextAlign(Paint.Align.CENTER);
        pWeek.setTextSize(sp(11.5f));
        pWeek.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        pWeek.setTextAlign(Paint.Align.CENTER);
        pStroke.setStyle(Paint.Style.STROKE);
        pStroke.setStrokeWidth(Ui.dp(c, 1.6f));
        pDot.setStyle(Paint.Style.FILL);
        pTag.setTextAlign(Paint.Align.CENTER);
        pTag.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        pTag.setTextSize(sp(8.4f));
        setBackgroundColor(0xFFFFFFFF);
    }

    private float sp(float v) {
        return v * getResources().getDisplayMetrics().scaledDensity;
    }

    /** 日期字号：约 0.50 倍格高，上下限收紧，保证两行文字都放得下 */
    private static float numSizeDp(float chDp) {
        return Math.min(28f, Math.max(19f, chDp * 0.386f));
    }

    /** 农历/节日字号：约 0.20 倍格高，比上一版大一号 */
    private static float subSizeDp(float chDp) {
        return Math.min(13.5f, Math.max(10.5f, chDp * 0.176f + 1f));
    }

    private void setTextSizes(float num, float sub) {
        if (Math.abs(pNum.getTextSize() - sp(num)) > 0.3f) {
            pNum.setTextSize(sp(num));
        }
        if (Math.abs(pSub.getTextSize() - sp(sub)) > 0.3f) {
            pSub.setTextSize(sp(sub));
        }
        pWeek.setTextSize(sp(11.5f));
    }

    /** 按格高设置日期/农历字号 */
    private void scaleTo(float chPx) {
        float dp = chPx / getResources().getDisplayMetrics().density;
        setTextSizes(numSizeDp(dp), subSizeDp(dp));
    }

    /** 由外部按屏幕高度设置单元格高度（dp） */
    public void setCellHeightDp(int dpVal) {
        int px = Ui.dp(getContext(), Math.max(48, Math.min(88, dpVal)));
        if (px != cellH) {
            cellH = px;
            applyTypeScale();
            requestLayout();
            invalidate();
        }
    }

    /** 字号跟着基准格高走（恒定 5 行），与当月实际行数无关 */
    private void applyTypeScale() {
        float dp = refCellH() / getResources().getDisplayMetrics().density;
        setTextSizes(numSizeDp(dp), subSizeDp(dp));
    }

    public void setPrefs(Prefs p) {
        prefs = p;
        computeMarks();
        requestLayout();
        invalidate();
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setToday(int y, int m, int d) {
        todayY = y;
        todayM = m;
        todayD = d;
        invalidate();
    }

    public void setMonth(int y, int m) {
        cancelAnim();
        pendingDelta = 0;
        animX = 0f;
        curAlpha = 1f;
        nbrAlpha = 0f;
        year = y;
        month = m;
        computeMarks();
        requestLayout();
        invalidate();
    }

    /** 预计算当前月与左右相邻月的事件标记，避免绘制时重复推算农历 */
    private void computeMarks() {
        fillMarks(tags, year, month);
        int[] p = prevMonth();
        if (p != null) fillMarks(tagsPrev, p[0], p[1]);
        else tagsPrev.clear();
        int[] n = nextMonth();
        if (n != null) fillMarks(tagsNext, n[0], n[1]);
        else tagsNext.clear();
    }

    /** 每天只挑一个最值得展示的事件：生日 > 纪念日 > 日程 */
    private void fillMarks(HashMap<Long, EventItem> map, int y, int m) {
        map.clear();
        if (prefs == null) return;
        int offset = (Lunar.dayOfWeek(y, m, 1) - firstDow() + 7) % 7;
        long start = Lunar.toJDN(y, m, 1) - offset;
        for (int i = 0; i < rowsOf(y, m) * 7; i++) {
            int[] ymd = Lunar.fromJDN(start + i);
            List<EventItem> list = prefs.eventsOn(ymd[0], ymd[1], ymd[2]);
            if (list.isEmpty()) continue;
            EventItem best = list.get(0);
            for (EventItem e : list) {
                if (e.type > best.type) best = e;
            }
            map.put(start + i, best);
        }
    }

    public void setSelected(int y, int m, int d) {
        selectedY = y;
        selectedM = m;
        selectedD = d;
        invalidate();
    }

    public int getYear() {
        return year;
    }

    public int getMonth() {
        return month;
    }

    private int[] prevMonth() {
        if (month == 1) return year > 1901 ? new int[]{year - 1, 12} : null;
        return new int[]{year, month - 1};
    }

    private int[] nextMonth() {
        if (month == 12) return year < 2099 ? new int[]{year + 1, 1} : null;
        return new int[]{year, month + 1};
    }

    private boolean canGoBack() {
        return prevMonth() != null;
    }

    private boolean canGoForward() {
        return nextMonth() != null;
    }

    /* ==================== 切换动画 ==================== */

    private void cancelAnim() {
        if (running != null) {
            running.cancel();
            running = null;
        }
    }

    private float ease(float f) {
        return 1f - (1f - f) * (1f - f);
    }

    /** 根据当前位移更新两层透明度：旧月微退、新月淡入 */
    private void updateAlphas() {
        float w = Math.max(1f, getWidth());
        float p = Math.min(1f, Math.abs(animX) / w);
        curAlpha = 1f - 0.30f * p;
        float n = Math.min(1f, p / 0.5f);
        nbrAlpha = n * n * (3f - 2f * n);   // smoothstep，起步更柔
    }

    private void animateTo(final float fromX, final float toX, long dur, final Runnable end) {
        cancelAnim();
        ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
        va.setDuration(dur);
        va.setInterpolator(new DecelerateInterpolator());
        va.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                float f = ease((Float) animation.getAnimatedValue());
                animX = fromX + (toX - fromX) * f;
                updateAlphas();
                invalidate();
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
                running = null;
                if (!cancelled && end != null) end.run();
            }
        });
        running = va;
        va.start();
    }

    /** 把手势触发但尚未落位的一次切月立刻提交，避免被下一次触摸取消 */
    private void commitPending() {
        int delta = pendingDelta;
        pendingDelta = 0;
        if (delta != 0 && listener != null) {
            listener.onMonthSwiped(delta);
        }
        animX = 0f;
        curAlpha = 1f;
        nbrAlpha = 0f;
    }

    /** 手势切月：把相邻月份整屏滑进来，落位后静默换月，视觉上无跳变 */
    private void switchMonth(final int delta) {
        final float w = getWidth();
        final float target = -delta * w;
        float remain = Math.min(1f, Math.abs(target - animX) / Math.max(1f, w));
        long dur = 120 + (long) (170 * remain);
        pendingDelta = delta;
        animateTo(animX, target, dur, new Runnable() {
            @Override
            public void run() {
                commitPending();
                invalidate();
            }
        });
    }

    private int rowsOf(int y, int m) {
        int offset = (Lunar.dayOfWeek(y, m, 1) - firstDow() + 7) % 7;
        int days = Lunar.daysInMonth(y, m);
        return (offset + days + 6) / 7;
    }

    private int rows() {
        return rowsOf(year, month);
    }

    /** 日历最少显示 5 行：4 行的月份（如 2027 年 2 月）补一行下月日期，版式与 6 月一致 */
    private static final int MIN_ROWS = 5;

    private int gridRowsOf(int y, int m) {
        return Math.max(MIN_ROWS, rowsOf(y, m));
    }

    private int gridRows() {
        return gridRowsOf(year, month);
    }

    /** 字号基准格高：恒定按 5 行分，六行月份只压行距、不缩字号 */
    private float refCellH() {
        int h = getHeight(), w = getWidth();
        if (h <= 0 || w <= 0) return cellH;
        int avail = h - headerH - Ui.dp(getContext(), 8);
        if (avail <= 0) return cellH;
        return Math.min(avail / (float) MIN_ROWS, w / 7f * 1.245f);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        int r = gridRows();
        int want = headerH + r * cellH + Ui.dp(getContext(), 8);
        if (MeasureSpec.getMode(heightSpec) == MeasureSpec.EXACTLY) {
            // 父布局已给定高度（weight）：先按行数均分，再受设计稿的「格宽 1.245 倍」上限约束
            int avail = MeasureSpec.getSize(heightSpec);
            int cell = (avail - headerH - Ui.dp(getContext(), 8)) / r;
            int cap = (int) (w / 7f * 1.245f);
            cell = Math.max(Ui.dp(getContext(), 50), Math.min(cap, cell));
            if (cell != cellH) {
                cellH = cell;
                applyTypeScale();
            }
            setMeasuredDimension(w, avail);
            return;
        }
        setMeasuredDimension(w, want);
    }

    /** 单元格高度：高度均分与设计稿比例取小值，避免大屏上把字撑大 */
    private float cellHeightFor(int r) {
        int avail = getHeight() - headerH - Ui.dp(getContext(), 8);
        if (avail <= 0) return cellH;
        float byH = (float) avail / Math.max(1, r);
        float cap = getWidth() / 7f * 1.245f;
        return Math.min(byH, cap);
    }

    private int firstDow() {
        return prefs != null && prefs.mondayFirst() ? 1 : 0;
    }

    /** 按透明度淡化颜色 */
    private int fade(int color, float alpha) {
        if (alpha >= 0.995f) return color;
        int a = (int) (((color >>> 24) & 0xFF) * alpha);
        return (color & 0x00FFFFFF) | (a << 24);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        if (w <= 0) return;

        int[] p = prevMonth();
        int[] n = nextMonth();
        if (animX > 0 && p != null) {
            drawGrid(canvas, w, p[0], p[1], animX - w, nbrAlpha, tagsPrev);
        } else if (animX < 0 && n != null) {
            drawGrid(canvas, w, n[0], n[1], animX + w, nbrAlpha, tagsNext);
        }
        drawGrid(canvas, w, year, month, animX, curAlpha, tags);

        pFill.setColor(0xFFF1F3F6);
        canvas.drawRect(0, getHeight() - Ui.dp(getContext(), 0.7f), w, getHeight(), pFill);
    }

    /** 绘制某个月的日期网格；offsetX 为整体横向偏移，alpha 为整体透明度 */
    private void drawGrid(Canvas canvas, int w, int gy, int gm, float offsetX,
                          float alpha, HashMap<Long, EventItem> tagMap) {
        if (alpha <= 0.01f) return;
        float cw = w / 7f;
        int sc = canvas.save();
        canvas.translate(offsetX, 0);

        int startJdn = (int) Lunar.toJDN(gy, gm, 1);
        int dow1 = Lunar.dayOfWeek(gy, gm, 1);
        int offset = (dow1 - firstDow() + 7) % 7;
        long gridStart = startJdn - offset;

        // 每个月的表头跟着自己走，滑动过程中日期与星期始终对齐
        pWeek.setColor(fade(0xFF3C3C3C, alpha));
        for (int i2 = 0; i2 < 7; i2++) {
            int dow2 = (firstDow() + i2) % 7;
            String t2 = String.valueOf("日一二三四五六".charAt(dow2));
            canvas.drawText(t2, cw * i2 + cw / 2f, headerH * 0.62f + sp(6f), pWeek);
        }

        int gridRows = gridRowsOf(gy, gm);
        float ch = cellHeightFor(gridRows);
        // 字号固定按 5 行基准算，六行月份只压行距；同一月里选哪天、滑到哪一帧字号都一致
        scaleTo(refCellH());

        /* 三行位置全部由「实际墨高」推出来，而不是按格高拍比例：
           数字墨高约 0.71em（没有降部），农历汉字墨高约 0.80em，
           两者之间留固定间隙，格高再小也不会叠在一起 */
        final float numS = pNum.getTextSize();
        final float subS = pSub.getTextSize();
        float numInk = numS * 0.72f;
        float subInk = subS * 0.86f;
        float gapNumSub = Math.max(Ui.dp(getContext(), 2.5f), ch * 0.073f);
        float gapSubTag = Math.max(Ui.dp(getContext(), 1f), ch * 0.018f);
        float tagH = Math.min(Ui.dp(getContext(), 13.5f),
                Math.max(Ui.dp(getContext(), 10.5f), ch * 0.155f));
        float tagS = Math.min(sp(11f), Math.max(sp(9.5f), ch * 0.13f + sp(1f)));

        // 数字+农历这一块在格内垂直居中：五行月份正好落在设计稿的 0.255 格高上，
        // 六行月份也保持上下留白对称，选中框不会出现「上宽下窄」
        float padTop = Math.max(Ui.dp(getContext(), 2f),
                (ch - (numInk + gapNumSub + subInk)) / 2f);
        float need = numInk + gapNumSub + subInk + gapSubTag + tagH;
        float over = need - (ch - Ui.dp(getContext(), 3f));
        if (over > 0) {
            padTop = Math.max(0f, padTop - over);
        }
        float numBaseOff = padTop + numInk;
        float subBaseOff = numBaseOff + gapNumSub + subInk;
        float tagCyOff = subBaseOff + gapSubTag + tagH / 2f;

        int total = gridRows * 7;
        for (int i = 0; i < total; i++) {
            long jdn = gridStart + i;
            int[] ymd = Lunar.fromJDN(jdn);
            int yy = ymd[0], mm = ymd[1], dd = ymd[2];
            int col = i % 7;
            int row = i / 7;
            float cx = col * cw + cw / 2f;
            float top = headerH + row * ch;
            int dow = (int) ((jdn + 1) % 7);
            boolean weekend = dow == 0 || dow == 6;
            boolean otherMonth = mm != gm;
            boolean isToday = yy == todayY && mm == todayM && dd == todayD;
            boolean isSelected = yy == selectedY && mm == selectedM && dd == selectedD;

            // 三行：日期 / 农历或节日 / 事件标签
            float numBase = top + numBaseOff;
            float subBaseY = top + subBaseOff;
            float tagCy = top + tagCyOff;

            int numColor;
            int subColor;
            if (isToday) {
                if (isSelected) {
                    numColor = 0xFFFFFFFF;
                    subColor = 0xFFFFFFFF;
                } else {
                    numColor = 0xFF3D8FE8;
                    subColor = 0xFF3A3A3A;
                }
            } else if (isSelected) {
                numColor = 0xFF559EDF;
                subColor = 0xFF333333;
            } else if (otherMonth) {
                numColor = 0xFFCFCFCF;
                subColor = 0xFFDCDCDC;
            } else {
                numColor = weekend ? 0xFF559EDF : 0xFF0F0F0F;
                subColor = 0xFF3A3A3A;
            }

            String label = "";
            int labelColor = subColor;
            if (prefs == null || prefs.showLunar() || prefs.showHoliday()) {
                String[] gl = Holiday.gridLabel(yy, mm, dd);
                int type = Integer.parseInt(gl[1]);
                boolean hasFest = type != Holiday.TYPE_LUNAR_DAY;
                if (hasFest && (prefs == null || prefs.showHoliday())) {
                    label = gl[0];
                    if (!otherMonth) {
                        switch (type) {
                            case Holiday.TYPE_TERM:
                                labelColor = 0xFFEB3C3C;
                                break;
                            case Holiday.TYPE_LUNAR_FEST:
                                labelColor = 0xFFEB3C3C;
                                break;
                            case Holiday.TYPE_SOLAR_FEST:
                            case Holiday.TYPE_PUBLIC:
                                labelColor = 0xFF24A44F;
                                break;
                            default:
                                labelColor = 0xFF3A3A3A;
                                break;
                        }
                    }
                } else if (prefs == null || prefs.showLunar()) {
                    label = gl[0];
                }
                if (otherMonth) {
                    // 上/下月只淡化，不抢戏：纪念日换成农历，节假日仍保留（如 8/1 建军节）
                    int t = Integer.parseInt(gl[1]);
                    if (t == Holiday.TYPE_MEMORIAL) {
                        Lunar.LDate ld = Lunar.fromSolar(yy, mm, dd);
                        label = ld.day == 1 ? Lunar.monthName(ld.month) + "月" : Lunar.dayName(ld.day);
                    }
                    labelColor = subColor;
                }
            }

            /* 今天被选中时：蓝底白字（底色铺满选中框内） */
            if (isToday && isSelected) labelColor = 0xFFFFFFFF;

            // 长节日名先按列宽缩字，仍放不下再截断，避免压到相邻日期；
            // 选中格要连框一起看，所以左右各多留一点，字也允许再小半号
            float maxW = cw - Ui.dp(getContext(), 4f);
            float tagMaxW = maxW;
            /* 选中格标签压在底线上，左右内边距收窄一点，给底边多留几像素 */
            float tagPad = Ui.dp(getContext(), 2.5f);
            float minSp = isSelected ? 6.8f : 7.2f;
            pSub.setTextSize(subS);
            if (!label.isEmpty()) {
                float tw = pSub.measureText(label);
                if (tw > maxW) {
                    pSub.setTextSize(Math.max(sp(minSp), subS * (maxW * 0.94f) / tw));
                }
                if (pSub.measureText(label) > maxW) {
                    while (label.length() > 1 && pSub.measureText(label + "…") > maxW) {
                        label = label.substring(0, label.length() - 1);
                    }
                    label = label + "…";
                }
            }
            float labelW = label.isEmpty() ? 0f : pSub.measureText(label);

            /* 当天的事件/节日标签：先量出宽度，选中框好按它留断口 */
            String tagStr = null;
            if (!otherMonth) {
                EventItem tag = tagMap.get(jdn);
                tagStr = tag != null ? tagText(tag, yy, mm, dd)
                        : Holiday.extraFestival(yy, mm, dd);
                if (tagStr != null && tagStr.isEmpty()) tagStr = null;
            }
            /* 选中格的标签骑在框底线上：只调整高度位置，字号与普通格保持一致 */
            float useTagH = tagH, useTagS = tagS;
            if (isSelected && tagStr != null) {
                float avail = ch - subBaseOff;
                useTagH = Math.min(tagH, Math.max(Ui.dp(getContext(), 9f), avail * 0.82f));
            }
            float tagW = 0f;
            if (tagStr != null) {
                pTag.setTextSize(useTagS);
                tagW = Math.min(tagMaxW, pTag.measureText(tagStr) + tagPad * 2);
            }

            /* 选中框整圈闭合：上下左右四条边都在，标签骑在底线上，
               底边被标签的浅蓝底盖断 —— 既「框住」了日期，又留出底边和断口 */
            float selBoxBot = 0f;
            float baseTop = top + padTop - Ui.dp(getContext(), 12f);
            float baseBot = top + subBaseOff + Ui.dp(getContext(), 12f);
            float baseW = Math.min(cw - Ui.dp(getContext(), 1f),
                    Math.max(cw * 0.99f, labelW + Ui.dp(getContext(), 20f)));
            float boxTop = baseTop, boxBot = baseBot, boxW = baseW;
            float radius = Ui.dp(getContext(), 7f);
            if (isSelected) {
                if (tagW > 0) {
                    // 底线落在标签中线上，同时保证标签下沿不越出本格
                    boxBot = top + Math.min(subBaseOff + Math.max(Ui.dp(getContext(), 8f),
                                    useTagH * 0.72f),
                            ch - useTagH / 2f - Ui.dp(getContext(), 1.5f));
                    // 框按标签放宽，两侧各留一小段底线 + 圆角，不会被标签吃光
                    boxW = Math.min(cw - Ui.dp(getContext(), 1f),
                            Math.max(boxW, tagW + radius * 2 + Ui.dp(getContext(), 9f)));
                }
                selBoxBot = boxBot;
            }

            if (isToday) {
                /* 今天：底色铺满整个框内（不留白边）。
                   选中时=标题栏同色蓝；未选中时=淡淡的浅蓝 */
                int fillColor = isSelected ? Ui.TOPBAR : 0xFFE4F0FD;
                pFill.setColor(fade(fillColor, alpha));
                rect.set(cx - boxW / 2f, boxTop, cx + boxW / 2f, boxBot);
                canvas.drawRoundRect(rect, radius, radius, pFill);
            }

            if (isSelected) {
                rect.set(cx - boxW / 2f, boxTop, cx + boxW / 2f, boxBot);
                pStroke.setStrokeWidth(Ui.dp(getContext(), 1.8f));
                pStroke.setColor(fade(Ui.TOPBAR, alpha));
                canvas.drawRoundRect(rect, radius, radius, pStroke);
            }
            pNum.setColor(fade(numColor, alpha));
            canvas.drawText(String.valueOf(dd), cx, numBase, pNum);

            if (!label.isEmpty()) {
                pSub.setColor(fade(labelColor, alpha));
                canvas.drawText(label, cx, subBaseY, pSub);
            }
            pSub.setTextSize(subS);

            if (tagStr != null) {
                float ty = isSelected ? selBoxBot : tagCy;
                drawTagText(canvas, tagStr, cx, ty, isSelected ? tagMaxW : maxW,
                        alpha, useTagH, useTagS, tagPad);
            }
        }
        canvas.restoreToCount(sc);
    }

    /** 事件小标签：圆角浅色底 + 类型色文字，生日显示「名字 52岁」 */
    private void drawTagText(Canvas canvas, String t, float cx, float cy,
                             float maxW, float alpha, float ph, float textSize, float padH) {
        if (t == null || t.isEmpty()) return;
        pTag.setTextSize(textSize);
        float tw = pTag.measureText(t);
        if (tw + padH * 2 > maxW) {
            pTag.setTextSize(Math.max(sp(7f), textSize * (maxW - padH * 2) / tw));
            tw = pTag.measureText(t);
        }
        if (tw + padH * 2 > maxW) {
            while (t.length() > 1 && pTag.measureText(t + "…") + padH * 2 > maxW) {
                t = t.substring(0, t.length() - 1);
            }
            t = t + "…";
            tw = pTag.measureText(t);
        }
        rect.set(cx - tw / 2f - padH, cy - ph / 2f, cx + tw / 2f + padH, cy + ph / 2f);
        pFill.setColor(fade(0xFFD8ECFE, alpha));
        float r = Ui.dp(getContext(), 4f);
        canvas.drawRoundRect(rect, r, r, pFill);
        pTag.setColor(fade(0xFF3F3F3F, alpha));
        canvas.drawText(t, cx, cy + pTag.getTextSize() * 0.36f, pTag);
    }

    /** 宫格里那一行小字：生日取名字 + 年龄，其它取标题前 4 字 */
    static String tagText(EventItem e, int y, int m, int d) {
        String t = e.title == null ? "" : e.title.trim();
        if (e.type == EventItem.TYPE_BIRTHDAY) {
            if (t.endsWith("生日")) t = t.substring(0, t.length() - 2);
            if (t.isEmpty()) t = "生日";
            String age = e.yearLabel(y, m, d);
            return age.isEmpty() ? t : t + " " + age;
        }
        if (t.isEmpty()) t = EventItem.typeName(e.type);
        // 标题以时间开头（09:30 晨会 / 9:00开会）时，格子里优先显示时间
        String hm = leadingTime(t);
        if (hm != null) return hm;
        return t.length() > 4 ? t.substring(0, 4) : t;
    }

    /** 取出标题开头的时间，形如 9:00 / 09:30 / 21：15；没有则返回 null */
    private static String leadingTime(String t) {
        int i = 0;
        while (i < t.length() && i < 2 && Character.isDigit(t.charAt(i))) i++;
        if (i == 0 || i + 2 >= t.length()) return null;
        char c = t.charAt(i);
        if (c != ':' && c != '：') return null;
        int j = i + 1, s = j;
        while (j < t.length() && j - s < 2 && Character.isDigit(t.charAt(j))) j++;
        if (j - s != 2) return null;
        String hh = t.substring(0, i);
        if (hh.length() == 1) hh = "0" + hh;
        return hh + ":" + t.substring(s, j);
    }

    /** 颜色混合：t=0 取 a，t=1 取 b */
    private static int blend(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int r = (int) (ar + (br - ar) * t);
        int g = (int) (ag + (bg - ag) * t);
        int bl = (int) (ab + (bb - ab) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                /* 上一次切月动画还没结束就又按下：先把它落位提交，再开始新的手势，
                   这样连续快速滑动几次就真的翻几个月，不会被后面的触摸吞掉 */
                cancelAnim();
                commitPending();
                invalidate();
                downX = e.getX();
                downY = e.getY();
                downTime = System.currentTimeMillis();
                dragging = false;
                return true;
            case MotionEvent.ACTION_MOVE: {
                float dx = e.getX() - downX;
                float dy = e.getY() - downY;
                if (!dragging && Math.abs(dx) > Ui.dp(getContext(), 8)
                        && Math.abs(dx) > Math.abs(dy)) {
                    dragging = true;
                }
                if (dragging) {
                    float w = getWidth();
                    float raw = dx * 0.78f;
                    if ((raw > 0 && !canGoBack()) || (raw < 0 && !canGoForward())) raw = 0f;
                    animX = Math.max(-w, Math.min(w, raw));
                    updateAlphas();
                    invalidate();
                    return true;
                }
                return true;
            }
            case MotionEvent.ACTION_UP: {
                if (dragging) {
                    dragging = false;
                    if (Math.abs(animX) > getWidth() * 0.16f) {
                        switchMonth(animX < 0 ? 1 : -1);
                    } else {
                        animateTo(animX, 0f, 200, null);
                    }
                    return true;
                }
                float dx = e.getX() - downX;
                float dy = e.getY() - downY;
                if (Math.abs(dx) > Ui.dp(getContext(), 45)
                        && Math.abs(dy) < Ui.dp(getContext(), 40)
                        && System.currentTimeMillis() - downTime < 700) {
                    int delta = dx < 0 ? 1 : -1;
                    if ((delta > 0 && canGoForward()) || (delta < 0 && canGoBack())) {
                        updateAlphas();
                        switchMonth(delta);
                        return true;
                    }
                }
                if (Math.abs(dx) < Ui.dp(getContext(), 12) && Math.abs(dy) < Ui.dp(getContext(), 12)) {
                    int col = (int) (e.getX() / (getWidth() / 7f));
                    int row = (int) ((e.getY() - headerH) / cellHeightFor(gridRows()));
                    if (row >= 0 && row < gridRows() && col >= 0 && col < 7) {
                        int offset = (Lunar.dayOfWeek(year, month, 1) - firstDow() + 7) % 7;
                        long jdn = Lunar.toJDN(year, month, 1) - offset + row * 7 + col;
                        int[] ymd = Lunar.fromJDN(jdn);
                        performClick();
                        if (listener != null) listener.onDaySelected(ymd[0], ymd[1], ymd[2]);
                    }
                }
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
                if (dragging) {
                    dragging = false;
                    animateTo(animX, 0f, 180, null);
                }
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
