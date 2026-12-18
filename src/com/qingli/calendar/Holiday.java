package com.qingli.calendar;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * 节日与纪念日：公历节日、农历节日、节气、纪念日。
 */
public final class Holiday {

    public static final int TYPE_LUNAR_DAY = 0;  // 普通农历日
    public static final int TYPE_TERM = 1;       // 节气
    public static final int TYPE_LUNAR_FEST = 2; // 农历节日
    public static final int TYPE_SOLAR_FEST = 3; // 公历节日
    public static final int TYPE_MEMORIAL = 4;   // 历史事件（黑色，如九一八）
    public static final int TYPE_PUBLIC = 5;     // 公众纪念日（绿色，如抗战胜利）

    private static final HashMap<Integer, String> SOLAR = new HashMap<>();
    private static final HashMap<Integer, String> SOLAR_MEMORIAL = new HashMap<>();
    /** 公众纪念日：与节日一样显示绿色 */
    private static final HashMap<Integer, String> PUBLIC = new HashMap<>();
    /** 宫格里用的简称：格子窄，全称放不下 */
    private static final HashMap<Integer, String> SHORT = new HashMap<>();
    private static final HashMap<Integer, String> LUNAR = new HashMap<>();
    /** 同一天两个节日时，第二个用作格子下方的小标签 */
    private static final HashMap<Integer, String> SECOND = new HashMap<>();

    static {
        SOLAR.put(101, "元旦");
        SOLAR.put(214, "情人节");
        SOLAR.put(308, "妇女节");
        SOLAR.put(312, "植树节");
        SOLAR.put(401, "愚人节");
        SOLAR.put(501, "劳动节");
        SOLAR.put(504, "青年节");
        SOLAR.put(601, "儿童节");
        SOLAR.put(701, "建党节");
        SOLAR.put(801, "建军节");
        SOLAR.put(910, "教师节");
        SOLAR.put(1001, "国庆节");
        SOLAR.put(1111, "光棍节");
        SOLAR.put(1224, "平安夜");
        SOLAR.put(1225, "圣诞节");

        SOLAR_MEMORIAL.put(113, "国家公祭日");
        SOLAR_MEMORIAL.put(512, "防灾减灾日");
        SOLAR_MEMORIAL.put(628, "和平共处日");
        SOLAR_MEMORIAL.put(707, "七七事变");
        SOLAR_MEMORIAL.put(711, "航海日");
        SOLAR_MEMORIAL.put(918, "九一八事变");
        SOLAR_MEMORIAL.put(1031, "万圣夜");

        /* 公众纪念日：全国性的纪念日、诞辰，颜色与节日一致（绿） */
        PUBLIC.put(305, "学雷锋纪念日");
        PUBLIC.put(815, "日本投降纪念日");
        PUBLIC.put(903, "抗战胜利纪念日");
        PUBLIC.put(928, "孔子诞辰");
        PUBLIC.put(930, "烈士纪念日");
        PUBLIC.put(1025, "抗美援朝纪念日");
        PUBLIC.put(1112, "孙中山诞辰");
        PUBLIC.put(1226, "毛泽东诞辰");
        /* 回归纪念日与全国性公众纪念日 */
        PUBLIC.put(701, "香港回归纪念日");
        PUBLIC.put(1220, "澳门回归纪念日");
        PUBLIC.put(110, "中国人民警察节");
        PUBLIC.put(1202, "全国交通安全日");
        PUBLIC.put(1204, "国家宪法日");
        PUBLIC.put(1108, "中国记者节");
        PUBLIC.put(1109, "全国消防日");
        PUBLIC.put(819, "中国医师节");
        /* 常见国际日 */
        PUBLIC.put(322, "世界水日");
        PUBLIC.put(323, "世界气象日");
        PUBLIC.put(422, "世界地球日");
        PUBLIC.put(423, "世界读书日");
        PUBLIC.put(424, "中国航天日");
        PUBLIC.put(508, "世界红十字日");
        PUBLIC.put(605, "世界环境日");
        PUBLIC.put(626, "国际禁毒日");
        PUBLIC.put(927, "世界旅游日");
        PUBLIC.put(1016, "世界粮食日");
        PUBLIC.put(1201, "世界艾滋病日");
        PUBLIC.put(1203, "国际残疾人日");
        PUBLIC.put(1205, "国际志愿者日");
        /* 历史事件纪念 */
        SOLAR_MEMORIAL.put(1209, "一二·九运动纪念日");
        SOLAR_MEMORIAL.put(1212, "西安事变纪念日");

        /* 格子里 5—7 个字一定放不下，用简称；信息卡仍显示全称 */
        SHORT.put(113, "公祭日");
        SHORT.put(512, "防灾减灾");
        SHORT.put(628, "和平共处");
        SHORT.put(707, "七七事变");
        SHORT.put(711, "航海日");
        SHORT.put(918, "九一八");
        SHORT.put(1031, "万圣夜");
        SHORT.put(305, "学雷锋日");
        SHORT.put(815, "日本投降");
        SHORT.put(903, "抗战胜利");
        SHORT.put(928, "孔子诞辰");
        SHORT.put(930, "烈士纪念");
        SHORT.put(1025, "抗美援朝");
        SHORT.put(1112, "孙中山诞辰");
        SHORT.put(1226, "毛泽东诞辰");
        SHORT.put(701, "香港回归");
        SHORT.put(1220, "澳门回归");
        SHORT.put(110, "警察节");
        SHORT.put(1202, "交通安全");
        SHORT.put(1204, "宪法日");
        SHORT.put(1108, "记者节");
        SHORT.put(1109, "消防日");
        SHORT.put(819, "医师节");
        SHORT.put(322, "水日");
        SHORT.put(323, "气象日");
        SHORT.put(422, "地球日");
        SHORT.put(423, "读书日");
        SHORT.put(424, "航天日");
        SHORT.put(508, "红十字日");
        SHORT.put(605, "环境日");
        SHORT.put(626, "禁毒日");
        SHORT.put(927, "旅游日");
        SHORT.put(1016, "粮食日");
        SHORT.put(1201, "艾滋病日");
        SHORT.put(1203, "残疾人日");
        SHORT.put(1205, "志愿者日");
        SHORT.put(1209, "一二九");
        SHORT.put(1212, "西安事变");

        LUNAR.put(101, "春节");
        LUNAR.put(115, "元宵节");
        LUNAR.put(202, "龙抬头");
        LUNAR.put(505, "端午节");
        LUNAR.put(707, "七夕节");
        LUNAR.put(715, "中元节");
        LUNAR.put(815, "中秋节");
        LUNAR.put(909, "重阳节");
        LUNAR.put(1208, "腊八节");
        LUNAR.put(1223, "小年");

        SECOND.put(701, "香港回归");
        SECOND.put(1001, "国庆黄金周");
    }

