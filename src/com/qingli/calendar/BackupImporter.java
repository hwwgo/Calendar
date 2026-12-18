package com.qingli.calendar;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 导入「中华万年历」导出的 ecalendarTableData 备份（每行一条 JSON） */
public final class BackupImporter {

    private BackupImporter() {
    }

    public static class Result {
        /** 备份里有效记录数（同一人公历/农历重复已合并） */
        public int found;
        /** 实际新增条数 */
        public int added;
        /** 因已存在而跳过的条数 */
        public int skipped;
        public int schedule;
        public int birthday;
        public int anniversary;
        public int lunar;
        public String error;
    }

    /** 解析并导入到当前事件库，返回统计结果 */
    public static Result importInto(Prefs prefs, String text) {
        Result r = new Result();
        List<EventItem> parsed = parse(text, r);
        if (r.error != null) return r;
        r.found = parsed.size();

        List<EventItem> existing = prefs.events();
        Map<String, Boolean> keys = new HashMap<>();
        long maxId = 0;
        for (EventItem e : existing) {
            keys.put(keyOf(e), Boolean.TRUE);
            maxId = Math.max(maxId, e.id);
        }
        long base = Math.max(System.currentTimeMillis(), maxId + 1);
        for (EventItem e : parsed) {
            if (keys.containsKey(keyOf(e))) {
                r.skipped++;
                continue;
            }
            e.id = base++;
            existing.add(e);
            keys.put(keyOf(e), Boolean.TRUE);
            r.added++;
            if (e.repeat == EventItem.REPEAT_LUNAR_YEARLY
                    || e.repeat == EventItem.REPEAT_SOLAR_LUNAR_YEARLY) r.lunar++;
            if (e.type == EventItem.TYPE_BIRTHDAY) r.birthday++;
            else if (e.type == EventItem.TYPE_ANNIVERSARY) r.anniversary++;
            else r.schedule++;
        }
        if (r.added > 0) prefs.saveEvents(existing);
        return r;
    }

