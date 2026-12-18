package com.qingli.calendar;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 本地备份：把日程、纪念日、生日导出为 JSON 文件，并可再次导入。
 * 格式：{ "app":"qingli", "format":"qingli-backup", "version":1, "events":[ ... ] }
 */
public final class LocalBackup {

    private static final String FORMAT = "qingli-backup";

    private LocalBackup() {
    }

    public static class Result {
        public int found;
        public int added;
        public int skipped;
        public int schedule;
        public int birthday;
        public int anniversary;
        public String error;
    }

    /** 导出为 JSON 文本 */
    public static String exportJson(Prefs prefs) {
        List<EventItem> events = prefs.events();
        JSONObject root = new JSONObject();
        try {
            root.put("app", "qingli");
            root.put("format", FORMAT);
            root.put("version", 1);
            root.put("exportedAt", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA)
                    .format(new Date()));
            JSONArray arr = new JSONArray();
            for (EventItem e : events) arr.put(e.toJson());
            root.put("count", events.size());
            root.put("events", arr);
        } catch (Exception ignored) {
        }
        return root.toString();
    }

    /** 是否为青历本地备份文本（对象或纯事件数组） */
    public static boolean isLocalFormat(String text) {
        if (text == null) return false;
        String t = text.trim();
        if (t.startsWith("\uFEFF")) t = t.substring(1).trim();
        if (!t.startsWith("{")) return false;
        try {
            JSONObject o = new JSONObject(t);
            return FORMAT.equals(o.optString("format")) || o.has("events");
        } catch (Exception e) {
            return false;
        }
    }

    /** 导入本地备份，去重跳过已存在的相同条目 */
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
            String k = keyOf(e);
            if (keys.containsKey(k)) {
                r.skipped++;
                continue;
            }
            e.id = base++;
            existing.add(e);
            keys.put(k, Boolean.TRUE);
            r.added++;
            if (e.type == EventItem.TYPE_BIRTHDAY) r.birthday++;
            else if (e.type == EventItem.TYPE_ANNIVERSARY) r.anniversary++;
            else r.schedule++;
        }
        if (r.added > 0) prefs.saveEvents(existing);
        return r;
    }

    private static List<EventItem> parse(String text, Result r) {
        List<EventItem> out = new ArrayList<>();
        if (text == null) {
            r.error = "文件为空";
            return out;
        }
        String trimmed = text.trim();
        if (trimmed.startsWith("\uFEFF")) trimmed = trimmed.substring(1).trim();
        if (trimmed.isEmpty()) {
            r.error = "文件为空";
            return out;
        }
        try {
            JSONArray arr = null;
            if (trimmed.startsWith("{")) {
                JSONObject root = new JSONObject(trimmed);
                if (!FORMAT.equals(root.optString("format")) && !root.has("events")) {
                    r.error = "不是青历备份文件";
                    return out;
                }
                arr = root.optJSONArray("events");
            } else if (trimmed.startsWith("[")) {
                arr = new JSONArray(trimmed);
            } else {
                r.error = "备份格式无法识别";
                return out;
            }
            if (arr == null) {
                r.error = "备份里没有事件数据";
                return out;
            }
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                EventItem e = EventItem.fromJson(o);
                if (e.title == null || e.title.trim().isEmpty()) continue;
                if (e.month < 1 || e.month > 12 || e.day < 1) continue;
                if (e.year > 2100) continue;
                if (e.year > 0 && e.day > Lunar.daysInMonth(e.year, e.month)) continue;
                if (e.day > 31) continue;
                e.title = e.title.trim();
                out.add(e);
            }
        } catch (Exception e) {
            r.error = "备份格式无法识别";
            return out;
        }
        if (out.isEmpty()) r.error = "备份里没有可导入的日程";
        return out;
    }

    private static String keyOf(EventItem e) {
        String t = e.title == null ? "" : e.title.trim().toLowerCase();
        return e.type + "|" + e.year + "-" + e.month + "-" + e.day + "|" + t
                + "|" + e.repeat + "|" + e.interval + "|" + e.weekMask;
    }
}