    private Holiday() {
    }

    private static String shortOf(int key, String full) {
        String sh = SHORT.get(key);
        return sh != null ? sh : full;
    }

    /** 当天第二个节日（同一天既有节气又有纪念日时，用来显示成小标签） */
    public static String extraFestival(int y, int m, int d) {
        String main = gridLabel(y, m, d)[0];
        String second = SECOND.get(m * 100 + d);
        if (second != null && !second.equals(main)) return second;
        int key = m * 100 + d;
        String sm = SOLAR_MEMORIAL.get(key);
        if (sm != null && !shortOf(key, sm).equals(main)) return shortOf(key, sm);
        String pb = PUBLIC.get(key);
        if (pb != null && !shortOf(key, pb).equals(main)) return shortOf(key, pb);
        String fl = floating(y, m, d);
        if (fl != null && !fl.equals(main)) return fl;
        String sf = SOLAR.get(m * 100 + d);
        if (sf != null && !sf.equals(main)) return sf;
        Lunar.LDate ld = Lunar.fromSolar(y, m, d);
        String lf = LUNAR.get(ld.month * 100 + ld.day);
        if (lf != null && !ld.leap && !lf.equals(main)) return lf;
        return null;
    }

    /** 母亲节：5 月第 2 个周日；父亲节：6 月第 3 个周日；感恩节：11 月第 4 个周四 */
    private static String floating(int y, int m, int d) {
        if (m == 5) {
            int first = 1 + ((7 - Lunar.dayOfWeek(y, 5, 1)) % 7);
            if (d == first + 7) return "母亲节";
        }
        if (m == 6) {
            int first = 1 + ((7 - Lunar.dayOfWeek(y, 6, 1)) % 7);
            if (d == first + 14) return "父亲节";
        }
        if (m == 11) {
            int firstThu = 1 + ((11 - Lunar.dayOfWeek(y, 11, 1)) % 7);
            if (d == firstThu + 21) return "感恩节";
        }
        return null;
    }

