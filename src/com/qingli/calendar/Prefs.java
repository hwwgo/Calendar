package com.qingli.calendar;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

/** 本地设置与事件存储 */
public class Prefs {

    private static final String NAME = "qingli_prefs";

    public static final String[] CITY_NAMES = {
            "北京", "上海", "广州", "深圳", "杭州", "成都", "重庆", "武汉", "西安", "南京",
            "天津", "苏州", "长沙", "郑州", "青岛", "沈阳", "大连", "厦门", "福州", "昆明",
            "贵阳", "南宁", "哈尔滨", "长春", "石家庄", "太原", "济南", "合肥", "南昌", "兰州",
            "乌鲁木齐", "拉萨", "呼和浩特", "海口", "银川", "西宁", "香港", "澳门", "台北"
    };

    public static final double[][] CITY_COORDS = {
            {39.90, 116.41}, {31.23, 121.47}, {23.13, 113.26}, {22.54, 114.06}, {30.27, 120.16},
            {30.57, 104.07}, {29.56, 106.55}, {30.59, 114.31}, {34.34, 108.94}, {32.06, 118.80},
            {39.13, 117.20}, {31.30, 120.58}, {28.23, 112.94}, {34.75, 113.63}, {36.07, 120.38},
            {41.81, 123.43}, {38.91, 121.61}, {24.48, 118.09}, {26.07, 119.30}, {25.04, 102.72},
            {26.65, 106.63}, {22.82, 108.37}, {45.80, 126.53}, {43.82, 125.32}, {38.04, 114.51},
            {37.87, 112.55}, {36.65, 117.12}, {31.82, 117.23}, {28.68, 115.86}, {36.06, 103.83},
            {43.83, 87.62}, {29.65, 91.14}, {40.84, 111.75}, {20.04, 110.32}, {38.49, 106.23},
            {36.62, 101.78}, {22.32, 114.17}, {22.20, 113.54}, {25.03, 121.57}
    };

    private final SharedPreferences sp;

    public Prefs(Context c) {
        sp = c.getApplicationContext().getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public String city() {
        return sp.getString("city", "北京");
    }

    public void setCity(String name) {
        sp.edit().putString("city", name).apply();
    }

    /** 该城市 {纬度, 经度} */
    public double[] coords() {
        String name = city();
        for (int i = 0; i < CITY_NAMES.length; i++) {
            if (CITY_NAMES[i].equals(name)) return CITY_COORDS[i];
        }
        return CITY_COORDS[0];
    }

    public boolean showLunar() {
        return sp.getBoolean("showLunar", true);
    }

    public void setShowLunar(boolean v) {
        sp.edit().putBoolean("showLunar", v).apply();
    }

    public boolean mondayFirst() {
        return sp.getBoolean("mondayFirst", true);
    }

    public void setMondayFirst(boolean v) {
        sp.edit().putBoolean("mondayFirst", v).apply();
    }

    public boolean showWeather() {
        return sp.getBoolean("showWeather", true);
    }

    public void setShowWeather(boolean v) {
        sp.edit().putBoolean("showWeather", v).apply();
    }

    public boolean showHoliday() {
        return sp.getBoolean("showHoliday", true);
    }

    public void setShowHoliday(boolean v) {
        sp.edit().putBoolean("showHoliday", v).apply();
    }

    public int accent() {
        return sp.getInt("accent", Ui.BLUE);
    }

    /* ---------------- 事件 ---------------- */

    public List<EventItem> events() {
        List<EventItem> list = new ArrayList<>();
        String raw = sp.getString("events", "");
        if (raw == null || raw.isEmpty()) return list;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                list.add(EventItem.fromJson(arr.getJSONObject(i)));
            }
        } catch (JSONException ignored) {
        }
        return list;
    }

    public void saveEvents(List<EventItem> list) {
        JSONArray arr = new JSONArray();
        for (EventItem e : list) arr.put(e.toJson());
        sp.edit().putString("events", arr.toString()).apply();
    }

    public void upsert(EventItem item) {
        List<EventItem> list = events();
        boolean replaced = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id == item.id) {
                list.set(i, item);
                replaced = true;
                break;
            }
        }
        if (!replaced) list.add(item);
        saveEvents(list);
    }

    public void remove(long id) {
        List<EventItem> list = events();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id == id) {
                list.remove(i);
                break;
            }
        }
        saveEvents(list);
    }

    public List<EventItem> eventsOn(int y, int m, int d) {
        List<EventItem> out = new ArrayList<>();
        for (EventItem e : events()) {
            if (e.matches(y, m, d)) out.add(e);
        }
        return out;
    }

    /* ---------------- 天气缓存 ---------------- */

    public void putWeather(String json) {
        sp.edit().putString("weather_json", json)
                .putLong("weather_time", System.currentTimeMillis()).apply();
    }

    public String weatherJson() {
        return sp.getString("weather_json", null);
    }

    public long weatherTime() {
        return sp.getLong("weather_time", 0);
    }

    public String weatherCity() {
        return sp.getString("weather_city", "");
    }

    public void setWeatherCity(String c) {
        sp.edit().putString("weather_city", c).apply();
    }

    /* ---------------- 桌面组件 ---------------- */

    /** 组件背景色的不透明度 0—100（0 = 完全透明，只剩文字） */
    public int widgetAlpha() {
        ensureWidgetStyle();
        return sp.getInt("widget_alpha", 50);
    }

    public void setWidgetAlpha(int v) {
        sp.edit().putInt("widget_alpha", Math.max(0, Math.min(100, v))).apply();
    }

    /** 组件背景底色（不含 alpha），默认墨蓝黑 */
    public int widgetBgColor() {
        ensureWidgetStyle();
        return sp.getInt("widget_bg_color", 0xFF18222E);
    }

    /** 从「文字透明度」时代升级过来时，重置成默认的黑色 50% 背景 */
    private void ensureWidgetStyle() {
        if (sp.contains("widget_style_v2")) return;
        sp.edit().putBoolean("widget_style_v2", true)
                .putInt("widget_alpha", 50)
                .putInt("widget_bg_color", 0xFF18222E).apply();
    }

    public void setWidgetBgColor(int c) {
        sp.edit().putInt("widget_bg_color", 0xFF000000 | (c & 0xFFFFFF)).apply();
    }
}
