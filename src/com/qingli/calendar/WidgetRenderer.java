package com.qingli.calendar;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.RemoteViews;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/** 组件的渲染与刷新：内容拼装、背景位图、每分钟走时 */
final class WidgetRenderer {

    static final String ACTION_TICK = "com.qingli.calendar.WIDGET_TICK";
    static final String ACTION_REFRESH = "com.qingli.calendar.WIDGET_REFRESH";

    private static String lastDay = "";

    private WidgetRenderer() {
    }

    static void updateAll(Context ctx) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(ctx, WidgetProvider.class));
        for (int id : ids) {
            mgr.updateAppWidget(id, build(ctx, mgr, id));
        }
        lastDay = ymd(Calendar.getInstance());
    }

    /** 只刷新时间与日期，避免整块重建 */
    static void tick(Context ctx) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(ctx, WidgetProvider.class));
        if (ids.length == 0) return;
        Calendar now = Calendar.getInstance();
        RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget_main);
        rv.setTextViewText(R.id.w_date, dateLine(now));
        for (int id : ids) {
            mgr.partiallyUpdateAppWidget(id, rv);
        }
        if (!ymd(now).equals(lastDay)) {
            updateAll(ctx);
            refreshWeatherIfStale(ctx);
        }
    }

    static RemoteViews build(Context ctx, AppWidgetManager mgr, int id) {
        Prefs prefs = new Prefs(ctx);
        float d = ctx.getResources().getDisplayMetrics().density;
        Bundle o = mgr.getAppWidgetOptions(id);
        int wdp = o != null ? o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320) : 320;
        int hdp = o != null ? o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 150) : 150;
        if (wdp <= 0) wdp = 320;
        if (hdp <= 0) hdp = 150;
        wdp = Math.min(Math.max(wdp, 280), 620);
        hdp = Math.min(Math.max(hdp, 130), 360);

        ensureWeather(ctx, prefs);

        Calendar now = Calendar.getInstance();
        int y = now.get(Calendar.YEAR);
        int m = now.get(Calendar.MONTH) + 1;
        int day = now.get(Calendar.DAY_OF_MONTH);

        RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget_main);

        /* 背景：可选颜色 + 透明度；透明度 0 时直接隐藏，只剩浮在壁纸上的文字 */
        int alpha = prefs.widgetAlpha();
        if (alpha <= 0) {
            rv.setViewVisibility(R.id.w_bg, View.GONE);
        } else {
            int base = prefs.widgetBgColor();
            int color = Color.argb(alpha * 255 / 100, Color.red(base),
                    Color.green(base), Color.blue(base));
            rv.setViewVisibility(R.id.w_bg, View.VISIBLE);
            rv.setImageViewBitmap(R.id.w_bg, WidgetArt.panel(ctx,
                    Math.round(wdp * d), Math.round(hdp * d), 22f, color));
        }

        rv.setTextViewText(R.id.w_date,
                dateLine(now));

        WeatherRepo.Day w = WeatherRepo.forDate(y, m, day);
        int type = w != null ? WeatherRepo.iconType(w.code) : 2;
        boolean isToday = (y == now.get(Calendar.YEAR) && m == now.get(Calendar.MONTH) + 1
                && day == now.get(Calendar.DAY_OF_MONTH));
        boolean night = isToday && WeatherRepo.isNightNow();
        rv.setImageViewBitmap(R.id.w_icon, WidgetArt.weather(ctx, type, Math.round(72 * d), night));

        String city = !TextUtils.isEmpty(WeatherRepo.CITY) ? WeatherRepo.CITY
                : (!TextUtils.isEmpty(prefs.city()) ? prefs.city() : "定位中");
        String weatherLine;
        String tempLine;
        if (w != null) {
            weatherLine = city + " " + Math.round(w.tmin) + "/" + Math.round(w.tmax) + "°"
                    + " 降水" + w.pop + "%";
            if (WeatherRepo.CURRENT != null) {
                String lv = WeatherRepo.windLevel(WeatherRepo.CURRENT.wind);
                weatherLine += " " + (lv.equals("微风") ? lv
                        : WeatherRepo.windName(WeatherRepo.CURRENT.windDir) + "风" + lv);
                tempLine = Math.round(WeatherRepo.CURRENT.temp) + "° "
                        + WeatherRepo.desc(WeatherRepo.CURRENT.code);
            } else {
                tempLine = Math.round(w.tmax) + "° " + WeatherRepo.desc(w.code);
            }
        } else {
            weatherLine = city + "  天气数据加载中";
            tempLine = "";
        }
        rv.setTextViewText(R.id.w_weather, weatherLine);
        rv.setTextViewText(R.id.w_temp, tempLine);

        rv.setTextViewText(R.id.w_event, eventLine(prefs, now));

        int ic = 0xFFDCE6F2;
        rv.setImageViewBitmap(R.id.w_loc, WidgetArt.pin(ctx, Math.round(13 * d), ic));
        rv.setImageViewBitmap(R.id.w_ev, WidgetArt.calendar(ctx, Math.round(13 * d), ic));

        Intent open = new Intent(ctx, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        PendingIntent openPi = PendingIntent.getActivity(ctx, 100, open, flags);

        rv.setOnClickPendingIntent(R.id.w_content, openPi);
        rv.setOnClickPendingIntent(R.id.w_bg, openPi);
        return rv;
    }

    /** 日期行：12月14日 周一 冬月初六 子时 */
    static String dateLine(Calendar now) {
        int y = now.get(Calendar.YEAR);
        int m = now.get(Calendar.MONTH) + 1;
        int d = now.get(Calendar.DAY_OF_MONTH);
        int hour = now.get(Calendar.HOUR_OF_DAY);
        String lunar = Almanac.of(y, m, d).lunar.md();
        String shi = Lunar.ZHI[((hour + 1) / 2) % 12] + "时";
        return m + "月" + d + "日 " + Lunar.weekName(Lunar.dayOfWeek(y, m, d))
                + " " + lunar + " " + shi;
    }

    /** 今天这一格显示什么：私人日程优先，其次农历节日（含节气），最后公众日程 */
    static String eventOf(Prefs prefs, int y, int m, int d) {
        List<String> all = eventsOf(prefs, y, m, d);
        return all.isEmpty() ? "无" : all.get(0);
    }

    /**
     * 当天要显示的全部条目，按 私人日程 > 农历节日/节气/传统节日 > 公众日程 排序，全部保留
     */
    static List<String> eventsOf(Prefs prefs, int y, int m, int d) {
        List<String> out = new java.util.ArrayList<>();
        for (EventItem it : prefs.eventsOn(y, m, d)) {
            if (it != null && !TextUtils.isEmpty(it.title)) out.add(it.title);
        }
        out.addAll(Holiday.lunarEvents(y, m, d));
        out.addAll(Holiday.publicEvents(y, m, d));
        return out;
    }

    /** 一天的显示文本：标签:条目1 条目2 …；没有条目返回空串 */
    private static String dayPart(Prefs prefs, Calendar c) {
        int y = c.get(Calendar.YEAR);
        int m = c.get(Calendar.MONTH) + 1;
        int d = c.get(Calendar.DAY_OF_MONTH);
        List<String> evs = eventsOf(prefs, y, m, d);
        if (evs.isEmpty()) return "";
        return join(evs, " ");
    }

    /**
     * 未来 5 天（今天起含今天）内的日程：取最近的有内容的至多 3 天；
     * 每天内按 私人日程 > 农历节日 > 公众日程 顺序全部显示；5 天内都没有才显示「无」
     */
    static String eventLine(Prefs prefs, Calendar now) {
        String[] labels = {"今天", "明天", "后天"};
        java.util.List<String> parts = new java.util.ArrayList<>();
        Calendar c = (Calendar) now.clone();
        for (int i = 0; i < 5 && parts.size() < 3; i++) {
            int y = c.get(Calendar.YEAR);
            int m = c.get(Calendar.MONTH) + 1;
            int d = c.get(Calendar.DAY_OF_MONTH);
            String ev = dayPart(prefs, c);
            if (!ev.isEmpty()) {
                String label = i < labels.length ? labels[i]
                        : Lunar.weekName(Lunar.dayOfWeek(y, m, d));
                parts.add(label + ":" + ev);
            }
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        if (parts.isEmpty()) return "无";
        return join(parts, "  ");
    }

    private static String join(java.util.List<String> list, String sep) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(sep);
            sb.append(list.get(i));
        }
        return sb.toString();
    }

    /** 组件进程里静态天气可能为空：先从本地缓存恢复 */
    private static void ensureWeather(Context ctx, Prefs prefs) {
        if (!WeatherRepo.DAYS.isEmpty()) return;
        String json = prefs.weatherJson();
        if (json != null) WeatherRepo.parse(json, prefs.city());
    }

    static void refreshWeatherIfStale(Context ctx) {
        Prefs prefs = new Prefs(ctx);
        long age = System.currentTimeMillis() - prefs.weatherTime();
        if (age < 30 * 60 * 1000L) return;
        WeatherRepo.load(ctx, false, new WeatherRepo.Callback() {
            @Override
            public void onDone(boolean ok) {
                if (ok) updateAll(ctx);
            }
        });
    }

    static void schedule(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        long now = System.currentTimeMillis();
        /* 对齐到下一个 30 秒整点，走时看不出跳秒 */
        long next = now + 30_000L - (now % 30_000L);
        PendingIntent pi = PendingIntent.getBroadcast(ctx, 1,
                new Intent(ctx, WidgetProvider.class).setAction(ACTION_TICK),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        /* 原先用 am.set()（非精确、非唤醒）：息屏/Doze 下会被合并延后十几分钟，
           组件上的时间就「冻住」了。改成精确 + 允许待机唤醒，息屏也按点走 */
        try {
            if (android.os.Build.VERSION.SDK_INT >= 31) {
                if (am.canScheduleExactAlarms()) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi);
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi);
                }
            } else if (android.os.Build.VERSION.SDK_INT >= 23) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi);
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, next, pi);
            }
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi);
        }
    }

    static void cancel(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = PendingIntent.getBroadcast(ctx, 1,
                new Intent(ctx, WidgetProvider.class).setAction(ACTION_TICK),
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pi != null) am.cancel(pi);
    }

    private static String ymd(Calendar c) {
        return String.format(Locale.US, "%04d%02d%02d",
                c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    }
}
