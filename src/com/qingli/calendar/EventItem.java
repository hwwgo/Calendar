package com.qingli.calendar;

import org.json.JSONException;
import org.json.JSONObject;

/** 日程 / 纪念日 / 生日 */
public class EventItem {

    public static final int TYPE_SCHEDULE = 0;
    public static final int TYPE_ANNIVERSARY = 1;
    public static final int TYPE_BIRTHDAY = 2;

    /* 重复类型 */
    public static final int REPEAT_NONE = 0;
    public static final int REPEAT_DAILY = 1;
    public static final int REPEAT_WEEKLY = 2;
    public static final int REPEAT_MONTHLY = 3;
    public static final int REPEAT_YEARLY = 4;
    public static final int REPEAT_LUNAR_YEARLY = 5;
    /** 生日同时按新历（公历）和农历每年提醒，两条日期都出现 */
    public static final int REPEAT_SOLAR_LUNAR_YEARLY = 6;

    /** 兼容旧版本存储：1 = 公历每年，2 = 农历每年 */
    private static final int LEGACY_SOLAR = 1;
    private static final int LEGACY_LUNAR = 2;

    public long id;
    public int type = TYPE_SCHEDULE;
    public String title = "";
    public int year, month, day;
    public String note = "";
    public int repeat = REPEAT_NONE;
    /** 间隔：每 N 天 / 周 / 月 / 年 */
    public int interval = 1;
    /** 每周重复的星期组合：bit0=周一 … bit6=周日；为 0 时沿用开始日期的星期 */
    public int weekMask = 0;

    public EventItem() {
        id = System.currentTimeMillis();
    }

    public static String typeName(int type) {
        switch (type) {
            case TYPE_ANNIVERSARY:
                return "纪念日";
            case TYPE_BIRTHDAY:
                return "生日";
            default:
                return "日程";
        }
    }

    public static int typeColor(int type) {
        switch (type) {
            case TYPE_ANNIVERSARY:
                return 0xFFE8615A;
            case TYPE_BIRTHDAY:
                return 0xFFF2A03D;
            default:
                return 0xFF4A9BF5;
        }
    }

    /* ==================== 重复判定 ==================== */

