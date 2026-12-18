package com.qingli.calendar;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Calendar;
import java.util.List;

/** 弹窗：年月选择、事件编辑、城市选择、事件列表 */
public final class Pickers {

    public interface OnMonth {
        void onMonth(int y, int m);
    }

    private Pickers() {
    }

    private static void styleDialog(Dialog d, View content) {
        d.setContentView(content);
        d.show();
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(0.38f);
            w.setGravity(Gravity.BOTTOM);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    private static GradientDrawable topRounded(int color, float radiusDp, Activity a) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        float r = Ui.dp(a, radiusDp);
        g.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        return g;
    }

    /* ==================== 年月选择 ==================== */

    /** 与「选择日期」同一个视觉：标题行 + 蓝色大字 + 蓝色实心年份/月份胶囊 */
    public static void showMonthPicker(final Activity act, final Prefs prefs,
                                       final int curY, final int curM, final OnMonth cb) {
        final Dialog d = new Dialog(act);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);

        final LinearLayout root = Ui.column(act);
        root.setBackground(topRounded(0xFFFFFFFF, 22, act));
        root.setPadding(Ui.dp(act, 16), Ui.dp(act, 10), Ui.dp(act, 16), Ui.dp(act, 14));

        View handle = new View(act);
        handle.setBackground(Ui.round(0xFFE3E6EA, 2, act));
        LinearLayout.LayoutParams hlp = Ui.lp(Ui.dp(act, 34), Ui.dp(act, 4));
        hlp.gravity = Gravity.CENTER_HORIZONTAL;
        hlp.bottomMargin = Ui.dp(act, 12);
        root.addView(handle, hlp);

        LinearLayout head = Ui.row(act);
        head.addView(Ui.medium(act, "选择年月", 15, Ui.TXT),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView today = Ui.tv(act, "今天", 12.5f, Ui.BLUE_DEEP);
        today.setPadding(Ui.dp(act, 8), Ui.dp(act, 4), Ui.dp(act, 8), Ui.dp(act, 4));
        head.addView(today);
        root.addView(head);

        final int[] selYear = {curY};
        final int[] selMonth = {curM};

        final TextView bigMonth = Ui.medium(act, "", 17, Ui.BLUE_DEEP);
        bigMonth.setPadding(0, Ui.dp(act, 10), 0, Ui.dp(act, 4));
        root.addView(bigMonth);

        final Runnable paintTitle = new Runnable() {
            @Override
            public void run() {
                bigMonth.setText(selYear[0] + " 年 " + selMonth[0] + " 月");
            }
        };

        /* 年份：横向快滑，1900—2100 与「选择日期」一致 */
        final int MIN_Y = 1900, MAX_Y = 2100;
        final HorizontalScrollView hs = new HorizontalScrollView(act);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setClipToPadding(false);
        final LinearLayout yearStrip = Ui.row(act);
        hs.addView(yearStrip);
        LinearLayout.LayoutParams hslp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(act, 42));
        hslp.topMargin = Ui.dp(act, 8);
        root.addView(hs, hslp);

        final int CHIP_W = Ui.dp(act, 62);
        final TextView[] yearChips = new TextView[MAX_Y - MIN_Y + 1];
        final Runnable[] paintYears = new Runnable[1];
        paintYears[0] = new Runnable() {
            @Override
            public void run() {
                for (int i = 0; i < yearChips.length; i++) {
                    boolean on = i + MIN_Y == selYear[0];
                    TextView c = yearChips[i];
                    c.setBackground(Ui.round(on ? Ui.BLUE : 0x00000000, 9, act));
                    c.setTextColor(on ? 0xFFFFFFFF : 0xFF9AA4B0);
                    c.setTypeface(Typeface.create(on ? "sans-serif-medium" : "sans-serif",
                            Typeface.NORMAL));
                }
            }
        };
        final Runnable scrollToYear = new Runnable() {
            @Override
            public void run() {
                int idx = selYear[0] - MIN_Y;
                hs.scrollTo(Math.max(0, idx * CHIP_W - (hs.getWidth() - CHIP_W) / 2), 0);
            }
        };

