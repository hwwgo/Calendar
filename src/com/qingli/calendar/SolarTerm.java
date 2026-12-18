package com.qingli.calendar;

import java.util.HashMap;

/**
 * 二十四节气（天文算法：太阳视黄经每 15° 一个节气，误差约 15 分钟，按北京时间落日期）。
 */
public final class SolarTerm {

    /** 按公历年内顺序：小寒、大寒、立春…冬至（偶数下标为「节」，奇数下标为「气」） */
    public static final String[] NAMES = {
            "小寒", "大寒", "立春", "雨水", "惊蛰", "春分", "清明", "谷雨",
            "立夏", "小满", "芒种", "夏至", "小暑", "大暑", "立秋", "处暑",
            "白露", "秋分", "寒露", "霜降", "立冬", "小雪", "大雪", "冬至"
    };

    private SolarTerm() {
    }

    /** 太阳视黄经（度，0-360） */
    static double sunLongitude(double jd) {
        double t = (jd - 2451545.0) / 36525.0;
        double l0 = 280.46646 + 36000.76983 * t + 0.0003032 * t * t;
        double m = 357.52911 + 35999.05029 * t - 0.0001537 * t * t;
        double c = (1.914602 - 0.004817 * t - 0.000014 * t * t) * Math.sin(rad(m))
                + (0.019993 - 0.000101 * t) * Math.sin(rad(2 * m))
                + 0.000289 * Math.sin(rad(3 * m));
        double trueLong = l0 + c;
        double omega = 125.04 - 1934.136 * t;
        double lambda = trueLong - 0.00569 - 0.00478 * Math.sin(rad(omega));
        return norm(lambda);
    }

    private static double rad(double d) {
        return d * Math.PI / 180.0;
    }

    private static double norm(double d) {
        d = d % 360.0;
        if (d < 0) d += 360.0;
        return d;
    }

    private static final HashMap<Integer, int[][]> CACHE = new HashMap<>();

    /**
     * 计算某公历年 24 个节气的北京时间日期，返回 [24][3] = {月, 日, 名称下标}（顺序同 NAMES）。
     */
    public static synchronized int[][] termsOfYear(int year) {
        int[][] cached = CACHE.get(year);
        if (cached != null) return cached;

        double start = Lunar.toJDN(year, 1, 1) - 0.5 - 8;
        double end = Lunar.toJDN(year, 12, 31) - 0.5 + 3;
        double step = 0.2;

        double[] target = new double[24];
        int[] foundIdx = new int[24];
        double[] foundJd = new double[24];
        for (int i = 0; i < 24; i++) {
            target[i] = norm(285.0 + 15.0 * i);
            foundIdx[i] = -1;
        }

        double prevJd = start;
        double prevLon = sunLongitude(prevJd);
        for (double jd = start + step; jd <= end; jd += step) {
            double lon = sunLongitude(jd);
            for (int i = 0; i < 24; i++) {
                if (foundIdx[i] >= 0) continue;
                double f1 = signedDiff(prevLon, target[i]);
                double f2 = signedDiff(lon, target[i]);
                if (f1 < 0 && f2 >= 0) {
                    // 二分
                    double lo = prevJd, hi = jd;
                    for (int k = 0; k < 40; k++) {
                        double mid = (lo + hi) / 2;
                        if (signedDiff(sunLongitude(mid), target[i]) < 0) lo = mid;
                        else hi = mid;
                    }
                    foundJd[i] = (lo + hi) / 2;
                    foundIdx[i] = 1;
                }
            }
            prevJd = jd;
            prevLon = lon;
        }

        int[][] result = new int[24][3];
        for (int i = 0; i < 24; i++) {
            double jdB = (foundIdx[i] > 0 ? foundJd[i] : start) + 8.0 / 24.0;
            long jdn = (long) Math.floor(jdB + 0.5);
            int[] md = Lunar.fromJDN(jdn);
            result[i][0] = md[1];
            result[i][1] = md[2];
            result[i][2] = i;
        }
        CACHE.put(year, result);
        return result;
    }

    /** lon 相对 target 的有符号差，范围 (-180,180] */
    private static double signedDiff(double lon, double target) {
        double d = norm(lon - target);
        if (d > 180) d -= 360;
        return d;
    }

    /** 某天是否为节气，返回名称，否则 null */
    public static String termNameOfDay(int y, int m, int d) {
        int[][] t = termsOfYear(y);
        for (int[] row : t) {
            if (row[0] == m && row[1] == d) return NAMES[row[2]];
        }
        return null;
    }

    /** 当月「节」（用于月份干支分界），返回 {月, 日} */
    public static int[] termDayOfMonth(int y, int m) {
        int[][] t = termsOfYear(y);
        int nameIdx = (m == 1) ? 0 : (m - 1) * 2;
        for (int[] row : t) {
            if (row[2] == nameIdx) return new int[]{row[0], row[1]};
        }
        return new int[]{m, 6};
    }

}
