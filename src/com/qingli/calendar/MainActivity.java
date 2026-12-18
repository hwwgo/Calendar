package com.qingli.calendar;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Calendar;
import java.util.List;

public class MainActivity extends Activity implements MonthView.Listener {

    public static final int TAB_CAL = 0;
    public static final int TAB_ALM = 1;
    /** 选择中华万年历备份文件 */
    public static final int REQ_IMPORT = 4401;
    public static final int REQ_EXPORT = 4402;
    public static final int REQ_IMPORT_LOCAL = 4403;
    public static final int TAB_WX = 2;
    public static final int TAB_ME = 3;

    public Prefs prefs;
    public int selY, selM, selD;
    public int todayY, todayM, todayD;
    private int tab = TAB_CAL;

    private MonthView monthView;
    private TextView titleText;
    private FrameLayout body;
    private LinearLayout pageCal, pageWx;
    private ScrollView pageMe;
    private ScrollView pageAlm;
    private LinearLayout calCardHolder;
    private LinearLayout cardArea;
    private LinearLayout calWeatherHolder;
    private Ui.MaxScrollView calScroll;
    private LinearLayout navBar;
    private final LinearLayout[] navItems = new LinearLayout[4];
    private final TextView[] navLabels = new TextView[4];

    /* 顶栏两套形态：日历用「年月 + 今 + ＋」，黄历用「黄历」标题 + 分享 */
    private View topTitleBox, topRightBox;
    private View topBarView;
    private TextView topAlmToday;
    private boolean almAnimating;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new Prefs(this);
        Calendar now = Calendar.getInstance();
        todayY = now.get(Calendar.YEAR);
        todayM = now.get(Calendar.MONTH) + 1;
        todayD = now.get(Calendar.DAY_OF_MONTH);
        selY = todayY;
        selM = todayM;
        selD = todayD;