    /** 打开文件后的解析入口（也方便单元测试直接调用） */
    public static List<EventItem> parse(String text, Result r) {
        Map<String, EventItem> map = new LinkedHashMap<>();
        List<EventItem> out = new ArrayList<>();
        if (text == null) {
            if (r != null) r.error = "文件为空";
            return out;
        }
        if (text.startsWith("\uFEFF")) text = text.substring(1);
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            if (r != null) r.error = "文件为空";
            return out;
        }
        int count = 0;
        if (trimmed.startsWith("[")) {
            try {
                JSONArray arr = new JSONArray(trimmed);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o == null) continue;
                    count++;
                    addRecord(o, map);
                }
            } catch (Exception e) {
                if (r != null) r.error = "备份格式无法识别";
                return out;
            }
        } else {
            String[] lines = text.split("\\r?\\n");
            for (String line : lines) {
                String s = line.trim();
                if (s.isEmpty()) continue;
                if (s.startsWith("\uFEFF")) s = s.substring(1);
                if (s.endsWith(",")) s = s.substring(0, s.length() - 1);
                if (!s.startsWith("{")) continue;
                try {
                    JSONObject o = new JSONObject(s);
                    count++;
                    addRecord(o, map);
                } catch (Exception ignored) {
                    /* 忽略坏行，继续导入其余记录 */
                }
            }
        }
        if (count == 0) {
            if (r != null) r.error = "没有找到可导入的日程，请确认选择的是中华万年历备份文件";
            return out;
        }
        out.addAll(map.values());
        return out;
    }

    private static void addRecord(JSONObject o, Map<String, EventItem> map) {
        int lineType = o.optInt("lineType", 0);
        int sub = o.optInt("sub_catid", 0);
        String rawTitle = cleanHtml(o.optString("title", ""));
        String note = cleanHtml(o.optString("note", ""));
        String title = rawTitle;
        if (title.isEmpty()) title = note;
        if (title.isEmpty()) return;   // 无标题也无备注的空白记录不导入
        if (title.length() > 80) title = title.substring(0, 80);

        int y = o.optInt("syear", 0);
        int m = o.optInt("smonth", 0);
        int d = o.optInt("sdate", 0);
        if (y < 1901 || y > 2099 || m < 1 || m > 12 || d < 1) return;

        int cycle = o.optInt("cycle", 0);
        int cw = o.optInt("cycleWeek", 0);

        EventItem e = new EventItem();
        e.title = title;
        e.note = rawTitle.isEmpty() ? "" : (note.equals(rawTitle) ? "" : note);
        e.year = y;
        e.month = m;
        e.day = d;
        e.repeat = EventItem.REPEAT_NONE;
        e.interval = 1;

        if (lineType == 5 || cycle == 3) {
            /* 每周重复（闹钟/ weekly 日程）：cycleWeek 位 0=周日、1=周六、2=周五 … 6=周一 */
            e.type = EventItem.TYPE_SCHEDULE;
            if (!validDate(y, m, d)) return;
            int mask = 0;
            for (int i = 0; i < 7; i++) {
                if (((cw >> i) & 1) != 0) mask |= 1 << (6 - i);
            }
            if (mask == 0) mask = 1 << EventItem.weekdayIndex(Lunar.dayOfWeek(y, m, d));
            e.repeat = EventItem.REPEAT_WEEKLY;
            e.weekMask = mask;
        } else if (lineType == 2) {
            e.type = sub == 1003 ? EventItem.TYPE_BIRTHDAY : EventItem.TYPE_ANNIVERSARY;
            boolean lunarMark = o.optInt("isNormal", 1) == 0
                    || title.contains("农历");
            /* 去掉标题里的「(农历)」后缀，重复规则本身会写明农历 */
            e.title = e.title.replace("(农历)", "").replace("（农历）", "")
                    .replace("农历", "").trim();
            if (e.title.isEmpty()) e.title = title;
            if (lunarMark) {
                int[] solar = Lunar.toSolar(y, m, d, false);
                if (solar != null) {
                    e.year = solar[0];
                    e.month = solar[1];
                    e.day = solar[2];
                } else if (!validDate(y, m, d)) {
                    return;
                }
                e.repeat = EventItem.REPEAT_LUNAR_YEARLY;
            } else {
                if (!validDate(y, m, d)) return;
                e.repeat = EventItem.REPEAT_YEARLY;
            }
        } else {
            e.type = EventItem.TYPE_SCHEDULE;
            if (!validDate(y, m, d)) return;
            if (cycle == 1) {
                e.repeat = EventItem.REPEAT_YEARLY;
            } else if (cycle == 2) {
                e.repeat = EventItem.REPEAT_MONTHLY;
            } else if (cycle == 4) {
                e.repeat = EventItem.REPEAT_MONTHLY;
                e.interval = Math.max(1, cw);
            } else {
                e.repeat = EventItem.REPEAT_NONE;
            }
        }

        String key = keyOf(e);
        EventItem old = map.get(key);
        if (old == null) {
            map.put(key, e);
            return;
        }
        /* 同一生日在备份里同时有公历、农历两条时，合并成「新历+农历同时提醒」：
           保留公历起算日，之后公历生日和农历生日两个日期都会提醒 */
        if (old.type == EventItem.TYPE_BIRTHDAY && e.type == EventItem.TYPE_BIRTHDAY) {
            boolean oldLunar = old.repeat == EventItem.REPEAT_LUNAR_YEARLY;
            boolean newLunar = e.repeat == EventItem.REPEAT_LUNAR_YEARLY;
            boolean oldSolar = old.repeat == EventItem.REPEAT_YEARLY;
            boolean newSolar = e.repeat == EventItem.REPEAT_YEARLY;
            if ((oldLunar && newSolar) || (oldSolar && newLunar)) {
                EventItem solar = oldSolar ? old : e;
                EventItem lunar = oldSolar ? e : old;
                EventItem both = new EventItem();
                both.type = EventItem.TYPE_BIRTHDAY;
                both.title = solar.title != null && !solar.title.isEmpty()
                        ? solar.title : lunar.title;
                String n1 = solar.note == null ? "" : solar.note;
                String n2 = lunar.note == null ? "" : lunar.note;
                both.note = n1.isEmpty() ? n2 : (n2.isEmpty() || n1.equals(n2) ? n1 : n1 + "；" + n2);
                both.year = solar.year;
                both.month = solar.month;
                both.day = solar.day;
                both.repeat = EventItem.REPEAT_SOLAR_LUNAR_YEARLY;
                both.interval = 1;
                map.put(key, both);
                return;
            }
        }
        /* 其他重复情况：优先保留农历那条 */
        if (old.repeat != EventItem.REPEAT_LUNAR_YEARLY
                && e.repeat == EventItem.REPEAT_LUNAR_YEARLY) {
            map.put(key, e);
        }
    }

    private static boolean validDate(int y, int m, int d) {
        if (y < 1901 || y > 2099 || m < 1 || m > 12) return false;
        return d >= 1 && d <= Lunar.daysInMonth(y, m);
    }

    /** 去重键：类型 + 公历日期 + 去掉「农历/生日」等修饰的标题 */
    private static String keyOf(EventItem e) {
        String t = e.title == null ? "" : e.title;
        t = t.replace("农历", "").replace("生日", "")
                .replace("(", "").replace(")", "").replace("（", "").replace("）", "")
                .replace(" ", "").trim().toLowerCase();
        return e.type + "|" + e.year + "-" + e.month + "-" + e.day + "|" + t;
    }

    private static String cleanHtml(String s) {
        if (s == null) return "";
        String t = s.replace("<br>", " ").replace("<br/>", " ").replace("<br />", " ")
                .replace("</p>", " ");
        t = t.replaceAll("<[^>]*>", "");
        t = t.replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<")
                .replace("&gt;", ">").replace("&quot;", "\"")
                .replace("&#39;", "'").replace("&apos;", "'");
        return t.replace('\n', ' ').replace('\r', ' ').replaceAll("\\s+", " ").trim();
    }
}