    /**
     * 当天的农历节日（含除夕）与节气、公历节日：按 农历节日/除夕 > 节气 > 公历节日/浮动节日 排列
     */
    public static List<String> lunarEvents(int y, int m, int d) {
        List<String> out = new ArrayList<>();
        Lunar.LDate ld = Lunar.fromSolar(y, m, d);
        String lf = LUNAR.get(ld.month * 100 + ld.day);
        if (lf != null && !ld.leap) out.add(lf);
        if (!ld.leap && ld.month == 12 && ld.day >= 29) {
            if (ld.day == Lunar.monthDays(ld.year, 12, false)) out.add("除夕");
        }
        String term = SolarTerm.termNameOfDay(y, m, d);
        if (term != null) out.add(term);
        String sf = SOLAR.get(m * 100 + d);
        if (sf != null) out.add(sf);
        String fl = floating(y, m, d);
        if (fl != null) out.add(fl);
        return out;
    }

    /** 当天的公众日程：公众纪念日/国际日在前，历史纪念日在后 */
    public static List<String> publicEvents(int y, int m, int d) {
        List<String> out = new ArrayList<>();
        String pb = PUBLIC.get(m * 100 + d);
        if (pb != null) out.add(pb);
        String sm = SOLAR_MEMORIAL.get(m * 100 + d);
        if (sm != null) out.add(sm);
        return out;
    }

    /**
     * 当天最优先展示的一个节日名（农历节日 > 节气 > 公历节日 > 公众/纪念日），没有返回「无」
     */
    public static String topEvent(int y, int m, int d) {
        List<String> l = lunarEvents(y, m, d);
        if (!l.isEmpty()) return l.get(0);
        List<String> p = publicEvents(y, m, d);
        if (!p.isEmpty()) return p.get(0);
        return "无";
    }

    /** 当天所有节日名称（按优先级） */
    public static List<String> of(int y, int m, int d) {
        List<String> list = new ArrayList<>();
        String term = SolarTerm.termNameOfDay(y, m, d);
        if (term != null) list.add(term);
        Lunar.LDate ld = Lunar.fromSolar(y, m, d);
        String lf = LUNAR.get(ld.month * 100 + ld.day);
        if (lf != null && !ld.leap) list.add(lf);
        // 除夕
        if (!ld.leap && ld.month == 12 && ld.day >= 29) {
            int todayLen = Lunar.monthDays(ld.year, 12, false);
            if (ld.day == todayLen) list.add("除夕");
        }
        String sf = SOLAR.get(m * 100 + d);
        if (sf != null) list.add(sf);
        String fl = floating(y, m, d);
        if (fl != null) list.add(fl);
        String sm = SOLAR_MEMORIAL.get(m * 100 + d);
        if (sm != null) list.add(sm);
        String pb = PUBLIC.get(m * 100 + d);
        if (pb != null) list.add(pb);
        return list;
    }

    /** 宫格内显示的文字与类型（农历日 / 节气 / 节日优先） */
    public static String[] gridLabel(int y, int m, int d) {
        String term = SolarTerm.termNameOfDay(y, m, d);
        if (term != null) return new String[]{term, String.valueOf(TYPE_TERM)};
        Lunar.LDate ld = Lunar.fromSolar(y, m, d);
        String lf = LUNAR.get(ld.month * 100 + ld.day);
        if (lf != null && !ld.leap) return new String[]{lf, String.valueOf(TYPE_LUNAR_FEST)};
        if (!ld.leap && ld.month == 12 && ld.day >= 29) {
            if (ld.day == Lunar.monthDays(ld.year, 12, false)) {
                return new String[]{"除夕", String.valueOf(TYPE_LUNAR_FEST)};
            }
        }
        String sf = SOLAR.get(m * 100 + d);
        if (sf != null) return new String[]{sf, String.valueOf(TYPE_SOLAR_FEST)};
        String fl = floating(y, m, d);
        if (fl != null) return new String[]{fl, String.valueOf(TYPE_SOLAR_FEST)};
        String pb = PUBLIC.get(m * 100 + d);
        if (pb != null) return new String[]{shortOf(m * 100 + d, pb), String.valueOf(TYPE_PUBLIC)};
        String sm = SOLAR_MEMORIAL.get(m * 100 + d);
        if (sm != null) return new String[]{shortOf(m * 100 + d, sm), String.valueOf(TYPE_MEMORIAL)};
        return new String[]{ld.day == 1 ? Lunar.monthName(ld.month) + "月" : Lunar.dayName(ld.day),
                String.valueOf(TYPE_LUNAR_DAY)};
    }
}