        for (int y = MIN_Y; y <= MAX_Y; y++) {
            final int yy = y;
            TextView chip = Ui.tv(act, String.valueOf(y), 13.5f, 0xFF9AA4B0);
            chip.setGravity(Gravity.CENTER);
            chip.setSingleLine(true);
            yearChips[y - MIN_Y] = chip;
            yearStrip.addView(chip, Ui.lp(CHIP_W, Ui.dp(act, 38)));
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selYear[0] = yy;
                    paintYears[0].run();
                    paintTitle.run();
                    scrollToYear.run();
                }
            });
        }

        /* 月份 3×4，行高、间距、圆角与「选择日期」一致 */
        final TextView[][] monthChips = new TextView[3][4];
        for (int r = 0; r < 3; r++) {
            LinearLayout line = Ui.row(act);
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(act, 40));
            if (r > 0) llp.topMargin = Ui.dp(act, 6);
            root.addView(line, llp);
            for (int c = 0; c < 4; c++) {
                final int mm = r * 4 + c + 1;
                TextView chip = Ui.tv(act, mm + "月", 12.5f, 0xFF5C6470);
                chip.setGravity(Gravity.CENTER);
                monthChips[r][c] = chip;
                LinearLayout.LayoutParams lp = Ui.lp(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
                lp.setMargins(Ui.dp(act, 3), 0, Ui.dp(act, 3), 0);
                line.addView(chip, lp);
                chip.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        selMonth[0] = mm;
                        if (cb != null) cb.onMonth(selYear[0], mm);
                        d.dismiss();
                    }
                });
            }
        }
        final Runnable paintMonths = new Runnable() {
            @Override
            public void run() {
                for (int r = 0; r < 3; r++) {
                    for (int c = 0; c < 4; c++) {
                        boolean on = (r * 4 + c + 1) == selMonth[0];
                        TextView chip = monthChips[r][c];
                        chip.setBackground(Ui.round(on ? Ui.BLUE : 0xFFF4F6F8, 9, act));
                        chip.setTextColor(on ? 0xFFFFFFFF : 0xFF5C6470);
                        chip.setTypeface(Typeface.create(
                                on ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
                    }
                }
            }
        };

        today.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Calendar now = Calendar.getInstance();
                selYear[0] = now.get(Calendar.YEAR);
                selMonth[0] = now.get(Calendar.MONTH) + 1;
                paintTitle.run();
                paintYears[0].run();
                paintMonths.run();
                scrollToYear.run();
            }
        });

        paintTitle.run();
        paintYears[0].run();
        paintMonths.run();

        styleDialog(d, root);
        root.post(scrollToYear);
        root.postDelayed(scrollToYear, 60);
    }

    /* ==================== 事件编辑 ==================== */

    public static void showEventEditor(final MainActivity act, final Prefs prefs,
                                       final EventItem existing, int selY, int selM, int selD,
                                       final Runnable onSaved) {
        final Dialog d = new Dialog(act);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);

        final ScrollView scroll = new ScrollView(act);
        scroll.setBackground(topRounded(0xFFFFFFFF, 22, act));
        scroll.setPadding(0, Ui.dp(act, 10), 0, 0);

        final LinearLayout root = Ui.column(act);
        root.setPadding(Ui.dp(act, 18), 0, Ui.dp(act, 18), Ui.dp(act, 16));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        View handle = new View(act);
        handle.setBackground(Ui.round(0xFFE3E6EA, 2, act));
        LinearLayout.LayoutParams hlp = Ui.lp(Ui.dp(act, 34), Ui.dp(act, 4));
        hlp.gravity = Gravity.CENTER_HORIZONTAL;
        hlp.bottomMargin = Ui.dp(act, 12);
        root.addView(handle, hlp);

        root.addView(Ui.medium(act, existing == null ? "新建日程"
                : "编辑" + EventItem.typeName(existing.type), 16, Ui.TXT));

        final EventItem item = existing == null ? new EventItem() : existing;
        final boolean[] isNew = {existing == null};
        final Runnable[] refresh = new Runnable[1];
        // 生日只按年重复，历史数据里若是别的周期就纠正过来
        if (item.type == EventItem.TYPE_BIRTHDAY
                && item.repeat != EventItem.REPEAT_YEARLY
                && item.repeat != EventItem.REPEAT_LUNAR_YEARLY
                && item.repeat != EventItem.REPEAT_SOLAR_LUNAR_YEARLY) {
            item.repeat = EventItem.REPEAT_YEARLY;
            item.interval = 1;
        }

        /* 类型 */
        LinearLayout typeRow = Ui.row(act);
        LinearLayout.LayoutParams trlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(act, 40));
        trlp.topMargin = Ui.dp(act, 14);
        root.addView(typeRow, trlp);
        final String[] types = {"日程", "纪念日", "生日"};
        final TextView[] typeChips = new TextView[3];
        for (int i = 0; i < 3; i++) {
            final int type = i;
            TextView chip = Ui.tv(act, types[i], 13, 0xFF5C6470);
            chip.setGravity(Gravity.CENTER);
            typeChips[i] = chip;
            LinearLayout.LayoutParams lp = Ui.lp(0, Ui.dp(act, 38), 1f);
            lp.setMargins(Ui.dp(act, 3), 0, Ui.dp(act, 3), 0);
            typeRow.addView(chip, lp);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    item.type = type;
                    if (type == EventItem.TYPE_BIRTHDAY
                            && item.repeat != EventItem.REPEAT_YEARLY
                            && item.repeat != EventItem.REPEAT_LUNAR_YEARLY
                            && item.repeat != EventItem.REPEAT_SOLAR_LUNAR_YEARLY) {
                        item.repeat = EventItem.REPEAT_YEARLY;   // 生日固定按年重复
                        item.interval = 1;
                    } else if (type != EventItem.TYPE_SCHEDULE
                            && item.repeat == EventItem.REPEAT_NONE) {
                        item.repeat = EventItem.REPEAT_YEARLY;   // 纪念日默认每年
                    } else if (type != EventItem.TYPE_BIRTHDAY
                            && item.repeat == EventItem.REPEAT_SOLAR_LUNAR_YEARLY) {
                        item.repeat = EventItem.REPEAT_YEARLY;   // 非生日不支持双历同时提醒
                    }
                    if (refresh[0] != null) refresh[0].run();
                    paintTypes(typeChips, item.type, act);
                }
            });
        }
        paintTypes(typeChips, item.type, act);

        /* 标题 */
        final EditText title = new EditText(act);
        title.setHint("标题，如：妈妈生日");
        title.setTextSize(14);
        title.setTextColor(Ui.TXT);
        title.setHintTextColor(0xFFAEB7C1);
        title.setSingleLine(true);
        title.setBackground(Ui.round(0xFFF5F7F9, 11, act));
        title.setPadding(Ui.dp(act, 13), Ui.dp(act, 10), Ui.dp(act, 13), Ui.dp(act, 10));
        title.setInputType(InputType.TYPE_CLASS_TEXT);
        if (!isNew[0]) title.setText(item.title);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(act, 14);
        root.addView(title, tlp);

        /* 日期 */
        final int[] date = {isNew[0] ? selY : item.year,
                isNew[0] ? selM : item.month,
                isNew[0] ? selD : item.day};
        item.year = date[0];
        item.month = date[1];
        item.day = date[2];
        LinearLayout dateRow = Ui.row(act);
        dateRow.setBackground(Ui.round(0xFFF5F7F9, 11, act));
        dateRow.setPadding(Ui.dp(act, 13), Ui.dp(act, 12), Ui.dp(act, 13), Ui.dp(act, 12));
        LinearLayout.LayoutParams drlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        drlp.topMargin = Ui.dp(act, 12);
        root.addView(dateRow, drlp);
        dateRow.addView(Ui.tv(act, "日期", 12.5f, 0xFF9AA2AC),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final TextView dateValue = Ui.medium(act, "", 13.5f, Ui.BLUE_DEEP);
        dateRow.addView(dateValue);
        final Runnable paintDate = new Runnable() {
            @Override
            public void run() {
                if (date[0] <= 0) {
                    boolean lunar = item.repeat == EventItem.REPEAT_LUNAR_YEARLY;
                    dateValue.setText((lunar ? "农历 " : "") + date[1] + "月" + date[2]
                            + "日（不选年份）");
                } else {
                    dateValue.setText(date[0] + "年" + date[1] + "月" + date[2] + "日  "
                            + Lunar.weekName(Lunar.dayOfWeek(date[0], date[1], date[2])));
                }
            }
        };
        paintDate.run();
        dateRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDatePicker(act, date[0], date[1], date[2],
                        item.type == EventItem.TYPE_SCHEDULE, new OnDate() {
                    @Override
                    public void onDate(int y, int m, int day) {
                        date[0] = y;
                        date[1] = m;
                        date[2] = day;
                        item.year = date[0];
                        item.month = date[1];
                        item.day = date[2];
                        if (y <= 0) {
                            /* 只选月日：默认按每年重复；已选的其它重复方式保留 */
                            if (item.repeat == EventItem.REPEAT_NONE) {
                                item.repeat = EventItem.REPEAT_YEARLY;
                                item.interval = 1;
                            }
                        }
                        paintDate.run();
                        if (refresh[0] != null) refresh[0].run();
                    }
                });
            }
        });

        /* ==================== 重复 ==================== */
        LinearLayout repeatHead = Ui.row(act);
        LinearLayout.LayoutParams rhlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rhlp.topMargin = Ui.dp(act, 16);
        root.addView(repeatHead, rhlp);
        repeatHead.addView(Ui.medium(act, "重复", 13, Ui.TXT));
        repeatHead.addView(new View(act), Ui.lp(0, 1, 1f));
        final TextView repeatSummary = Ui.tv(act, "", 11.5f, Ui.BLUE_DEEP);
        repeatSummary.setSingleLine(true);
        repeatSummary.setEllipsize(android.text.TextUtils.TruncateAt.END);
        repeatHead.addView(repeatSummary);

        /* 周期类型：3 列 × 2 行；生日可在「每年 / 农历每年」之间同时多选 */
        final int[] kinds = {EventItem.REPEAT_NONE, EventItem.REPEAT_DAILY,
                EventItem.REPEAT_WEEKLY, EventItem.REPEAT_MONTHLY,
                EventItem.REPEAT_YEARLY, EventItem.REPEAT_LUNAR_YEARLY};
        final LinearLayout kindBox = Ui.column(act);
        LinearLayout.LayoutParams kblp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        kblp.topMargin = Ui.dp(act, 9);
        root.addView(kindBox, kblp);
        final TextView[] kindChips = new TextView[kinds.length];
        for (int r = 0; r < 2; r++) {
            LinearLayout line = Ui.row(act);
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(act, 38));
            if (r > 0) llp.topMargin = Ui.dp(act, 7);
            kindBox.addView(line, llp);
            for (int c = 0; c < 3; c++) {
                final int idx = r * 3 + c;
                final int kind = kinds[idx];
                TextView chip = Ui.tv(act, EventItem.repeatName(kind), 12.5f, 0xFF5C6470);
                chip.setGravity(Gravity.CENTER);
                kindChips[idx] = chip;
                LinearLayout.LayoutParams lp = Ui.lp(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
                lp.setMargins(Ui.dp(act, 3), 0, Ui.dp(act, 3), 0);
                line.addView(chip, lp);
                chip.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (date[0] <= 0 && kind == EventItem.REPEAT_NONE) {
                            Toast.makeText(act, "不选年份时请选择一种重复方式",
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        if (item.type == EventItem.TYPE_BIRTHDAY) {
                            if (kind != EventItem.REPEAT_YEARLY
                                    && kind != EventItem.REPEAT_LUNAR_YEARLY) {
                                Toast.makeText(act, "生日只能按年重复", Toast.LENGTH_SHORT).show();
                                return;
                            }
                            /* 生日：每年 / 农历每年 可同时选中，两项都选即公历+农历都提醒 */
                            boolean solar = item.repeat == EventItem.REPEAT_YEARLY
                                    || item.repeat == EventItem.REPEAT_SOLAR_LUNAR_YEARLY;
                            boolean lunar = item.repeat == EventItem.REPEAT_LUNAR_YEARLY
                                    || item.repeat == EventItem.REPEAT_SOLAR_LUNAR_YEARLY;
                            if (kind == EventItem.REPEAT_YEARLY) {
                                if (solar && !lunar) return;   // 至少保留一种
                                solar = !solar;
                            } else {
                                if (lunar && !solar) return;
                                lunar = !lunar;
                            }
                            item.repeat = solar && lunar ? EventItem.REPEAT_SOLAR_LUNAR_YEARLY
                                    : (solar ? EventItem.REPEAT_YEARLY
                                    : EventItem.REPEAT_LUNAR_YEARLY);
                            item.interval = 1;
                            refresh[0].run();
                            return;
                        }
                        if (item.repeat == kind) return;
                        item.repeat = kind;
                        item.interval = 1;
                        if (kind == EventItem.REPEAT_WEEKLY && item.weekMask == 0) {
                            int wy = date[0] > 0 ? date[0]
                                    : Calendar.getInstance().get(Calendar.YEAR);
                            item.weekMask = 1 << EventItem.weekdayIndex(
                                    Lunar.dayOfWeek(wy, date[1], date[2]));
                        }
                        refresh[0].run();
                    }
                });
            }
        }


        /* 间隔：每 N 天 / 周 / 月 / 年 */
        final TextView birthdayHint = Ui.tv(act,
                "生日可同时选中「每年」和「农历每年」，公历与农历两个日期都会提醒", 11f, 0xFFA0A9B4);
        LinearLayout.LayoutParams bhlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bhlp.topMargin = Ui.dp(act, 7);
        root.addView(birthdayHint, bhlp);
        birthdayHint.setVisibility(View.GONE);
        final LinearLayout intervalBox = Ui.column(act);
        LinearLayout.LayoutParams ibLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ibLp.topMargin = Ui.dp(act, 11);
        root.addView(intervalBox, ibLp);
        intervalBox.addView(Ui.tv(act, "间隔", 11.5f, 0xFF9AA2AC));
        final HorizontalScrollView ihs = new HorizontalScrollView(act);
        ihs.setHorizontalScrollBarEnabled(false);
        ihs.setClipToPadding(false);
        final LinearLayout intervalStrip = Ui.row(act);
        ihs.addView(intervalStrip);
        LinearLayout.LayoutParams ihslp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(act, 34));
        ihslp.topMargin = Ui.dp(act, 6);
        intervalBox.addView(ihs, ihslp);

        /* 每周几 */
        final LinearLayout weekBox = Ui.column(act);
        LinearLayout.LayoutParams wbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wbLp.topMargin = Ui.dp(act, 11);
        root.addView(weekBox, wbLp);
        weekBox.addView(Ui.tv(act, "重复星期（可多选，至少一天）", 11.5f, 0xFF9AA2AC));
        LinearLayout weekRow = Ui.row(act);
        LinearLayout.LayoutParams wrlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(act, 36));
        wrlp.topMargin = Ui.dp(act, 6);
        weekBox.addView(weekRow, wrlp);
        final TextView[] dayChips = new TextView[7];
        for (int i = 0; i < 7; i++) {
            final int bit = i;
            TextView c = Ui.tv(act, EventItem.WEEK_CN[i], 12.5f, 0xFF6B7380);
            c.setGravity(Gravity.CENTER);
            dayChips[i] = c;
            LinearLayout.LayoutParams lp = Ui.lp(0, Ui.dp(act, 34), 1f);
            lp.setMargins(Ui.dp(act, 2), 0, Ui.dp(act, 2), 0);
            weekRow.addView(c, lp);
            c.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    item.weekMask ^= (1 << bit);
                    if (item.weekMask == 0) item.weekMask = 1 << bit;   // 至少保留一天
                    refresh[0].run();
                }
            });
        }

        refresh[0] = new Runnable() {
            @Override
            public void run() {
                // 类型
                boolean birthday = item.type == EventItem.TYPE_BIRTHDAY;
                /* 非日程（纪念日/生日）必须选年份 */
                if (!birthday && item.type != EventItem.TYPE_SCHEDULE && date[0] <= 0) {
                    date[0] = Calendar.getInstance().get(Calendar.YEAR);
                    item.repeat = EventItem.REPEAT_YEARLY;
                    paintDate.run();
                }
                boolean noYear = date[0] <= 0;
                if (noYear && item.repeat == EventItem.REPEAT_NONE) {
                    item.repeat = EventItem.REPEAT_YEARLY;
                    item.interval = 1;
                }
                boolean both = item.repeat == EventItem.REPEAT_SOLAR_LUNAR_YEARLY;
                for (int i = 0; i < kinds.length; i++) {
                    boolean on = kinds[i] == item.repeat
                            || (both && kinds[i] == EventItem.REPEAT_YEARLY)
                            || (both && kinds[i] == EventItem.REPEAT_LUNAR_YEARLY);
                    boolean allowed = noYear
                            ? kinds[i] != EventItem.REPEAT_NONE
                            : (!birthday || kinds[i] == EventItem.REPEAT_YEARLY
                            || kinds[i] == EventItem.REPEAT_LUNAR_YEARLY);
                    kindChips[i].setAlpha(allowed ? 1f : 0.34f);
                    kindChips[i].setBackground(Ui.round(on ? Ui.BLUE : 0xFFF4F6F8, 9, act));
                    kindChips[i].setTextColor(on ? 0xFFFFFFFF : 0xFF5C6470);
                    kindChips[i].setTypeface(Typeface.create(
                            on ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
                }
                boolean repeating = item.repeat != EventItem.REPEAT_NONE;
                boolean weekly = item.repeat == EventItem.REPEAT_WEEKLY;
                birthdayHint.setVisibility(birthday ? View.VISIBLE : View.GONE);
                intervalBox.setVisibility(repeating && !birthday
                        ? View.VISIBLE : View.GONE);
                weekBox.setVisibility(weekly ? View.VISIBLE : View.GONE);
                if (!repeating) {
                    repeatSummary.setText("不重复");
                    return;
                }
                // 间隔
                int[] presets = intervalPresets(item.repeat);
                String unit = EventItem.repeatUnit(item.repeat);
                intervalStrip.removeAllViews();
                final TextView[] ivChips = new TextView[presets.length];
                for (int i = 0; i < presets.length; i++) {
                    final int n = presets[i];
                    boolean on = item.interval == n;
                    String txt = n == 1 ? "每" + unit : "每 " + n + " " + unit;
                    TextView c = Ui.tv(act, txt, 11.5f, on ? 0xFFFFFFFF : 0xFF6B7380);
                    c.setGravity(Gravity.CENTER);
                    c.setSingleLine(true);
                    c.setPadding(Ui.dp(act, 10), 0, Ui.dp(act, 10), 0);
                    c.setBackground(Ui.round(on ? Ui.BLUE : 0xFFF4F6F8, 9, act));
                    ivChips[i] = c;
                    LinearLayout.LayoutParams lp = Ui.lp(
                            ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(act, 32));
                    lp.rightMargin = Ui.dp(act, 5);
                    intervalStrip.addView(c, lp);
                    c.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            item.interval = n;
                            refresh[0].run();
                        }
                    });
                }
                // 星期
                if (weekly) {
                    int wy = date[0] > 0 ? date[0]
                            : Calendar.getInstance().get(Calendar.YEAR);
                    int mask = item.weekMask == 0
                            ? 1 << EventItem.weekdayIndex(
                            Lunar.dayOfWeek(wy, date[1], date[2]))
                            : item.weekMask;
                    for (int i = 0; i < 7; i++) {
                        boolean on = (mask & (1 << i)) != 0;
                        dayChips[i].setBackground(Ui.round(on ? Ui.BLUE : 0xFFF5F7F9, 9, act));
                        dayChips[i].setTextColor(on ? 0xFFFFFFFF : 0xFF9AA2AC);
                        dayChips[i].setTypeface(Typeface.create(
                                on ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
                    }
                }
                paintDate.run();
                repeatSummary.setText(item.repeatText());
            }
        };
        refresh[0].run();

        /* 备注 */
        final EditText note = new EditText(act);
        note.setHint("备注（可选）");
        note.setTextSize(13.5f);
        note.setTextColor(Ui.TXT);
        note.setHintTextColor(0xFFAEB7C1);
        note.setBackground(Ui.round(0xFFF5F7F9, 11, act));
        note.setPadding(Ui.dp(act, 13), Ui.dp(act, 10), Ui.dp(act, 13), Ui.dp(act, 10));
        note.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        note.setMinLines(2);
        note.setGravity(Gravity.TOP);
        if (!isNew[0]) note.setText(item.note);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = Ui.dp(act, 12);
        root.addView(note, nlp);

        /* 按钮 */
        LinearLayout actions = Ui.row(act);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(act, 46));
        alp.topMargin = Ui.dp(act, 18);
        root.addView(actions, alp);

        if (!isNew[0]) {
            TextView del = Ui.tv(act, "删除", 13.5f, 0xFFE8615A);
            del.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams dlp = Ui.lp(Ui.dp(act, 64), Ui.dp(act, 44));
            dlp.gravity = Gravity.CENTER_VERTICAL;
            actions.addView(del, dlp);
            del.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    new AlertDialog.Builder(act)
                            .setTitle("删除这条" + EventItem.typeName(item.type))
                            .setMessage("确定删除「" + (item.title == null || item.title.isEmpty()
                                    ? "未命名" : item.title) + "」吗？删除后无法恢复。")
                            .setNegativeButton("取消", null)
                            .setPositiveButton("删除", new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dd, int which) {
                                    prefs.remove(item.id);
                                    if (onSaved != null) onSaved.run();
                                    d.dismiss();
                                }
                            })
                            .show();
                }
            });
        }
        actions.addView(new View(act), Ui.lp(0, 1, 1f));

        TextView cancel = Ui.tv(act, "取消", 13.5f, 0xFF7C8590);
        cancel.setGravity(Gravity.CENTER);
        cancel.setBackground(Ui.round(0xFFF4F6F8, 12, act));
        LinearLayout.LayoutParams clp = Ui.lp(Ui.dp(act, 78), ViewGroup.LayoutParams.MATCH_PARENT);
        clp.rightMargin = Ui.dp(act, 8);
        actions.addView(cancel, clp);
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                d.dismiss();
            }
        });

        final TextView save = Ui.medium(act, "保存", 13.5f, 0xFFFFFFFF);
        save.setGravity(Gravity.CENTER);
        save.setBackground(Ui.round(Ui.BLUE, 12, act));
        actions.addView(save, Ui.lp(Ui.dp(act, 84), ViewGroup.LayoutParams.MATCH_PARENT));
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String t = title.getText().toString().trim();
                if (t.isEmpty()) {
                    Toast.makeText(act, "请填写标题", Toast.LENGTH_SHORT).show();
                    return;
                }
                item.title = t;
                item.note = note.getText().toString().trim();
                item.year = date[0];
                item.month = date[1];
                item.day = date[2];
                if (item.year <= 0 && item.repeat == EventItem.REPEAT_NONE) {
                    item.repeat = EventItem.REPEAT_YEARLY;
                    item.interval = 1;
                }
                item.interval = Math.max(1, item.interval);
                if (item.repeat == EventItem.REPEAT_WEEKLY && item.weekMask == 0) {
                    item.weekMask = 1 << EventItem.weekdayIndex(
                            Lunar.dayOfWeek(item.year, item.month, item.day));
                }
                if (isNew[0]) item.id = System.currentTimeMillis();
                prefs.upsert(item);
                if (onSaved != null) onSaved.run();
                d.dismiss();
            }
        });

        styleDialog(d, scroll);
    }

    private static void paintTypes(TextView[] chips, int type, Activity a) {        for (int i = 0; i < chips.length; i++) {
            boolean sel = i == type;
            chips[i].setBackground(Ui.round(sel ? Ui.BLUE : 0xFFF4F6F8, 11, a));
            chips[i].setTextColor(sel ? 0xFFFFFFFF : 0xFF5C6470);
            chips[i].setTypeface(Typeface.create(sel ? "sans-serif-medium" : "sans-serif",
                    Typeface.NORMAL));
        }
    }

    /** 各类重复的常用间隔预设 */
    private static int[] intervalPresets(int repeat) {
        switch (repeat) {
            case EventItem.REPEAT_DAILY:
                return new int[]{1, 2, 3, 5, 7, 10, 15, 30};
            case EventItem.REPEAT_WEEKLY:
                return new int[]{1, 2, 3, 4};
            case EventItem.REPEAT_MONTHLY:
                return new int[]{1, 2, 3, 4, 6, 12};
            default:
                return new int[]{1, 2, 3, 4, 5, 10};
        }
    }

    /* ==================== 日期选择（年 / 月 / 日 都能直接点） ==================== */

    public interface OnDate {
        void onDate(int y, int m, int d);
    }

    public static void showDatePicker(final Activity act, int y0, int m0, int d0,
                                     final OnDate cb) {
        showDatePicker(act, y0, m0, d0, false, cb);
    }

    public static void showDatePicker(final Activity act, int y0, int m0, int d0,
                                     boolean allowNoYear, final OnDate cb) {
        final Dialog d = new Dialog(act);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);

        final LinearLayout root = Ui.column(act);
        root.setBackground(topRounded(0xFFFFFFFF, 22, act));
        root.setPadding(Ui.dp(act, 16), Ui.dp(act, 10), Ui.dp(act, 16), Ui.dp(act, 14));

        View handle = new View(act);
        handle.setBackground(Ui.round(0xFFE3E6EA, 2, act));
        LinearLayout.LayoutParams hlp = Ui.lp(Ui.dp(act, 34), Ui.dp(act, 4));
        hlp.gravity = Gravity.CENTER_HORIZONTAL;
        hlp.bottomMargin = Ui.dp(act, 12);
        root.addView(handle, hlp);

        final int[] sel = {y0 <= 0 ? Calendar.getInstance().get(Calendar.YEAR) : y0, m0, d0};
        final boolean[] noYear = {allowNoYear && y0 <= 0};
        final Runnable[] paintMode = new Runnable[1];
        final Runnable[] refreshMonths = new Runnable[1];
        final Runnable[] refreshDays = new Runnable[1];

        LinearLayout head = Ui.row(act);
        head.addView(Ui.medium(act, "选择日期", 15, Ui.TXT),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView today = Ui.tv(act, "今天", 12.5f, Ui.BLUE_DEEP);
        today.setPadding(Ui.dp(act, 8), Ui.dp(act, 4), Ui.dp(act, 8), Ui.dp(act, 4));
        head.addView(today);
        root.addView(head);

        final TextView bigDate = Ui.medium(act, "", 17, Ui.BLUE_DEEP);
        bigDate.setPadding(0, Ui.dp(act, 10), 0, Ui.dp(act, 4));
        root.addView(bigDate);

        final Runnable paintTitle = new Runnable() {
            @Override
            public void run() {
                if (noYear[0]) {
                    bigDate.setText(sel[1] + " 月 " + sel[2] + " 日 · 不选年份");
                } else {
                    int dow = Lunar.dayOfWeek(sel[0], sel[1], sel[2]);
                    bigDate.setText(sel[0] + " 年 " + sel[1] + " 月 " + sel[2] + " 日  "
                            + Lunar.weekName(dow));
                }
            }
        };

        /* 完整日期 / 只选月日（仅日程可用） */
        final TextView[] modeChips = new TextView[2];
        if (allowNoYear) {
            LinearLayout modeRow = Ui.row(act);
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(act, 36));
            mlp.topMargin = Ui.dp(act, 4);
            root.addView(modeRow, mlp);
            final String[] modeNames = {"按日期（含年份）", "只选月日"};
            for (int i = 0; i < 2; i++) {
                final int mode = i;
                TextView chip = Ui.tv(act, modeNames[i], 12.5f, 0xFF5C6470);
                chip.setGravity(Gravity.CENTER);
                modeChips[i] = chip;
                LinearLayout.LayoutParams lp = Ui.lp(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
                lp.setMargins(Ui.dp(act, 3), 0, Ui.dp(act, 3), 0);
                modeRow.addView(chip, lp);
                chip.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        noYear[0] = mode == 1;
                        if (paintMode[0] != null) paintMode[0].run();
                        paintTitle.run();
                        refreshDays[0].run();
                    }
                });
            }
        }

        /* 年份：可快速横向滑动到 1900—2100 的任意一年 */
        final int MIN_Y = 1900, MAX_Y = 2100;
        final HorizontalScrollView hs = new HorizontalScrollView(act);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setClipToPadding(false);
        final LinearLayout yearStrip = Ui.row(act);
        hs.addView(yearStrip);
        LinearLayout.LayoutParams hslp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(act, 42));
        hslp.topMargin = Ui.dp(act, 8);
        root.addView(hs, hslp);

        final int CHIP_W = Ui.dp(act, 62);
        final TextView[] yearChips = new TextView[MAX_Y - MIN_Y + 1];
        final Runnable[] paintYears = new Runnable[1];
        paintYears[0] = new Runnable() {
            @Override
            public void run() {
                for (int i = 0; i < yearChips.length; i++) {
                    boolean on = i + MIN_Y == sel[0];
                    TextView c = yearChips[i];
                    c.setBackground(Ui.round(on ? Ui.BLUE : 0x00000000, 9, act));
                    c.setTextColor(on ? 0xFFFFFFFF : 0xFF9AA4B0);
                    c.setTypeface(Typeface.create(on ? "sans-serif-medium" : "sans-serif",
                            Typeface.NORMAL));
                }
            }
        };
        final Runnable scrollToYear = new Runnable() {
            @Override
            public void run() {
                int idx = sel[0] - MIN_Y;
                hs.scrollTo(Math.max(0, idx * CHIP_W - (hs.getWidth() - CHIP_W) / 2), 0);
            }
        };

        paintMode[0] = new Runnable() {
            @Override
            public void run() {
                if (allowNoYear) {
                    for (int i = 0; i < 2; i++) {
                        boolean on = (i == 1) == noYear[0];
                        modeChips[i].setTextColor(on ? 0xFFFFFFFF : 0xFF5C6470);
                        modeChips[i].setBackground(Ui.round(on ? Ui.BLUE : 0xFFF4F6F8, 9, act));
                    }
                }
                hs.setVisibility(noYear[0] ? View.GONE : View.VISIBLE);
                paintTitle.run();
            }
        };
        paintMode[0].run();

        for (int y = MIN_Y; y <= MAX_Y; y++) {
            final int yy = y;
            TextView chip = Ui.tv(act, String.valueOf(y), 13.5f, 0xFF9AA4B0);
            chip.setGravity(Gravity.CENTER);
            chip.setSingleLine(true);
            yearChips[y - MIN_Y] = chip;
            yearStrip.addView(chip, Ui.lp(CHIP_W, Ui.dp(act, 38)));
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    sel[0] = yy;
                    clampDay(sel);
                    paintYears[0].run();
                    paintTitle.run();
                    refreshMonths[0].run();
                    refreshDays[0].run();
                    scrollToYear.run();
                }
            });
        }

        /* 月份 3×4 */
        final TextView[][] monthChips = new TextView[3][4];
        for (int r = 0; r < 3; r++) {
            LinearLayout line = Ui.row(act);
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(act, 40));
            if (r > 0) llp.topMargin = Ui.dp(act, 6);
            root.addView(line, llp);
            for (int c = 0; c < 4; c++) {
                final int mm = r * 4 + c + 1;
                TextView chip = Ui.tv(act, mm + "月", 12.5f, 0xFF5C6470);
                chip.setGravity(Gravity.CENTER);
                monthChips[r][c] = chip;
                LinearLayout.LayoutParams lp = Ui.lp(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
                lp.setMargins(Ui.dp(act, 3), 0, Ui.dp(act, 3), 0);
                line.addView(chip, lp);
                chip.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        sel[1] = mm;
                        clampDay(sel);
                        paintTitle.run();
                        refreshMonths[0].run();
                        refreshDays[0].run();
                    }
                });
            }
        }
        refreshMonths[0] = new Runnable() {
            @Override
            public void run() {
                for (int r = 0; r < 3; r++) {
                    for (int c = 0; c < 4; c++) {
                        boolean on = (r * 4 + c + 1) == sel[1];
                        TextView chip = monthChips[r][c];
                        chip.setBackground(Ui.round(on ? Ui.BLUE : 0xFFF4F6F8, 9, act));
                        chip.setTextColor(on ? 0xFFFFFFFF : 0xFF5C6470);
                        chip.setTypeface(Typeface.create(
                                on ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
                    }
                }
            }
        };

        /* 星期表头 */
        LinearLayout weekHead = Ui.row(act);
        LinearLayout.LayoutParams whlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(act, 22));
        whlp.topMargin = Ui.dp(act, 10);
        root.addView(weekHead, whlp);
        for (int i = 0; i < 7; i++) {
            TextView w = Ui.tv(act, String.valueOf("一二三四五六日".charAt(i)), 11f, 0xFFA5AEB8);
            w.setGravity(Gravity.CENTER);
            weekHead.addView(w, Ui.lp(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        }

        final LinearLayout dayBox = Ui.column(act);
        dayBox.setPadding(0, Ui.dp(act, 2), 0, 0);
        root.addView(dayBox, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        refreshDays[0] = new Runnable() {
            @Override
            public void run() {
                dayBox.removeAllViews();
                int offset = (Lunar.dayOfWeek(sel[0], sel[1], 1) + 6) % 7;   // 周一开头
                int days = Lunar.daysInMonth(sel[0], sel[1]);
                int rows = (offset + days + 6) / 7;
                int tY, tM, tD;
                Calendar now = Calendar.getInstance();
                tY = now.get(Calendar.YEAR);
                tM = now.get(Calendar.MONTH) + 1;
                tD = now.get(Calendar.DAY_OF_MONTH);
                for (int r = 0; r < rows; r++) {
                    LinearLayout line = Ui.row(act);
                    LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(act, 38));
                    if (r > 0) llp.topMargin = Ui.dp(act, 2);
                    dayBox.addView(line, llp);
                    for (int c = 0; c < 7; c++) {
                        final int dayNum = r * 7 + c - offset + 1;
                        TextView cell = Ui.tv(act, "", 13, Ui.TXT);
                        cell.setGravity(Gravity.CENTER);
                        LinearLayout.LayoutParams lp = Ui.lp(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
                        lp.setMargins(Ui.dp(act, 2), 0, Ui.dp(act, 2), 0);
                        line.addView(cell, lp);
                        if (dayNum < 1 || dayNum > days) continue;
                        boolean on = dayNum == sel[2];
                        boolean isToday = sel[0] == tY && sel[1] == tM && dayNum == tD;
                        cell.setText(String.valueOf(dayNum));
                        if (on) {
                            cell.setBackground(Ui.round(Ui.BLUE, 10, act));
                            cell.setTextColor(0xFFFFFFFF);
                            cell.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                        } else if (isToday) {
                            cell.setBackground(Ui.round(0xFFEAF3FF, 10, act));
                            cell.setTextColor(Ui.BLUE_DEEP);
                        } else {
                            int dow = Lunar.dayOfWeek(sel[0], sel[1], dayNum);
                            cell.setTextColor(dow == 0 || dow == 6 ? Ui.BLUE : 0xFF4C5560);
                        }
                        cell.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                sel[2] = dayNum;
                                if (cb != null) cb.onDate(noYear[0] ? 0 : sel[0],
                                        sel[1], sel[2]);
                                d.dismiss();
                            }
                        });
                    }
                }
            }
        };

        today.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Calendar now = Calendar.getInstance();
                sel[0] = now.get(Calendar.YEAR);
                sel[1] = now.get(Calendar.MONTH) + 1;
                sel[2] = now.get(Calendar.DAY_OF_MONTH);
                if (paintMode[0] != null) paintMode[0].run();
                paintTitle.run();
                paintYears[0].run();
                refreshMonths[0].run();
                refreshDays[0].run();
                scrollToYear.run();
            }
        });

        paintTitle.run();
        paintYears[0].run();
        refreshMonths[0].run();
        refreshDays[0].run();

        styleDialog(d, root);
        root.post(scrollToYear);
    }

    /** 把日截断到当月天数内（例如 2 月 30 日 → 2 月 28/29 日） */
    private static void clampDay(int[] sel) {
        int dim = Lunar.daysInMonth(sel[0], sel[1]);
        if (sel[2] > dim) sel[2] = dim;
        if (sel[2] < 1) sel[2] = 1;
    }

    /* ==================== 城市选择 ==================== */
    public static void showCityPicker(final Activity act, final Prefs prefs, final Runnable onDone) {
        int checked = 0;
        for (int i = 0; i < Prefs.CITY_NAMES.length; i++) {
            if (Prefs.CITY_NAMES[i].equals(prefs.city())) checked = i;
        }
        new AlertDialog.Builder(act)
                .setTitle("选择城市")
                .setSingleChoiceItems(Prefs.CITY_NAMES, checked, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        prefs.setCity(Prefs.CITY_NAMES[which]);
                        dialog.dismiss();
                        WeatherRepo.DAYS.clear();
                        if (onDone != null) onDone.run();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    /* ==================== 事件列表 ==================== */

    public static void showEventList(final MainActivity act, final Prefs prefs, final Runnable onChanged) {
        final Dialog d = new Dialog(act);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = Ui.column(act);
        root.setBackground(topRounded(0xFFFFFFFF, 22, act));
        root.setPadding(Ui.dp(act, 18), Ui.dp(act, 10), Ui.dp(act, 18), Ui.dp(act, 16));

        View handle = new View(act);
        handle.setBackground(Ui.round(0xFFE3E6EA, 2, act));
        LinearLayout.LayoutParams hlp = Ui.lp(Ui.dp(act, 34), Ui.dp(act, 4));
        hlp.gravity = Gravity.CENTER_HORIZONTAL;
        hlp.bottomMargin = Ui.dp(act, 12);
        root.addView(handle, hlp);

        /* 标题行：日程管理 + 总数 */
        LinearLayout head = Ui.row(act);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(Ui.medium(act, "日程管理", 17.5f, Ui.TXT),
                Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final TextView totalView = Ui.tv(act, "", 12.5f, 0xFF8B96A3);
        head.addView(totalView);
        root.addView(head);
        TextView hint = Ui.tv(act, "按分类查看，点击任意一条可编辑或删除", 11.5f, 0xFF9AA4B0);
        LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hintLp.topMargin = Ui.dp(act, 5);
        root.addView(hint, hintLp);

        /* 分类标签：全部 / 日程 / 生日 / 纪念日 */
        final String[] tabNames = {"全部", "日程", "生日", "纪念日"};
        final int[] tabTypes = {-1, EventItem.TYPE_SCHEDULE,
                EventItem.TYPE_BIRTHDAY, EventItem.TYPE_ANNIVERSARY};
        final TextView[] tabs = new TextView[tabNames.length];
        final int[] curTab = {0};
        final Runnable[] reload = new Runnable[1];
        LinearLayout tabRow = Ui.row(act);
        LinearLayout.LayoutParams tabLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(act, 38));
        tabLp.topMargin = Ui.dp(act, 12);
        root.addView(tabRow, tabLp);
        for (int i = 0; i < tabNames.length; i++) {
            final int idx = i;
            TextView tab = Ui.tv(act, tabNames[i], 13, 0xFF5C6470);
            tab.setGravity(Gravity.CENTER);
            tab.setSingleLine(true);
            tabs[i] = tab;
            LinearLayout.LayoutParams lp = Ui.lp(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            lp.setMargins(Ui.dp(act, 3), 0, Ui.dp(act, 3), 0);
            tabRow.addView(tab, lp);
            tab.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    curTab[0] = idx;
                    reload[0].run();
                }
            });
        }

        final LinearLayout list = Ui.column(act);
        Ui.MaxScrollView sc = new Ui.MaxScrollView(act);
        sc.setMaxHeightDp(430);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(act, 10);
        root.addView(sc, slp);
        sc.addView(list);

        reload[0] = new Runnable() {
            @Override
            public void run() {
                List<EventItem> all = prefs.events();
                int[] cnt = new int[3];
                for (EventItem e : all) {
                    if (e.type >= 0 && e.type < 3) cnt[e.type]++;
                }
                int[] tabCnt = {all.size(), cnt[0], cnt[2], cnt[1]};
                for (int i = 0; i < tabs.length; i++) {
                    boolean on = i == curTab[0];
                    tabs[i].setText(tabNames[i] + " " + tabCnt[i]);
                    tabs[i].setBackground(Ui.round(on ? Ui.BLUE : 0xFFF4F6F8, 11, act));
                    tabs[i].setTextColor(on ? 0xFFFFFFFF : 0xFF5C6470);
                    tabs[i].setTypeface(Typeface.create(
                            on ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
                }
                totalView.setText("共 " + all.size() + " 条");

                list.removeAllViews();
                int filter = tabTypes[curTab[0]];
                if (all.isEmpty()) {
                    TextView empty = Ui.tv(act, "还没有添加任何事件，点击右上角 + 新建", 13, 0xFFA5AEB8);
                    empty.setGravity(Gravity.CENTER);
                    empty.setPadding(0, Ui.dp(act, 48), 0, Ui.dp(act, 40));
                    list.addView(empty);
                    return;
                }
                int shown = 0;
                // 全部标签下按 日程 → 生日 → 纪念日 分组，各分类标签下只列本类
                int[] order = {EventItem.TYPE_SCHEDULE, EventItem.TYPE_BIRTHDAY,
                        EventItem.TYPE_ANNIVERSARY};
                for (int gi = 0; gi < order.length; gi++) {
                    final int type = order[gi];
                    if (filter != -1 && filter != type) continue;
                    int groupCount = 0;
                    if (filter == -1) {
                        for (EventItem e : all) if (e.type == type) groupCount++;
                        if (groupCount == 0) continue;
                        // 分组标题
                        LinearLayout sec = Ui.row(act);
                        sec.setGravity(Gravity.CENTER_VERTICAL);
                        LinearLayout.LayoutParams secLp = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(act, 30));
                        secLp.topMargin = Ui.dp(act, 4);
                        secLp.bottomMargin = Ui.dp(act, 2);
                        list.addView(sec, secLp);
                        View bar = new View(act);
                        bar.setBackground(Ui.round(EventItem.typeColor(type), 2, act));
                        sec.addView(bar, Ui.lp(Ui.dp(act, 4), Ui.dp(act, 14)));
                        TextView st = Ui.medium(act, EventItem.typeName(type) + " · " + groupCount,
                                13.5f, 0xFF4A5563);
                        LinearLayout.LayoutParams stLp = Ui.lp(0,
                                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                        stLp.leftMargin = Ui.dp(act, 8);
                        sec.addView(st, stLp);
                    }
                    for (final EventItem e : all) {
                        if (e.type != type) continue;
                        shown++;
                        LinearLayout row = Ui.row(act);
                        row.setTag("eventRow_" + e.id);
                        row.setGravity(Gravity.CENTER_VERTICAL);
                        row.setBackground(Ui.round(0xFFF6F9FC, 14, act));
                        row.setPadding(Ui.dp(act, 13), Ui.dp(act, 11),
                                Ui.dp(act, 11), Ui.dp(act, 11));
                        row.setClickable(true);
                        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT);
                        rowLp.bottomMargin = Ui.dp(act, 7);
                        list.addView(row, rowLp);

                        View dot = new View(act);
                        dot.setBackground(Ui.circle(EventItem.typeColor(e.type), act));
                        row.addView(dot, Ui.lp(Ui.dp(act, 9), Ui.dp(act, 9)));

                        LinearLayout texts = Ui.column(act);
                        LinearLayout.LayoutParams tlp = Ui.lp(0,
                                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                        tlp.leftMargin = Ui.dp(act, 11);
                        row.addView(texts, tlp);
                        TextView tt = Ui.medium(act,
                                (e.title == null || e.title.isEmpty()) ? "未命名" : e.title,
                                15f, Ui.TXT);
                        tt.setSingleLine(true);
                        tt.setEllipsize(android.text.TextUtils.TruncateAt.END);
                        texts.addView(tt);
                        String sub = e.dateText() + " · " + e.repeatText();
                        TextView mt = Ui.tv(act, sub, 11.5f, 0xFF8894A2);
                        mt.setSingleLine(true);
                        mt.setEllipsize(android.text.TextUtils.TruncateAt.END);
                        LinearLayout.LayoutParams mtlp = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT);
                        mtlp.topMargin = Ui.dp(act, 5);
                        texts.addView(mt, mtlp);

                        TextView arrow = Ui.tv(act, "›", 18, 0xFFC0C9D3);
                        LinearLayout.LayoutParams alp2 = Ui.lp(
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT);
                        alp2.leftMargin = Ui.dp(act, 6);
                        row.addView(arrow, alp2);

                        row.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                showEventEditor(act, prefs, e, act.selY, act.selM, act.selD,
                                        new Runnable() {
                                            @Override
                                            public void run() {
                                                reload[0].run();
                                                if (onChanged != null) onChanged.run();
                                            }
                                        });
                            }
                        });
                    }
                }
                if (filter != -1 && shown == 0) {
                    String name = EventItem.typeName(filter);
                    TextView empty = Ui.tv(act, "还没有" + name + "，可在「我的 → 新建日程」添加",
                            13, 0xFFA5AEB8);
                    empty.setGravity(Gravity.CENTER);
                    empty.setPadding(0, Ui.dp(act, 48), 0, Ui.dp(act, 40));
                    list.addView(empty);
                }
            }
        };
        reload[0].run();

        TextView close = Ui.medium(act, "关闭", 14f, 0xFFFFFFFF);
        close.setGravity(Gravity.CENTER);
        close.setBackground(Ui.round(Ui.BLUE, 12, act));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(act, 44));
        clp.topMargin = Ui.dp(act, 12);
        root.addView(close, clp);
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                d.dismiss();
                if (onChanged != null) onChanged.run();
            }
        });

        styleDialog(d, root);
    }

    public static void showAbout(final Activity act) {
        new AlertDialog.Builder(act)
                .setTitle("关于青历")
                .setMessage("青历 1.6.0\n\n"
                        + "· 农历日期支持 1887—2111 年，节气按天文算法推算\n"
                        + "· 黄历信息包含干支、建除十二神、二十八宿、冲煞与宜忌\n"
                        + "· 天气数据来自 Open-Meteo，可查询未来 15 天与过去 7 天\n"
                        + "· 日程支持按天 / 周 / 月 / 年重复，可设间隔与每周星期\n"
                        + "· 日程、纪念日、生日均保存在本地设备\n\n"
                        + "黄历与农历内容依据传统历法推算，仅供文化参考。")
                .setPositiveButton("知道了", null)
                .show();
    }
}
