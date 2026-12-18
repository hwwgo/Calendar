package com.qingli.calendar;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.List;

/** 我的：个人设置与事件管理 */
public final class PageProfile {

    private PageProfile() {
    }

    public static ScrollView build(MainActivity a) {
        ScrollView s = new ScrollView(a);
        s.setBackgroundColor(0xFFF8F9FB);
        LinearLayout c = Ui.column(a);
        c.setPadding(Ui.dp(a, 12), Ui.dp(a, 12), Ui.dp(a, 12), Ui.dp(a, 24));
        s.addView(c, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return s;
    }

    public static void render(final MainActivity a, ScrollView s) {
        final Prefs prefs = a.prefs;
        LinearLayout c = (LinearLayout) s.getChildAt(0);
        c.removeAllViews();

        /* 头部 */
        LinearLayout head = PageAlmanac.card(a);
        PageAlmanac.addCard(c, head);
        LinearLayout top = Ui.row(a);
        TextView avatar = Ui.medium(a, "历", 22, 0xFFFFFFFF);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(Ui.round(Ui.BLUE, 26, a));
        top.addView(avatar, Ui.lp(Ui.dp(a, 52), Ui.dp(a, 52)));

        LinearLayout info = Ui.column(a);
        LinearLayout.LayoutParams ilp = Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ilp.leftMargin = Ui.dp(a, 12);
        top.addView(info, ilp);
        info.addView(Ui.medium(a, "青历 · 万年历", 17.5f, Ui.TXT));
        List<EventItem> all = prefs.events();
        int birthday = 0, anniversary = 0;
        for (EventItem e : all) {
            if (e.type == EventItem.TYPE_BIRTHDAY) birthday++;
            else if (e.type == EventItem.TYPE_ANNIVERSARY) anniversary++;
        }
        TextView sub = Ui.tv(a, "日程 " + (all.size() - birthday - anniversary)
                + " · 纪念日 " + anniversary + " · 生日 " + birthday, 12.5f, 0xFF919BA7);
        LinearLayout.LayoutParams slp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(a, 5);
        info.addView(sub, slp);
        head.addView(top);

        /* 日历设置 */
        c.addView(sectionTitle(a, "日历设置"));
        LinearLayout settings = PageAlmanac.card(a);
        PageAlmanac.addCard(c, settings);
        settings.addView(switchRow(a, "显示农历", "日期下方显示农历与节日",
                prefs.showLunar(), new SwitchListener() {
                    @Override
                    public void onChanged(boolean v) {
                        prefs.setShowLunar(v);
                        a.refreshLater();
                    }
                }, true));
        settings.addView(switchRow(a, "显示节日与节气", "在宫格中标注节日、节气",
                prefs.showHoliday(), new SwitchListener() {
                    @Override
                    public void onChanged(boolean v) {
                        prefs.setShowHoliday(v);
                        a.refreshLater();
                    }
                }, true));
        settings.addView(switchRow(a, "显示天气", "在日期卡片下方显示当天天气",
                prefs.showWeather(), new SwitchListener() {
                    @Override
                    public void onChanged(boolean v) {
                        prefs.setShowWeather(v);
                        if (v) a.loadWeather();
                        a.refreshLater();
                    }
                }, true));
        settings.addView(navRow(a, "每周起始", prefs.mondayFirst() ? "周一" : "周日", false,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        prefs.setMondayFirst(!prefs.mondayFirst());
                        a.refreshLater();
                    }
                }));
        settings.addView(navRow(a, "桌面组件", widgetStyle(prefs), true,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.startActivity(new android.content.Intent(a, WidgetConfigActivity.class));
                    }
                }));
        TextView widgetTip = Ui.tv(a,
                "长按桌面空白处 → 小部件 → 青历；背景颜色与透明度在弹窗里调", 11.5f, 0xFF9AA3AD);
        LinearLayout.LayoutParams wtlp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        wtlp.topMargin = Ui.dp(a, 2);
        wtlp.bottomMargin = Ui.dp(a, 10);
        settings.addView(widgetTip, wtlp);

        settings.addView(navRow(a, "天气城市", prefs.city(), true,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Pickers.showCityPicker(a, prefs, new Runnable() {
                            @Override
                            public void run() {
                                WeatherRepo.load(a, true, new WeatherRepo.Callback() {
                                    @Override
                                    public void onDone(boolean ok) {
                                        a.refresh();
                                    }
                                });
                            }
                        });
                    }
                }));

        /* 事件 */
        c.addView(sectionTitle(a, "我的事件"));
        LinearLayout events = PageAlmanac.card(a);
        PageAlmanac.addCard(c, events);
        events.addView(navRow(a, "日程管理", all.size() + " 条", true, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Pickers.showEventList(a, prefs, new Runnable() {
                    @Override
                    public void run() {
                        a.refresh();
                    }
                });
            }
        }));
        events.addView(navRow(a, "备份到本地文件", "日程 · 纪念日 · 生日", true,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        android.content.Intent it = new android.content.Intent(
                                android.content.Intent.ACTION_CREATE_DOCUMENT);
                        it.addCategory(android.content.Intent.CATEGORY_OPENABLE);
                        it.setType("application/json");
                        it.putExtra(android.content.Intent.EXTRA_TITLE,
                                "青历备份-" + new java.text.SimpleDateFormat("yyyyMMdd-HHmm",
                                        java.util.Locale.CHINA).format(new java.util.Date()) + ".json");
                        try {
                            a.startActivityForResult(it, MainActivity.REQ_EXPORT);
                        } catch (Exception e) {
                            new android.app.AlertDialog.Builder(a)
                                    .setTitle("无法打开文件保存器")
                                    .setMessage("请确认设备上有文件管理器后再试。")
                                    .setPositiveButton("知道了", null).show();
                        }
                    }
                }));
        events.addView(navRow(a, "导入本地备份", "青历备份 .json", true, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickImportFile(a, MainActivity.REQ_IMPORT_LOCAL);
            }
        }));
        events.addView(navRow(a, "导入中华万年历备份", "ecalendarTableData .txt", true,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        pickImportFile(a, MainActivity.REQ_IMPORT);
                    }
                }));
        events.addView(navRow(a, "新建日程 / 纪念日 / 生日", "", true, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                a.showEventEditor(null);
            }
        }));

        /* 关于 */
        c.addView(sectionTitle(a, "关于"));
        LinearLayout about = PageAlmanac.card(a);
        PageAlmanac.addCard(c, about);
        about.addView(navRow(a, "关于青历", "1.6.0", true, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Pickers.showAbout(a);
            }
        }));
        about.addView(navRow(a, "数据说明", "农历 1887—2111 · 天气 Open-Meteo", false, null));

        TextView foot = Ui.tv(a, "农历、节气与黄历按传统历法推算，仅供文化参考", 11, 0xFFADB5BF);
        foot.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flp.topMargin = Ui.dp(a, 4);
        c.addView(foot, flp);
    }

    private static void pickImportFile(MainActivity a, int req) {
        android.content.Intent it = new android.content.Intent(
                android.content.Intent.ACTION_OPEN_DOCUMENT);
        it.addCategory(android.content.Intent.CATEGORY_OPENABLE);
        it.setType("*/*");
        try {
            a.startActivityForResult(it, req);
        } catch (Exception e) {
            new android.app.AlertDialog.Builder(a)
                    .setTitle("无法打开文件选择器")
                    .setMessage("请确认设备上有文件管理器后再试。")
                    .setPositiveButton("知道了", null).show();
        }
    }

    private static TextView sectionTitle(MainActivity a, String text) {
        TextView t = Ui.tv(a, text, 12.5f, 0xFF98A1AC);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Ui.dp(a, 6);
        lp.topMargin = Ui.dp(a, 3);
        lp.bottomMargin = Ui.dp(a, 7);
        t.setLayoutParams(lp);
        return t;
    }

    private interface SwitchListener {
        void onChanged(boolean v);
    }

    private static View switchRow(MainActivity a, String title, String sub, boolean checked,
                                  final SwitchListener listener, boolean divider) {
        LinearLayout row = Ui.row(a);
        row.setPadding(0, Ui.dp(a, 12), 0, Ui.dp(a, 12));
        LinearLayout texts = Ui.column(a);
        row.addView(texts, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        texts.addView(Ui.tv(a, title, 14.5f, Ui.TXT));
        TextView s = Ui.tv(a, sub, 12, 0xFF9DA7B2);
        LinearLayout.LayoutParams slp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(a, 3);
        texts.addView(s, slp);
        Switch sw = new Switch(a);
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                listener.onChanged(isChecked);
            }
        });
        row.addView(sw);
        if (!divider) return row;
        LinearLayout wrap = Ui.column(a);
        wrap.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        wrap.addView(divider(a));
        return wrap;
    }

    private static View navRow(MainActivity a, String title, String value, boolean divider,
                               View.OnClickListener click) {
        LinearLayout row = Ui.row(a);
        row.setPadding(0, Ui.dp(a, 15), 0, Ui.dp(a, 15));
        row.addView(Ui.tv(a, title, 14.5f, Ui.TXT), Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (value != null && !value.isEmpty()) {
            TextView v = Ui.tv(a, value, 13, 0xFF939DAA);
            LinearLayout.LayoutParams vlp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            vlp.rightMargin = Ui.dp(a, 4);
            row.addView(v, vlp);
        }
        if (click != null) {
            Ui.Icon arrow = new Ui.Icon(a, Ui.Icon.CHEVRON_RIGHT);
            arrow.setColor(0xFFC0C7D0);
            arrow.setStroke(1.5f);
            row.addView(arrow, Ui.lp(Ui.dp(a, 13), Ui.dp(a, 13)));
            row.setOnClickListener(click);
        }
        if (!divider) return row;
        LinearLayout wrap = Ui.column(a);
        wrap.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        wrap.addView(divider(a));
        return wrap;
    }

    /** 「黑色 · 50%」这样的组件样式摘要 */
    private static String widgetStyle(Prefs prefs) {
        int c = prefs.widgetBgColor() & 0xFFFFFF;
        String name = c == 0x18222E ? "黑色" : c == 0x1E4F86 ? "蓝色" : "自定义";
        return name + " · " + prefs.widgetAlpha() + "%";
    }

    private static View divider(MainActivity a) {
        View v = new View(a);
        v.setBackgroundColor(0xFFF4F5F7);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 0.7f));
        v.setLayoutParams(lp);
        return v;
    }
}