        Window win = getWindow();
        win.setStatusBarColor(Ui.TOPBAR);
        win.setNavigationBarColor(0xFFFFFFFF);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            win.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        }

        setContentView(buildRoot());
        goTab(TAB_CAL);
        loadWeather();
    }

    /* ==================== 骨架 ==================== */

    private View buildRoot() {
        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(0xFFFFFFFF);

        /* 顶栏统一 56dp（原 68dp）：四个页面共用这一条，一起变矮 */
        root.addView(buildTopBar(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 56)));

        body = new FrameLayout(this);
        pageCal = buildCalendarPage();
        pageAlm = PageAlmanac.build(this);
        installDaySwipe(pageAlm);
        pageWx = PageWeather.build(this);
        pageMe = PageProfile.build(this);
        body.addView(pageCal);
        body.addView(pageAlm);
        body.addView(pageWx);
        body.addView(pageMe);
        root.addView(body, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        View line = new View(this);
        line.setBackgroundColor(0xFFEFF1F4);
        root.addView(line, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 0.7f)));

        navBar = buildNav();
        root.addView(navBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 62)));
        return root;
    }

    private View buildTopBar() {
        FrameLayout bar = new FrameLayout(this);
        bar.setBackgroundColor(Ui.TOPBAR);
        topBarView = bar;

        LinearLayout titleBox = Ui.row(this);
        titleBox.setGravity(Gravity.CENTER);
        titleBox.setPadding(Ui.dp(this, 14), Ui.dp(this, 3), Ui.dp(this, 14), Ui.dp(this, 3));
        titleText = Ui.tv(this, "", 22f, 0xFFFFFFFF);
        titleText.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        titleText.setLetterSpacing(0.02f);
        titleBox.addView(titleText, Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(this, 32)));
        /* 标题只留纯文字，点标题仍可打开年月选择 */
        titleBox.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (tab == TAB_CAL) {
                    Pickers.showMonthPicker(MainActivity.this, prefs, selY, selM,
                            new Pickers.OnMonth() {
                                @Override
                                public void onMonth(int y, int m) {
                                    selY = y;
                                    selM = m;
                                    selD = 1;
                                    refresh();
                                    animateContentIn();
                                }
                            });
                }
            }
        });
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.gravity = Gravity.CENTER;
        bar.addView(titleBox, tlp);

        /* 顶栏右侧：日历页是「今 + ＋」 */
        LinearLayout right = Ui.row(this);
        right.setGravity(Gravity.CENTER_VERTICAL);
        TextView todayBtn = Ui.tv(this, "今", 12.5f, 0xFFFFFFFF);
        todayBtn.setGravity(Gravity.CENTER);
        todayBtn.setBackground(Ui.round(0x00FFFFFF, 16, 1.5f, 0xFFFFFFFF, this));
        todayBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                goToday();
            }
        });
        right.addView(todayBtn, Ui.lp(Ui.dp(this, 28), Ui.dp(this, 28)));

        FrameLayout plusBox = new FrameLayout(this);
        Ui.Icon plus = new Ui.Icon(this, Ui.Icon.PLUS);
        plus.setColor(0xFFFFFFFF);
        plus.setStroke(2.2f);
        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22));
        plp.gravity = Gravity.CENTER;
        plusBox.addView(plus, plp);
        plusBox.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showEventEditor(null);
            }
        });
        LinearLayout.LayoutParams pbp = Ui.lp(Ui.dp(this, 44), Ui.dp(this, 44));
        pbp.leftMargin = Ui.dp(this, 10);
        right.addView(plusBox, pbp);
        right.setPadding(0, 0, Ui.dp(this, 8), 0);

        FrameLayout.LayoutParams rlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT);
        rlp.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
        bar.addView(right, rlp);

        /* 黄历页：右上角只在「不是今天」时出现一个「今」，点一下回到今天 */
        topAlmToday = Ui.tv(this, "今", 12.5f, 0xFFFFFFFF);
        topAlmToday.setGravity(Gravity.CENTER);
        /* 尺寸/描边/位置与日历页那颗「今」完全一致：日历页「今」右侧还有 44dp 的＋和 10dp 间距，
           所以这里也留 62dp，切页时按钮不会跳位置 */
        topAlmToday.setBackground(Ui.round(0x00FFFFFF, 16, 1.5f, 0xFFFFFFFF, this));
        topAlmToday.setVisibility(View.GONE);
        topAlmToday.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                goToday();
            }
        });
        FrameLayout.LayoutParams atlp = new FrameLayout.LayoutParams(
                Ui.dp(this, 28), Ui.dp(this, 28));
        atlp.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
        atlp.rightMargin = Ui.dp(this, 62);
        bar.addView(topAlmToday, atlp);

        topTitleBox = titleBox;
        topRightBox = right;
        return bar;
    }

    private LinearLayout buildNav() {
        LinearLayout bar = Ui.row(this);
        bar.setBackgroundColor(0xFFFFFFFF);
        bar.setGravity(Gravity.CENTER);
        bar.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));

        String[] labels = {"日历", "黄历", "天气", "我的"};
        for (int i = 0; i < 4; i++) {
            final int index = i;
            LinearLayout cell = Ui.row(this);
            cell.setGravity(Gravity.CENTER);
            cell.setClickable(true);
            LinearLayout pill = Ui.row(this);
            pill.setGravity(Gravity.CENTER);
            pill.setPadding(Ui.dp(this, 8), Ui.dp(this, 5), Ui.dp(this, 8), Ui.dp(this, 6));
            TextView lb = Ui.tv(this, labels[i], 17.5f, 0xFF333333);
            lb.setTypeface(Typeface.create("serif", Typeface.BOLD));
            lb.setIncludeFontPadding(false);
            pill.addView(lb);
            cell.addView(pill, Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            cell.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    /* 顶栏的「今」去掉后：已在日历页再点「日历」= 回到今天 */
                    if (index == TAB_CAL && tab == TAB_CAL) {
                        goToday();
                    } else {
                        goTab(index);
                    }
                }
            });
            bar.addView(cell, Ui.lp(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            navItems[i] = pill;
            navLabels[i] = lb;
        }
        return bar;
    }

    /* ==================== 日历页 ==================== */

    private LinearLayout buildCalendarPage() {
        LinearLayout page = Ui.column(this);
        android.animation.LayoutTransition lt = new android.animation.LayoutTransition();
        lt.setDuration(200);
        lt.enableTransitionType(android.animation.LayoutTransition.CHANGING);
        page.setLayoutTransition(lt);
        monthView = new MonthView(this);
        monthView.setPrefs(prefs);
        monthView.setListener(this);
        // 宫格吃掉剩余高度，卡片按内容自适应，页面永远正好铺满
        page.addView(monthView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        Ui.MaxScrollView scroll = new Ui.MaxScrollView(this);
        calScroll = scroll;
        int screenDp = (int) (getResources().getDisplayMetrics().heightPixels
                / getResources().getDisplayMetrics().density);
        /* 卡片区总高固定；卡片本身按内容收起（和设计稿一样），事件多时到上限再滚动 */
        int cardDp = Math.min(240, Math.max(196, (int) (screenDp * 0.30f) + 6));
        scroll.setMaxHeightDp(cardDp - 84);
        scroll.setFillViewport(false);
        scroll.setClipToPadding(false);
        scroll.setScrollbarFadingEnabled(false);
        calCardHolder = Ui.column(this);
        calCardHolder.setPadding(0, 0, 0, Ui.dp(this, 4));
        scroll.addView(calCardHolder, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        /* 天气行固定在卡片区底部，不跟着事件列表滚动，保证任何一天都能看到 */
        calWeatherHolder = Ui.column(this);
        calWeatherHolder.setPadding(0, 0, 0, Ui.dp(this, 6));

        LinearLayout cardArea = Ui.column(this);
        cardArea.setTag("cardArea");
        this.cardArea = cardArea;
        final android.widget.FrameLayout scrollWrap = new android.widget.FrameLayout(this);
        scrollWrap.addView(scroll, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        /* 底部 10dp 渐隐：卡片内容超出时柔和收尾，不影响第三行文字 */
        View bottomFade = new View(this);
        bottomFade.setBackground(new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x00FCF6E9, 0xFFFFFFFF}));
        bottomFade.setClickable(false);
        android.widget.FrameLayout.LayoutParams bflp = new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 16));
        bflp.gravity = Gravity.BOTTOM;
        scrollWrap.addView(bottomFade, bflp);
        cardArea.addView(scrollWrap, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        cardArea.addView(calWeatherHolder, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        /* 卡片区高度固定：宫格字号不随选中日变化；卡片、天气条靠上，余下留白 */
        View spacer = new View(this);
        cardArea.addView(spacer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        page.addView(cardArea, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, cardDp)));
        return page;
    }

    private void rebuildDayArea() {
        calCardHolder.removeAllViews();
        /* 当天的日程单独拎成一块，放在农历信息卡上方 */
        List<EventItem> events = prefs.eventsOn(selY, selM, selD);
        if (!events.isEmpty()) calCardHolder.addView(buildEventBlock(events));
        final View card = buildInfoCard();
        calCardHolder.addView(card);
        calWeatherHolder.removeAllViews();
        if (prefs.showWeather()) calWeatherHolder.addView(buildWeatherRow());
        card.setMinimumHeight(0);
    }

    private View buildInfoCard() {
        Almanac a = Almanac.of(selY, selM, selD);
        LinearLayout card = Ui.column(this);
        GradientDrawable cardBg = Ui.round(Ui.CREAM, 12, this);
        cardBg.setStroke(Ui.dp(this, 0.8f), 0xFFF3E9D3);
        card.setBackground(new android.graphics.drawable.LayerDrawable(
                new android.graphics.drawable.Drawable[]{cardBg, new CardPattern(this)}));
        card.setPadding(Ui.dp(this, 14), Ui.dp(this, 3), Ui.dp(this, 14), Ui.dp(this, 6));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.leftMargin = Ui.dp(this, 10);
        clp.rightMargin = Ui.dp(this, 10);
        clp.topMargin = Ui.dp(this, 4);
        card.setLayoutParams(clp);

        /* 农历大字：系统中文字体（sans-serif），常规字重，字距略拉开 */
        TextView big = Ui.tv(this, a.lunar.md(), 29f, 0xFF5B9BD5);
        big.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        big.setLetterSpacing(0.06f);
        card.addView(big);

        StringBuilder fest = new StringBuilder();
        for (String f : a.festivals) {
            fest.append("·").append(f).append(" ");
        }
        String fj = a.fuJiu();
        if (fj != null) fest.append("·").append(fj);
        if (fest.length() > 0) {
            TextView ft = Ui.tv(this, fest.toString().trim(), 13.5f, 0xFF6E6A62);
            LinearLayout.LayoutParams flp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            flp.topMargin = Ui.dp(this, 5);
            card.addView(ft, flp);
        }

        /* 第三行：第几周 / 周几 / 距今天数 + 宜 + 忌（同一行内联，跟设计稿一致） */
        LinearLayout metaRow = Ui.row(this);
        metaRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams mrlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mrlp.topMargin = Ui.dp(this, 5);
        card.addView(metaRow, mrlp);

        StringBuilder meta = new StringBuilder();
        meta.append("第").append(weekOfYear(selY, selM, selD)).append("周 ")
                .append(Lunar.weekName(Lunar.dayOfWeek(selY, selM, selD)));
        String rel = relativeDay();
        if (!rel.isEmpty()) meta.append(" ").append(rel);
        TextView metaTv = metaText(meta.toString(), 13f, 0xFF333333);
        metaTv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        metaRow.addView(metaTv, Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        /* 设计稿里宜忌各两项，但「第33周 周六 120天前」这类长文案会把整行撑爆，
           先量一遍宽度：放得下就两项，放不下退回一项，绝不截半个字 */
        int yijiN = yijiFitCount(meta.toString(), a.yi, a.ji) ? 2 : 1;
        addWithGap(metaRow, yijiBadge("宜", true), Ui.dp(this, 9));
        addWithGap(metaRow, metaText(joinLimit(a.yi, yijiN), 13f, 0xFF333333), Ui.dp(this, 5));
        addWithGap(metaRow, yijiBadge("忌", false), Ui.dp(this, 10));
        addWithGap(metaRow, metaText(joinLimit(a.ji, yijiN), 13f, 0xFF333333), Ui.dp(this, 5));
        /* 整张黄历信息卡都可点击，直接进入当天黄历（不再需要右侧小箭头） */
        card.setTag("infoCard");
        card.setClickable(true);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                goTab(TAB_ALM);
            }
        });

        return card;
    }

    /** 当天日程块：紧贴日历下方、农历卡上方，白底细边，和米色信息卡区分开 */
    private View buildEventBlock(List<EventItem> events) {
        LinearLayout box = Ui.column(this);
        box.setTag("eventBlock");
        GradientDrawable bg = Ui.round(0xFFFFFDF9, 12, this);
        bg.setStroke(Ui.dp(this, 0.8f), 0xFFF0E7D5);
        box.setBackground(bg);
        box.setPadding(Ui.dp(this, 14), Ui.dp(this, 6), Ui.dp(this, 14), Ui.dp(this, 6));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.leftMargin = Ui.dp(this, 10);
        blp.rightMargin = Ui.dp(this, 10);
        blp.bottomMargin = Ui.dp(this, 3);
        box.setLayoutParams(blp);
        /* 卡片区高度固定，日程最多占两行：再多就在行尾标「+N」，避免把农历卡挤掉 */
        int shown = Math.min(events.size(), 2);
        for (int i = 0; i < shown; i++) {
            View row = buildEventRow(events.get(i));
            if (i == shown - 1 && events.size() > shown) {
                TextView more = Ui.tv(this, "+" + (events.size() - shown), 11.5f, 0xFF8F8878);
                more.setBackground(Ui.round(0xFFF2EEE4, 4, this));
                more.setPadding(Ui.dp(this, 4), Ui.dp(this, 1), Ui.dp(this, 4), Ui.dp(this, 1));
                LinearLayout.LayoutParams mlp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                mlp.leftMargin = Ui.dp(this, 8);
                mlp.rightMargin = Ui.dp(this, 2);
                ((LinearLayout) row).addView(more, mlp);
            }
            box.addView(row);
        }
        return box;
    }

    private void addWithGap(LinearLayout parent, View child, int gapPx) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = gapPx;
        parent.addView(child, lp);
    }

    /** 信息卡上的淡纹装饰：右下角同心弧 + 右上角细斜线，模仿设计稿的暗纹 */
    private static class CardPattern extends android.graphics.drawable.Drawable {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float d;

        CardPattern(Context c) {
            d = c.getResources().getDisplayMetrics().density;
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.1f * d);
            p.setColor(0x66E2CFA6);
            float cx = b.right - 14 * d, cy = b.bottom + 6 * d;
            for (int i = 0; i < 3; i++) {
                canvas.drawArc(cx - (26 + i * 11) * d, cy - (26 + i * 11) * d,
                        cx + (26 + i * 11) * d, cy + (26 + i * 11) * d,
                        196, 118, false, p);
            }
            p.setColor(0x4DE2CFA6);
            for (int i = 0; i < 3; i++) {
                float x = b.right - (18 + i * 11) * d;
                canvas.drawLine(x, b.top + 8 * d, x - 12 * d, b.top + 22 * d, p);
            }
        }

        @Override
        public void setAlpha(int alpha) {
            p.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter cf) {
            p.setColorFilter(cf);
        }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }
    }

    private TextView metaText(String text, float size, int color) {
        TextView t = Ui.tv(this, text, size, color);
        t.setSingleLine(true);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setIncludeFontPadding(false);
        return t;
    }

    private TextView yijiBadge(String text, boolean yi) {
        TextView t = Ui.tv(this, text, 12.5f, yi ? 0xFF25935A : 0xFFDC5040);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        t.setBackground(Ui.round(yi ? 0xFFCBEBDA : 0xFFF9D2C9, 4, this));
        t.setPadding(Ui.dp(this, 4), Ui.dp(this, 2), Ui.dp(this, 4), Ui.dp(this, 2));
        return t;
    }

    private View buildEventRow(final EventItem e) {
        LinearLayout row = Ui.row(this);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Ui.dp(this, 1);
        row.setLayoutParams(rlp);
        row.setMinimumHeight(Ui.dp(this, 27));
        row.setPadding(0, Ui.dp(this, 3), 0, Ui.dp(this, 3));

        View dot = new View(this);
        dot.setBackground(Ui.circle(EventItem.typeColor(e.type), this));
        row.addView(dot, Ui.lp(Ui.dp(this, 7), Ui.dp(this, 7)));

        TextView title = Ui.tv(this, e.title, 14.5f, Ui.TXT);
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams tlp = Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(this, 8);
        row.addView(title, tlp);

        String extra;
        String yl = e.yearLabel(selY, selM, selD);
        if (e.type == EventItem.TYPE_BIRTHDAY) {
            /* 生日额外带上：周岁 · 生肖 · 星座 */
            StringBuilder sb = new StringBuilder();
            if (!yl.isEmpty()) sb.append(yl);
            /* 农历生日在年龄后标注 [农历]，新历生日不加 */
            if (e.isLunarBirthdayOn(selY, selM, selD)) sb.append("[农历]");
            if (sb.length() > 0) sb.append(" · ");
            Lunar.LDate bd = Lunar.fromSolar(e.year, e.month, e.day);
            if (bd != null) {
                sb.append("属").append(Lunar.zodiac(bd.year)).append(" · ");
            }
            sb.append(Lunar.constellation(e.month, e.day));
            extra = sb.toString();
        } else {
            extra = EventItem.typeName(e.type);
            if (!yl.isEmpty()) extra += " · " + yl;
        }
        TextView tag = Ui.tv(this, extra, 11.5f, 0xFF8F8878);
        LinearLayout.LayoutParams glp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        glp.leftMargin = Ui.dp(this, 6);
        row.addView(tag, glp);

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showEventEditor(e);
            }
        });
        return row;
    }

    private TextView chip(String text, int bg, int color, float size) {
        TextView t = Ui.tv(this, text, size, color);
        t.setPadding(Ui.dp(this, bg == 0 ? 0 : 8), Ui.dp(this, 4),
                Ui.dp(this, bg == 0 ? 0 : 8), Ui.dp(this, 4));
        if (bg != 0) t.setBackground(Ui.round(bg, 7, this));
        return t;
    }

    private TextView badge(String text, int bg, int color) {
        TextView t = Ui.tv(this, text, 11.5f, color);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.round(bg, 4, this));
        t.setPadding(Ui.dp(this, 5), Ui.dp(this, 2), Ui.dp(this, 5), Ui.dp(this, 2));
        return t;
    }

    private String joinLimit(String[] arr, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(n, arr.length); i++) {
            if (i > 0) sb.append(" ");
            sb.append(arr[i]);
        }
        return sb.toString();
    }

    /** 宜忌各两项能否塞进卡片一行（不能就退回各一项，避免把字截掉） */
    private boolean yijiFitCount(String meta, String[] yi, String[] ji) {
        android.text.TextPaint tp = new android.text.TextPaint();
        tp.setTextSize(13f * getResources().getDisplayMetrics().scaledDensity);
        float avail = getResources().getDisplayMetrics().widthPixels
                - Ui.dp(this, 20 + 28 + 2);
        float need = tp.measureText(meta)
                + Ui.dp(this, 9 + 21 + 4)
                + tp.measureText(joinLimit(yi, 2))
                + Ui.dp(this, 10 + 21 + 4)
                + tp.measureText(joinLimit(ji, 2))
                + Ui.dp(this, 3 + 12);
        return need <= avail;
    }

    private int weekOfYear(int y, int m, int d) {
        Calendar c = Calendar.getInstance();
        c.setFirstDayOfWeek(prefs.mondayFirst() ? Calendar.MONDAY : Calendar.SUNDAY);
        c.setMinimalDaysInFirstWeek(1);
        c.set(y, m - 1, d);
        return c.get(Calendar.WEEK_OF_YEAR);
    }

    private String relativeDay() {
        long d1 = Lunar.toJDN(todayY, todayM, todayD);
        long d2 = Lunar.toJDN(selY, selM, selD);
        long diff = d2 - d1;
        if (diff == 0) return "今天";
        if (diff == 1) return "明天";
        if (diff == -1) return "昨天";
        if (diff > 0) return diff + "天后";
        return (-diff) + "天前";
    }

    private View buildWeatherRow() {
        LinearLayout row = Ui.row(this);
        row.setTag("weatherRow");
        /* 与上方农历卡同款：同宽、同圆角、同色系细边 */
        GradientDrawable bg = Ui.round(0xFFFDFAF3, 12, this);
        bg.setStroke(Ui.dp(this, 0.8f), 0xFFF0E7D5);
        row.setBackground(bg);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.leftMargin = Ui.dp(this, 10);
        rlp.rightMargin = Ui.dp(this, 10);
        rlp.topMargin = Ui.dp(this, 6);
        row.setLayoutParams(rlp);
        row.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        row.setGravity(Gravity.CENTER_VERTICAL);

        WeatherRepo.Day w = WeatherRepo.forDate(selY, selM, selD);
        int code = w != null ? w.code : 1;
        boolean wet = code >= 51 || code == 45;

        /* 图标：圆形淡色底座 + 描线图标，比裸图标更饱满 */
        FrameLayout iconWrap = new FrameLayout(this);
        iconWrap.setBackground(Ui.circle(w != null ? (wet ? 0xFFE4EFFC : 0xFFFBEFD8)
                : 0xFFF3F1EC, this));
        WeatherIcon icon = new WeatherIcon(this, w != null ? WeatherRepo.iconType(code) : 1);
        boolean isToday = selY == todayY && selM == todayM && selD == todayD;
        if (w != null && isToday && WeatherRepo.isNightNow()) icon.setNight(true);
        icon.setSizeDp(31);
        FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(Ui.dp(this, 32), Ui.dp(this, 32));
        ilp.gravity = Gravity.CENTER;
        iconWrap.addView(icon, ilp);
        row.addView(iconWrap, Ui.lp(Ui.dp(this, 46), Ui.dp(this, 46)));

        LinearLayout texts = Ui.column(this);
        LinearLayout.LayoutParams tlp = Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(this, 11);
        tlp.rightMargin = Ui.dp(this, 8);
        texts.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(texts, tlp);

        if (w != null) {
            /* 第一行：天气描述 + 大号蓝色温度（低温浅蓝、高温加粗深蓝） */
            LinearLayout l1 = Ui.row(this);
            l1.setGravity(Gravity.CENTER_VERTICAL);
            TextView desc = Ui.tv(this, WeatherRepo.desc(code), 14.5f, 0xFF4E5A66);
            desc.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            desc.setSingleLine(true);
            desc.setEllipsize(android.text.TextUtils.TruncateAt.END);
            l1.addView(desc, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            /* 低温小一号浅蓝、高温大号深蓝，同一段文字编排，基线与行高天然一致 */
            String lo = Math.round(w.tmin) + "°";
            String md = " / ";
            String hi = Math.round(w.tmax) + "°";
            android.text.SpannableString tempStr =
                    new android.text.SpannableString(lo + md + hi);
            tempStr.setSpan(new android.text.style.RelativeSizeSpan(0.76f),
                    0, lo.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            tempStr.setSpan(new android.text.style.ForegroundColorSpan(0xFF7FA9D6),
                    0, lo.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            tempStr.setSpan(new android.text.style.RelativeSizeSpan(0.62f),
                    lo.length(), lo.length() + md.length(),
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            tempStr.setSpan(new android.text.style.ForegroundColorSpan(0xFFC3CBD4),
                    lo.length(), lo.length() + md.length(),
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            TextView temp = Ui.tv(this, "", 23f, 0xFF1E74D0);
            temp.setText(tempStr);
            temp.getPaint().setFakeBoldText(true);
            temp.setLetterSpacing(-0.02f);
            LinearLayout.LayoutParams tmlp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            tmlp.leftMargin = Ui.dp(this, 8);
            l1.addView(temp, tmlp);
            texts.addView(l1);

            /* 第二行：城市 + 降水胶囊 + 当日温区条 */
            LinearLayout l2 = Ui.row(this);
            l2.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams l2lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            l2lp.topMargin = Ui.dp(this, 4);
            texts.addView(l2, l2lp);

            TextView city = Ui.tv(this, WeatherRepo.CITY, 11.5f, 0xFF8B939C);
            l2.addView(city);

            TextView pill = Ui.tv(this, "降水 " + w.pop + "%", 10.5f, 0xFF3F7FC8);
            pill.setBackground(Ui.round(0xFFE7F1FD, 999, this));
            pill.setPadding(Ui.dp(this, 7), Ui.dp(this, 2), Ui.dp(this, 7), Ui.dp(this, 2));
            LinearLayout.LayoutParams plp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            plp.leftMargin = Ui.dp(this, 7);
            l2.addView(pill, plp);

            /* 用一个 1dp 宽的弹性空位把温区条推到右端（高度必须给死，否则会被拉伸） */
            View spacer = new View(this);
            l2.addView(spacer, Ui.lp(0, Ui.dp(this, 1), 1f));

            /* 今天在预报范围内的温区位置：一条比文字更直观的小条 */
            float allMin = 999f, allMax = -999f;
            for (WeatherRepo.Day d : WeatherRepo.DAYS) {
                allMin = Math.min(allMin, (float) d.tmin);
                allMax = Math.max(allMax, (float) d.tmax);
            }
            if (allMax - allMin > 0.5f) {
                TempBar bar = new TempBar(this);
                bar.setRange((float) (w.tmin - allMin) / (allMax - allMin),
                        (float) (w.tmax - allMin) / (allMax - allMin));
                LinearLayout.LayoutParams blp = Ui.lp(Ui.dp(this, 54), Ui.dp(this, 5));
                l2.addView(bar, blp);
            }
        } else {
            TextView line = Ui.tv(this, "仅可查询未来 15 天天气", 15f, 0xFF333333);
            texts.addView(line);
            TextView sub = Ui.tv(this, "点开可看逐日预报", 12f, 0xFF908B82);
            LinearLayout.LayoutParams slp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.topMargin = Ui.dp(this, 5);
            texts.addView(sub, slp);
        }

        Ui.Icon arrow = new Ui.Icon(this, Ui.Icon.CHEVRON_RIGHT);
        arrow.setColor(0xFFC0BCB4);
        arrow.setStroke(1.8f);
        LinearLayout.LayoutParams alp = Ui.lp(Ui.dp(this, 15), Ui.dp(this, 15));
        alp.leftMargin = Ui.dp(this, 3);
        row.addView(arrow, alp);

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                goTab(TAB_WX);
            }
        });
        return row;
    }

    /* ==================== 交互 ==================== */

    @Override
    public void onDaySelected(int y, int m, int d) {
        boolean forward = Lunar.toJDN(y, m, d) >= Lunar.toJDN(selY, selM, selD);
        selY = y;
        selM = m;
        selD = d;
        if (monthView.getMonth() != m || monthView.getYear() != y) {
            monthView.setMonth(y, m);
        }
        refresh();
        if (tab == TAB_CAL) slideCardsIn(forward);
    }

    /** 选中的日子往后 → 卡片从右边滑进来；往前 → 从左边滑进来 */
    private void slideCardsIn(boolean fromRight) {
        if (cardArea == null) return;
        final float dx = Ui.dp(this, fromRight ? 30 : -30);
        cardArea.animate().cancel();
        cardArea.setTranslationX(dx);
        cardArea.setAlpha(0.2f);
        cardArea.animate().translationX(0f).alpha(1f)
                .setDuration(220)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .start();
    }

    @Override
    public void onMonthSwiped(int delta) {
        int m = selM + delta;
        int y = selY;
        if (m < 1) {
            m = 12;
            y--;
        } else if (m > 12) {
            m = 1;
            y++;
        }
        if (y < 1901 || y > 2099) return;
        selY = y;
        selM = m;
        if (selD > Lunar.daysInMonth(y, m)) selD = Lunar.daysInMonth(y, m);
        refresh();
        animateContentIn();
    }

    /** 当前选中的是不是今天 */
    public boolean isSelectedToday() {
        return selY == todayY && selM == todayM && selD == todayD;
    }

    public void goToday() {
        selY = todayY;
        selM = todayM;
        selD = todayD;
        monthView.setMonth(selY, selM);
        refresh();
        animateContentIn();
    }

    public void goTab(int t) {
        tab = t;
        applyTopBarTheme();
        pageCal.setVisibility(t == TAB_CAL ? View.VISIBLE : View.GONE);
        pageAlm.setVisibility(t == TAB_ALM ? View.VISIBLE : View.GONE);
        pageWx.setVisibility(t == TAB_WX ? View.VISIBLE : View.GONE);
        pageMe.setVisibility(t == TAB_ME ? View.VISIBLE : View.GONE);
        if (t == TAB_CAL) pageCal.requestLayout();
        if (t == TAB_ALM) pageAlm.scrollTo(0, 0);
        if (t != TAB_ALM) {
            // 离开黄历页时把滑动残留的位移清掉，回来仍是正位
            pageAlm.animate().cancel();
            pageAlm.setTranslationX(0f);
            pageAlm.setAlpha(1f);
            almAnimating = false;
        }

        for (int i = 0; i < 4; i++) {
            boolean active = i == t;
            navItems[i].setBackground(active ? Ui.round(0xFF63B4FD, 19, this) : null);
            navLabels[i].setTextColor(active ? 0xFFFFFFFF : 0xFF333333);
        }
        if (t == TAB_WX) loadWeather();
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pageMe != null && tab == TAB_ME) refresh();
        /* 回到前台顺手把桌面组件对一次表，并把下一拍闹钟重新排上 */
        WidgetRenderer.updateAll(this);
        WidgetRenderer.schedule(this);
    }

    public void refresh() {
        titleText.setText(titleForTab());
        boolean alm = tab == TAB_ALM;
        if (topTitleBox != null) topTitleBox.setVisibility(View.VISIBLE);
        if (topRightBox != null) topRightBox.setVisibility(tab == TAB_CAL ? View.VISIBLE : View.GONE);
        if (topAlmToday != null) {
            topAlmToday.setVisibility(alm && !isSelectedToday() ? View.VISIBLE : View.GONE);
        }
        monthView.setMonth(selY, selM);
        monthView.setSelected(selY, selM, selD);
        monthView.setToday(todayY, todayM, todayD);
        monthView.setPrefs(prefs);
        rebuildDayArea();
        if (tab == TAB_ALM) PageAlmanac.render(this, pageAlm);
        if (tab == TAB_WX) PageWeather.render(this, pageWx);
        if (tab == TAB_ME) PageProfile.render(this, pageMe);
    }

    /** 顶栏与状态栏统一使用品牌蓝（天气页头图也使用同一颜色） */
    private void applyTopBarTheme() {
        int c = Ui.TOPBAR;
        if (topBarView != null) topBarView.setBackgroundColor(c);
        if (getWindow() != null) getWindow().setStatusBarColor(c);
    }

    private String titleForTab() {
        switch (tab) {
            case TAB_ALM:
                return "黄历";
            case TAB_WX:
                return prefs.city();
            case TAB_ME:
                return "我的";
            default:
                return selY + "年" + pad(selM) + "月";
        }
    }

    private String pad(int v) {
        return v < 10 ? "0" + v : String.valueOf(v);
    }

    /** 黄历页点日期行：选好日期直接刷新 */
    public void pickDayFromAlmanac() {
        Pickers.showDatePicker(this, selY, selM, selD, new Pickers.OnDate() {
            @Override
            public void onDate(int y, int m, int d) {
                selY = y;
                selM = m;
                selD = d;
                monthView.setMonth(selY, selM);
                refresh();
                pageAlm.scrollTo(0, 0);
            }
        });
    }

    /* ==================== 黄历：昨天 / 明天 / 左右滑动 ==================== */

    /** 能否再往前（-1）或往后（+1）一天，限定 1901-01-01 ~ 2099-12-31 */
    public boolean canShiftDay(int delta) {
        int[] ymd = Lunar.fromJDN(Lunar.toJDN(selY, selM, selD) + delta);
        return ymd[0] >= 1901 && ymd[0] <= 2099;
    }

    /** 黄历页翻一天：旧内容沿滑动方向滑出，新内容从另一侧滑入 */
    public void shiftDay(final int delta) {
        if (almAnimating || !canShiftDay(delta)) return;
        almAnimating = true;
        pageAlm.animate().cancel();
        float w = pageWidth();
        float out = pageAlm.getTranslationX() + (delta > 0 ? -w : w) * 0.45f;
        pageAlm.animate().translationX(out).alpha(0f).setDuration(130)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) {
                            almAnimating = false;
                            return;
                        }
                        applyDay(delta);
                        pageAlm.setTranslationX(delta > 0 ? pageWidth() * 0.45f
                                : -pageWidth() * 0.45f);
                        pageAlm.animate().translationX(0f).alpha(1f).setDuration(190)
                                .withEndAction(new Runnable() {
                                    @Override
                                    public void run() {
                                        almAnimating = false;
                                    }
                                }).start();
                    }
                }).start();
    }

    private float pageWidth() {
        float w = pageAlm.getWidth();
        return w > 0 ? w : getResources().getDisplayMetrics().widthPixels;
    }

    private void applyDay(int delta) {
        int[] ymd = Lunar.fromJDN(Lunar.toJDN(selY, selM, selD) + delta);
        selY = ymd[0];
        selM = ymd[1];
        selD = ymd[2];
        monthView.setMonth(selY, selM);
        refresh();
        pageAlm.scrollTo(0, 0);
    }

    /** 黄历页左右滑动：跟手位移，松手过半或甩一下即翻页 */
    private void installDaySwipe(final ScrollView s) {
        final float den = getResources().getDisplayMetrics().density;
        s.setOnTouchListener(new View.OnTouchListener() {
            private float x0, y0, lastX;
            private long lastT;
            private boolean horizontal, decided;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        x0 = lastX = e.getX();
                        y0 = e.getY();
                        lastT = e.getEventTime();
                        horizontal = false;
                        decided = false;
                        if (!almAnimating) s.animate().cancel();
                        return false;
                    case MotionEvent.ACTION_MOVE: {
                        if (!decided) {
                            float dx = e.getX() - x0;
                            float dy = e.getY() - y0;
                            if (Math.abs(dx) > 10 * den && Math.abs(dx) > Math.abs(dy) * 1.3f) {
                                horizontal = true;
                                decided = true;
                            } else if (Math.abs(dy) > 10 * den) {
                                decided = true;   // 竖向滚动，交给 ScrollView
                            }
                        }
                        if (horizontal) {
                            float dx = e.getX() - x0;
                            s.setTranslationX(dx * 0.42f);
                            s.setAlpha(1f - Math.min(0.3f, Math.abs(dx) / (pageWidth() * 1.8f)));
                            lastX = e.getX();
                            lastT = e.getEventTime();
                            return true;
                        }
                        return false;
                    }
                    case MotionEvent.ACTION_CANCEL:
                        if (!horizontal) return false;
                        horizontal = false;
                        s.animate().translationX(0f).alpha(1f).setDuration(150).start();
                        return true;
                    case MotionEvent.ACTION_UP: {
                        if (!horizontal) return false;
                        horizontal = false;
                        float dx = e.getX() - x0;
                        float vx = (e.getX() - lastX) / Math.max(1f, e.getEventTime() - lastT);
                        boolean flip = Math.abs(dx) > pageWidth() * 0.16f
                                || (Math.abs(dx) > 22 * den && Math.abs(vx) > 0.45f);
                        if (flip && canShiftDay(dx < 0 ? 1 : -1)) {
                            shiftDay(dx < 0 ? 1 : -1);   // 左滑看明天，右滑看昨天
                        } else {
                            s.animate().translationX(0f).alpha(1f).setDuration(150).start();
                        }
                        return true;
                    }
                }
                return false;
            }
        });
    }

    public void showEventEditor(EventItem item) {
        Pickers.showEventEditor(this, prefs, item, selY, selM, selD, new Runnable() {
            @Override
            public void run() {
                refresh();
            }
        });
    }

    /** 切月后让日期卡片与标题轻微淡入，衔接宫格的滑动 */
    private void animateContentIn() {
        calCardHolder.setAlpha(0.1f);
        calCardHolder.setTranslationY(Ui.dp(this, 8));
        calCardHolder.animate().alpha(1f).translationY(0f).setDuration(240).start();
        titleText.setAlpha(0.25f);
        titleText.animate().alpha(1f).setDuration(200).start();
    }

    /** 延迟刷新，避免在控件自身回调中重建视图 */
    public void refreshLater() {
        body.post(new Runnable() {
            @Override
            public void run() {
                if (!isFinishing()) refresh();
            }
        });
    }

    public void loadWeather() {
        if (!prefs.showWeather()) return;
        WeatherRepo.load(this, false, new WeatherRepo.Callback() {
            @Override
            public void onDone(boolean ok) {
                if (!isFinishing()) refresh();
            }
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        if (requestCode == REQ_IMPORT || requestCode == REQ_IMPORT_LOCAL) {
            importBackupFile(data.getData());
        } else if (requestCode == REQ_EXPORT) {
            exportBackupFile(data.getData());
        }
    }

    /** 把当前全部日程、纪念日、生日导出到所选本地文件 */
    private void exportBackupFile(Uri uri) {
        try {
            java.io.OutputStream out = getContentResolver().openOutputStream(uri, "wt");
            if (out == null) throw new java.io.IOException("无法写入所选文件");
            out.write(LocalBackup.exportJson(prefs).getBytes("UTF-8"));
            out.flush();
            out.close();
            new android.app.AlertDialog.Builder(this)
                    .setTitle("备份完成")
                    .setMessage("已导出 " + prefs.events().size() + " 条日程、纪念日和生日到本地文件。")
                    .setPositiveButton("知道了", null)
                    .show();
        } catch (Exception e) {
            new android.app.AlertDialog.Builder(this)
                    .setTitle("备份失败")
                    .setMessage("写入文件失败：" + e.getMessage())
                    .setPositiveButton("知道了", null)
                    .show();
        }
    }

    /** 读取并导入备份文件：自动识别青历本地备份与中华万年历备份两种格式 */
    private void importBackupFile(Uri uri) {
        try {
            String text = readText(uri);
            if (text == null) {
                new android.app.AlertDialog.Builder(this)
                        .setTitle("导入失败").setMessage("无法读取所选文件")
                        .setPositiveButton("知道了", null).show();
                return;
            }
            if (!LocalBackup.isLocalFormat(text)) {
                doLegacyImport(text);
                return;
            }
            LocalBackup.Result r = LocalBackup.importInto(prefs, text);
            if (r.error != null) {
                new android.app.AlertDialog.Builder(this)
                        .setTitle("导入失败").setMessage(r.error)
                        .setPositiveButton("知道了", null).show();
                return;
            }
            StringBuilder msg = new StringBuilder();
            msg.append("读取到 ").append(r.found).append(" 条记录\n");
            msg.append("已导入 ").append(r.added).append(" 条（日程 ").append(r.schedule)
                    .append(" · 生日 ").append(r.birthday)
                    .append(" · 纪念日 ").append(r.anniversary).append("）");
            if (r.skipped > 0) msg.append("\n跳过已存在 ").append(r.skipped).append(" 条");
            showImportDone(msg.toString());
        } catch (Exception e) {
            showImportError("文件读取失败：" + e.getMessage());
        }
    }

    private void showImportDone(String msg) {
        new android.app.AlertDialog.Builder(this)
                .setTitle("导入完成").setMessage(msg)
                .setPositiveButton("知道了", null).show();
        refreshLater();
    }

    private void showImportError(String msg) {
        new android.app.AlertDialog.Builder(this)
                .setTitle("导入失败").setMessage(msg)
                .setPositiveButton("知道了", null).show();
    }

    private void doLegacyImport(String text) {
        BackupImporter.Result r = BackupImporter.importInto(prefs, text);
        if (r.error != null) {
            showImportError(r.error);
            return;
        }
        StringBuilder msg = new StringBuilder();
        msg.append("读取到 ").append(r.found).append(" 条记录\n");
        msg.append("已导入 ").append(r.added).append(" 条（日程 ").append(r.schedule)
                .append(" · 生日 ").append(r.birthday)
                .append(" · 纪念日 ").append(r.anniversary);
        if (r.lunar > 0) msg.append("，其中农历 ").append(r.lunar).append(" 条");
        msg.append("）");
        if (r.skipped > 0) msg.append("\n跳过已存在 ").append(r.skipped).append(" 条");
        showImportDone(msg.toString());
    }

    private String readText(Uri uri) throws Exception {
        java.io.InputStream in = getContentResolver().openInputStream(uri);
        if (in == null) return null;
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        return new String(bos.toByteArray(), "UTF-8");
    }

    @Override
    public void onBackPressed() {
        if (tab != TAB_CAL) {
            goTab(TAB_CAL);
        } else {
            super.onBackPressed();
        }
    }
}