    /** 是否为某天的事件 */
    public boolean matches(int y, int m, int d) {
        /* 不选年份的日程：每年固定月日都出现 */
        if (year <= 0) {
            /* 不选年份的日程：按所选月日和重复方式判断，没有起始年份 */
            int iv = Math.max(1, interval);
            switch (repeat) {
                case REPEAT_DAILY: {
                    long anchor = Lunar.toJDN(2024, 1, 1);
                    long target = Lunar.toJDN(y, m, d);
                    return target >= anchor && (target - anchor) % iv == 0;
                }
                case REPEAT_WEEKLY: {
                    int mask = weekMask;
                    int wd = weekdayIndex(Lunar.dayOfWeek(y, m, d));
                    if (mask == 0) mask = 1 << wd;
                    if ((mask & (1 << wd)) == 0) return false;
                    long anchor = Lunar.toJDN(2024, 1, 1);
                    long anchorMon = anchor - weekdayIndex(Lunar.dayOfWeek(2024, 1, 1));
                    long target = Lunar.toJDN(y, m, d);
                    long targetMon = target - wd;
                    return targetMon >= anchorMon && ((targetMon - anchorMon) / 7) % iv == 0;
                }
                case REPEAT_MONTHLY: {
                    int diff = m - month;
                    if (diff < 0) diff += 12;
                    if (diff % iv != 0) return false;
                    int dim = Lunar.daysInMonth(y, m);
                    if (day > dim) return d == dim;
                    return d == day;
                }
                case REPEAT_LUNAR_YEARLY: {
                    /* 不选年份的农历每年：所选月日按农历月日解释 */
                    Lunar.LDate t = Lunar.fromSolar(y, m, d);
                    if (t.month != month || t.day != day) return false;
                    return iv == 1 || (t.year - 2024) % iv == 0;
                }
                default: {
                    if (month == m && day == d) {
                        return iv == 1 || (y - 2024) % iv == 0;
                    }
                    return month == 2 && day == 29 && m == 2 && d == 28 && !isLeap(y);
                }
            }
        }
        if (repeat == REPEAT_NONE) {
            return year == y && month == m && day == d;
        }
        long start = Lunar.toJDN(year, month, day);
        long target = Lunar.toJDN(y, m, d);
        if (target < start) return false;

        int iv = Math.max(1, interval);
        switch (repeat) {
            case REPEAT_DAILY:
                return (target - start) % iv == 0;

            case REPEAT_WEEKLY: {
                int mask = weekMask;
                if (mask == 0) mask = 1 << weekdayIndex(Lunar.dayOfWeek(year, month, day));
                if ((mask & (1 << weekdayIndex(Lunar.dayOfWeek(y, m, d)))) == 0) return false;
                long startMon = start - weekdayIndex(Lunar.dayOfWeek(year, month, day));
                long targetMon = target - weekdayIndex(Lunar.dayOfWeek(y, m, d));
                return ((targetMon - startMon) / 7) % iv == 0;
            }

            case REPEAT_MONTHLY: {
                int diff = (y - year) * 12 + (m - month);
                if (diff < 0 || diff % iv != 0) return false;
                int dim = Lunar.daysInMonth(y, m);
                if (day > dim) return d == dim;      // 31 号遇到小月时落在月末
                return d == day;
            }

            case REPEAT_YEARLY: {
                int diff = y - year;
                if (diff < 0 || diff % iv != 0) return false;
                if (month == m && day == d) return true;
                // 2 月 29 日在平年落到 2 月 28 日
                return month == 2 && day == 29 && m == 2 && d == 28
                        && !isLeap(y);
            }

            case REPEAT_LUNAR_YEARLY: {
                if ((y - year) % iv != 0) return false;
                Lunar.LDate birth = Lunar.fromSolar(year, month, day);
                Lunar.LDate t = Lunar.fromSolar(y, m, d);
                return t.leap == birth.leap && t.month == birth.month && t.day == birth.day;
            }

            case REPEAT_SOLAR_LUNAR_YEARLY: {
                if ((y - year) % iv != 0) return false;
                // 新历生日
                if (month == m && day == d) return true;
                if (month == 2 && day == 29 && m == 2 && d == 28 && !isLeap(y)) return true;
                // 农历生日
                Lunar.LDate birth = Lunar.fromSolar(year, month, day);
                Lunar.LDate t = Lunar.fromSolar(y, m, d);
                return t.leap == birth.leap && t.month == birth.month && t.day == birth.day;
            }

            default:
                return false;
        }
    }

    private static boolean isLeap(int y) {
        return (y % 4 == 0 && y % 100 != 0) || y % 400 == 0;
    }

    /** 0 = 周一 … 6 = 周日 */
    public static int weekdayIndex(int dow) {
        return (dow + 6) % 7;
    }

    public static final String[] WEEK_CN = {"一", "二", "三", "四", "五", "六", "日"};

