package com.qingli.calendar;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

/** 天气数据（Open-Meteo 免费接口，含未来 15 天与过去 7 天） */
public class WeatherRepo {

    public static class Day {
        public String date;
        public int code;
        public double tmax, tmin;
        public int pop;
        /** 日最大风速 / 主导风向；旧缓存没有时为 -1 */
        public double wind = -1, windDir = -1;
    }

    /** 某个整点的天气 */
    public static class Hour {
        public String time;   // 2027-07-31T14:00
        public int code;
        public double temp, wind;
        /** 风向角度；旧缓存里没有时是 -1 */
        public double windDir = -1;
        public int pop;
        /** 1 白天 / 0 夜晚；旧缓存没有该字段时为 -1 */
        public int isDay = -1;
    }

    /** 15 分钟降水桶（用于未来 2 小时降雨强度图） */
    public static class RainPoint {
        public String time;   // 2026-12-16T08:15
        public float precip;  // 该 15 分钟降水量 mm
    }

    public static class Current {
        public double temp, feels, wind, windDir, humidity;
        /** 海平面气压 hPa；旧缓存没有时为 0 */
        public double pressure;
        public int code;
        /** 1 白天 / 0 夜晚；旧缓存没有该字段时为 -1 */
        public int isDay = -1;
    }

    public static final List<Day> DAYS = new ArrayList<>();
    public static final List<Hour> HOURS = new ArrayList<>();
    public static final List<RainPoint> MIN15 = new ArrayList<>();
    public static Current CURRENT;
    public static String CITY = "";
    public static boolean LOADING = false;
    private static long lastAttempt = 0;

    public interface Callback {
        void onDone(boolean ok);
    }

    public static void load(final Context ctx, final boolean force, final Callback cb) {
        final Prefs prefs = new Prefs(ctx);
        final String city = prefs.city();
        long age = System.currentTimeMillis() - prefs.weatherTime();
        String cached = prefs.weatherJson();
        if (!force && cached != null && age < 30 * 60 * 1000L && city.equals(prefs.weatherCity())) {
            if (parse(cached, city) && !HOURS.isEmpty() && !MIN15.isEmpty()
                    && cacheHasFullRange()) {
                if (cb != null) cb.onDone(true);
                return;
            }
            /* 老缓存里没有逐小时数据：先让界面用已有日数据渲染，同时继续联网补一份 */
        }
        if (LOADING) return;
        if (!force && System.currentTimeMillis() - lastAttempt < 15000) return;
        LOADING = true;
        lastAttempt = System.currentTimeMillis();
        final double[] c = prefs.coords();
        new Thread(new Runnable() {
            @Override
            public void run() {
                boolean ok = false;
                try {
                    String url = String.format(java.util.Locale.US,
                            "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f"
                                    + "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,wind_speed_10m_max,wind_direction_10m_dominant"
                                    + "&current=temperature_2m,apparent_temperature,relative_humidity_2m,wind_speed_10m,wind_direction_10m,weather_code,is_day,pressure_msl"
                                    + "&hourly=temperature_2m,precipitation_probability,weather_code,wind_speed_10m,wind_direction_10m,is_day"
                                    + "&minutely_15=precipitation"
                                    + "&timezone=%s&past_days=7&forecast_days=16",
                            c[0], c[1], URLEncoder.encode("Asia/Shanghai", "UTF-8"));
                    String body = httpGet(url);
                    if (body != null && parse(body, city)) {
                        prefs.putWeather(body);
                        prefs.setWeatherCity(city);
                        ok = true;
                    }
                } catch (Exception e) {
                    Log.w("WeatherRepo", "fetch failed", e);
                }
                LOADING = false;
                final boolean result = ok;
                if (cb != null) {
                    new Handler(Looper.getMainLooper()).post(new Runnable() {
                        @Override
                        public void run() {
                            cb.onDone(result);
                        }
                    });
                }
            }
        }).start();
    }