    public String weekText() {
        int mask = weekMask;
        if (mask == 0) mask = 1 << weekdayIndex(Lunar.dayOfWeek(year, month, day));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 7; i++) {
            if ((mask & (1 << i)) != 0) {
                if (sb.length() > 0) sb.append("、");
                sb.append("周").append(WEEK_CN[i]);
            }
        }
        return sb.toString();
    }

    /** 第几周年 / 几岁（仅年重复有意义） */
    public String yearLabel(int y, int m, int d) {
        if (year <= 0) return "";   // 没选年份的日程不显示周年
        if (repeat != REPEAT_YEARLY && repeat != REPEAT_LUNAR_YEARLY
                && repeat != REPEAT_SOLAR_LUNAR_YEARLY) return "";
        int n = y - year;
        if (n <= 0) return "";
        if (type == TYPE_BIRTHDAY) return n + "岁";
        return n + "周年";
    }

    /** 当前日期是不是按农历提醒的那一次（用于在年龄后标 [农历]） */
    public boolean isLunarBirthdayOn(int y, int m, int d) {
        if (type != TYPE_BIRTHDAY) return false;
        if (repeat == REPEAT_LUNAR_YEARLY) return true;
        if (repeat == REPEAT_SOLAR_LUNAR_YEARLY) {
            boolean solar = (month == m && day == d)
                    || (month == 2 && day == 29 && m == 2 && d == 28 && !isLeap(y));
            return !solar;
        }
        return false;
    }

    /** 重复方式的中文描述，如「每 2 周 周一、周三」 */
    public String repeatText() {
        int iv = Math.max(1, interval);
        switch (repeat) {
            case REPEAT_DAILY:
                return iv == 1 ? "每天重复" : "每 " + iv + " 天重复";
            case REPEAT_WEEKLY: {
                String w = weekText();
                String base = iv == 1 ? "每周" : "每 " + iv + " 周";
                return base + (w.isEmpty() ? "" : " " + w) + "重复";
            }
            case REPEAT_MONTHLY:
                return (iv == 1 ? "每月 " : "每 " + iv + " 个月 ") + day + " 日重复";
            case REPEAT_YEARLY:
                if (year <= 0) return "每年 " + month + " 月 " + day + " 日重复";
                return (iv == 1 ? "每年 " : "每 " + iv + " 年 ") + month + " 月 " + day + " 日重复";
            case REPEAT_LUNAR_YEARLY: {
                if (year <= 0) {
                    return (iv == 1 ? "农历每年 " : "农历每 " + iv + " 年 ")
                            + month + "月" + day + "日重复";
                }
                String md = " " + Lunar.fromSolar(year, month, day).md();
                return (iv == 1 ? "农历每年" : "农历每 " + iv + " 年") + md + "重复";
            }
            case REPEAT_SOLAR_LUNAR_YEARLY: {
                String md = Lunar.fromSolar(year, month, day).md();
                return "新历 " + month + "月" + day + "日 + 农历" + md + " 都提醒";
            }
            default:
                return "不重复";
        }
    }

    /** 编辑界面第二行小字说明 */
    public static String repeatUnit(int repeat) {
        switch (repeat) {
            case REPEAT_DAILY:
                return "天";
            case REPEAT_WEEKLY:
                return "周";
            case REPEAT_MONTHLY:
                return "个月";
            case REPEAT_YEARLY:
                return "年";
            case REPEAT_LUNAR_YEARLY:
            case REPEAT_SOLAR_LUNAR_YEARLY:
                return "年";
            default:
                return "";
        }
    }

    public static String repeatName(int repeat) {
        switch (repeat) {
            case REPEAT_DAILY:
                return "每天";
            case REPEAT_WEEKLY:
                return "每周";
            case REPEAT_MONTHLY:
                return "每月";
            case REPEAT_YEARLY:
                return "每年";
            case REPEAT_LUNAR_YEARLY:
                return "农历每年";
            case REPEAT_SOLAR_LUNAR_YEARLY:
                return "新历+农历";
            default:
                return "不重复";
        }
    }

    public String dateText() {
        if (year <= 0) return month + "月" + day + "日";
        return year + "年" + month + "月" + day + "日";
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("type", type);
            o.put("title", title);
            o.put("y", year);
            o.put("m", month);
            o.put("d", day);
            o.put("note", note);
            o.put("repeat", repeat);
            o.put("interval", interval);
            o.put("weekMask", weekMask);
        } catch (JSONException ignored) {
        }
        return o;
    }

    public static EventItem fromJson(JSONObject o) {
        EventItem e = new EventItem();
        e.id = o.optLong("id", System.currentTimeMillis());
        e.type = o.optInt("type", 0);
        e.title = o.optString("title", "");
        e.year = o.optInt("y", 2026);
        e.month = o.optInt("m", 1);
        e.day = o.optInt("d", 1);
        e.note = o.optString("note", "");
        int rep = o.optInt("repeat", 0);
        if (o.has("interval")) {
            e.repeat = rep;
            e.interval = Math.max(1, o.optInt("interval", 1));
            e.weekMask = o.optInt("weekMask", 0);
        } else {
            // 旧数据迁移
            if (rep == LEGACY_SOLAR) {
                e.repeat = REPEAT_YEARLY;
            } else if (rep == LEGACY_LUNAR) {
                e.repeat = REPEAT_LUNAR_YEARLY;
            } else {
                e.repeat = REPEAT_NONE;
            }
            e.interval = 1;
        }
        return e;
    }
}