    /** 接口最多返回今天起 16 天（含今天），需要至少昨天、今天和未来 15 天 */
    private static boolean cacheHasFullRange() {
        java.util.Calendar cal = java.util.Calendar.getInstance(
                java.util.TimeZone.getTimeZone("Asia/Shanghai"));
        int ty = cal.get(java.util.Calendar.YEAR);
        int tm = cal.get(java.util.Calendar.MONTH) + 1;
        int td = cal.get(java.util.Calendar.DAY_OF_MONTH);
        cal.add(java.util.Calendar.DAY_OF_MONTH, -1);
        String yest = String.format(java.util.Locale.US, "%04d-%02d-%02d",
                cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1,
                cal.get(java.util.Calendar.DAY_OF_MONTH));
        String today = String.format(java.util.Locale.US, "%04d-%02d-%02d", ty, tm, td);
        int yi = -1, ti = -1;
        for (int i = 0; i < DAYS.size(); i++) {
            if (today.equals(DAYS.get(i).date)) ti = i;
            if (yest.equals(DAYS.get(i).date)) yi = i;
        }
        return yi >= 0 && ti >= 0 && DAYS.size() - ti - 1 >= 15;
    }

    private static String httpGet(String url) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("User-Agent", "QingLi/1.0");
            if (conn.getResponseCode() != 200) return null;
            StringBuilder sb = new StringBuilder();
            BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();
            return sb.toString();
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    public static synchronized boolean parse(String body, String city) {
        try {
            JSONObject root = new JSONObject(body);
            JSONObject daily = root.optJSONObject("daily");
            if (daily == null) return false;
            JSONArray time = daily.getJSONArray("time");
            JSONArray code = daily.optJSONArray("weather_code");
            JSONArray tmax = daily.optJSONArray("temperature_2m_max");
            JSONArray tmin = daily.optJSONArray("temperature_2m_min");
            JSONArray pop = daily.optJSONArray("precipitation_probability_max");
            JSONArray dwind = daily.optJSONArray("wind_speed_10m_max");
            JSONArray ddir = daily.optJSONArray("wind_direction_10m_dominant");
            List<Day> list = new ArrayList<>();
            for (int i = 0; i < time.length(); i++) {
                Day d = new Day();
                d.date = time.getString(i);
                d.code = code != null ? code.optInt(i, 0) : 0;
                d.tmax = tmax != null ? tmax.optDouble(i, 0) : 0;
                d.tmin = tmin != null ? tmin.optDouble(i, 0) : 0;
                d.pop = pop != null ? pop.optInt(i, 0) : 0;
                d.wind = dwind != null && !dwind.isNull(i) ? dwind.optDouble(i, -1) : -1;
                d.windDir = ddir != null && !ddir.isNull(i) ? ddir.optDouble(i, -1) : -1;
                list.add(d);
            }
            JSONObject hourly = root.optJSONObject("hourly");
            List<Hour> hours = new ArrayList<>();
            if (hourly != null) {
                JSONArray ht = hourly.optJSONArray("time");
                JSONArray hc = hourly.optJSONArray("weather_code");
                JSONArray htemp = hourly.optJSONArray("temperature_2m");
                JSONArray hpop = hourly.optJSONArray("precipitation_probability");
                JSONArray hwind = hourly.optJSONArray("wind_speed_10m");
                JSONArray hdir = hourly.optJSONArray("wind_direction_10m");
                JSONArray hday = hourly.optJSONArray("is_day");
                if (ht != null) {
                    for (int i = 0; i < ht.length(); i++) {
                        String ts = ht.optString(i, "");
                        if (ts.length() < 13) continue;   // 只留整点
                        Hour h = new Hour();
                        h.time = ts;
                        h.code = hc != null ? hc.optInt(i, 0) : 0;
                        h.temp = htemp != null ? htemp.optDouble(i, 0) : 0;
                        h.pop = hpop != null && !hpop.isNull(i) ? hpop.optInt(i, 0) : 0;
                        h.wind = hwind != null ? hwind.optDouble(i, 0) : 0;
                        h.windDir = hdir != null && !hdir.isNull(i) ? hdir.optDouble(i, -1) : -1;
                        h.isDay = hday != null && !hday.isNull(i) ? hday.optInt(i, -1) : -1;
                        hours.add(h);
                    }
                }
            }

            JSONObject min15 = root.optJSONObject("minutely_15");
            List<RainPoint> rains = new ArrayList<>();
            if (min15 != null) {
                JSONArray rt = min15.optJSONArray("time");
                JSONArray rp = min15.optJSONArray("precipitation");
                if (rt != null && rp != null) {
                    int n = Math.min(rt.length(), rp.length());
                    for (int i = 0; i < n; i++) {
                        RainPoint r = new RainPoint();
                        r.time = rt.optString(i, "");
                        r.precip = (float) rp.optDouble(i, 0);
                        if (r.time.length() >= 16) rains.add(r);
                    }
                }
            }

            JSONObject cur = root.optJSONObject("current");
            Current cc = new Current();
            if (cur != null) {
                cc.temp = cur.optDouble("temperature_2m", 0);
                cc.feels = cur.optDouble("apparent_temperature", 0);
                cc.humidity = cur.optDouble("relative_humidity_2m", 0);
                cc.wind = cur.optDouble("wind_speed_10m", 0);
                cc.windDir = cur.optDouble("wind_direction_10m", 0);
                cc.code = cur.optInt("weather_code", 0);
                cc.isDay = cur.has("is_day") ? cur.optInt("is_day", 1) : -1;
                cc.pressure = cur.optDouble("pressure_msl", 0);
            }
            DAYS.clear();
            DAYS.addAll(list);
            HOURS.clear();
            HOURS.addAll(hours);
            MIN15.clear();
            MIN15.addAll(rains);
            CURRENT = cc;
            CITY = city;
            return !DAYS.isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    /** 从现在这个整点开始的 count 个小时 */
    public static List<Hour> upcomingHours(int count) {
        List<Hour> out = new ArrayList<>();
        if (HOURS.isEmpty()) return out;
        /* 接口按北京时间返回整点，这里也用同一时区取“当前整点”，避免设备时区不同时错位 */
        java.util.Calendar cal = java.util.Calendar.getInstance(
                java.util.TimeZone.getTimeZone("Asia/Shanghai"));
        String key = String.format(java.util.Locale.US, "%04d-%02d-%02dT%02d:00",
                cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1,
                cal.get(java.util.Calendar.DAY_OF_MONTH),
                cal.get(java.util.Calendar.HOUR_OF_DAY));
        int start = -1;
        for (int i = 0; i < HOURS.size(); i++) {
            if (HOURS.get(i).time.compareTo(key) >= 0) {
                start = i;
                break;
            }
        }
        if (start < 0) return out;
        for (int i = start; i < HOURS.size() && out.size() < count; i++) out.add(HOURS.get(i));
        return out;
    }

    public static Day forDate(int y, int m, int d) {
        String key = String.format(java.util.Locale.US, "%04d-%02d-%02d", y, m, d);
        for (Day day : DAYS) {
            if (key.equals(day.date)) return day;
        }
        return null;
    }

    public static boolean hasData() {
        return !DAYS.isEmpty();
    }

    /** 天气代码是否属于降雨（含阵雨、雷阵雨，不含纯雪） */
    public static boolean isRainyCode(int code) {
        return (code >= 51 && code <= 67) || (code >= 80 && code <= 82) || code >= 95;
    }

    /**
     * 从当前 15 分钟桶开始的 count 个降水量（mm/15min），
     * 不足或没有数据时返回比 count 短的数组或空数组
     */
    public static float[] next15Precip(int count) {
        if (MIN15.isEmpty() || count <= 0) return new float[0];
        java.util.Calendar cal = java.util.Calendar.getInstance(
                java.util.TimeZone.getTimeZone("Asia/Shanghai"));
        int minute = cal.get(java.util.Calendar.MINUTE);
        cal.set(java.util.Calendar.MINUTE, (minute / 15) * 15);
        cal.set(java.util.Calendar.SECOND, 0);
        cal.set(java.util.Calendar.MILLISECOND, 0);
        String key = String.format(java.util.Locale.US, "%04d-%02d-%02dT%02d:%02d",
                cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1,
                cal.get(java.util.Calendar.DAY_OF_MONTH),
                cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE));
        int idx = -1;
        for (int i = 0; i < MIN15.size(); i++) {
            if (MIN15.get(i).time.compareTo(key) >= 0) {
                idx = i;
                break;
            }
        }
        if (idx < 0) return new float[0];
        int n = Math.min(count, MIN15.size() - idx);
        float[] out = new float[n];
        for (int i = 0; i < n; i++) out[i] = MIN15.get(idx + i).precip;
        return out;
    }

    /** 当前是否正在下雨：当前天气是雨，或当前 15 分钟有可测降水 */
    public static boolean isRainingNow() {
        if (CURRENT != null && isRainyCode(CURRENT.code)) return true;
        float[] now = next15Precip(1);
        return now.length > 0 && now[0] > 0.02f;
    }

    public static String desc(int code) {
        if (code == 0) return "晴";
        if (code == 1) return "少云";
        if (code == 2) return "多云";
        if (code == 3) return "阴";
        if (code == 45 || code == 48) return "雾";
        if (code == 51 || code == 53 || code == 55) return "小雨";
        if (code == 56 || code == 57) return "冻雨";
        if (code == 61) return "小雨";
        if (code == 63) return "中雨";
        if (code == 65) return "大雨";
        if (code == 66 || code == 67) return "冻雨";
        if (code == 71) return "小雪";
        if (code == 73) return "中雪";
        if (code == 75 || code == 77) return "大雪";
        if (code == 80 || code == 81) return "阵雨";
        if (code == 82) return "暴雨";
        if (code == 85 || code == 86) return "阵雪";
        if (code == 95) return "雷阵雨";
        if (code == 96 || code == 99) return "雷暴冰雹";
        return "多云";
    }

    /** 当前是否夜晚：优先用接口返回的 is_day，旧缓存按北京时间 18:00—06:00 估算 */
    public static boolean isNightNow() {
        if (CURRENT != null && CURRENT.isDay >= 0) return CURRENT.isDay == 0;
        java.util.Calendar cal = java.util.Calendar.getInstance(
                java.util.TimeZone.getTimeZone("Asia/Shanghai"));
        int h = cal.get(java.util.Calendar.HOUR_OF_DAY);
        return h < 6 || h >= 18;
    }

    /** 0 晴 1 多云 2 阴 3 雨 4 雪 5 雷 6 雾 */
    public static int iconType(int code) {
        if (code == 0 || code == 1) return 0;
        if (code == 2) return 1;
        if (code == 3) return 2;
        if ((code >= 51 && code <= 67) || (code >= 80 && code <= 82)) return 3;
        if ((code >= 71 && code <= 77) || code == 85 || code == 86) return 4;
        if (code >= 95) return 5;
        if (code == 45 || code == 48) return 6;
        return 1;
    }

    /** 风向：0° 北、90° 东，八方位 */
    public static String windName(double deg) {
        String[] names = {"北", "东北", "东", "东南", "南", "西南", "西", "西北"};
        int i = (int) Math.round(((deg % 360 + 360) % 360) / 45.0) % 8;
        return names[i];
    }

    public static String windLevel(double kmh) {
        if (kmh < 1) return "微风";
        if (kmh < 12) return "2级";
        if (kmh < 20) return "3级";
        if (kmh < 29) return "4级";
        if (kmh < 39) return "5级";
        if (kmh < 50) return "6级";
        return "7级+";
    }

}
