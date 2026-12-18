package com.qingli.calendar;


/**
 * 农历转换与历法基础计算（纯 Java，无 Android 依赖，便于单元测试）。
 * 数据表范围 1887-2111。
 */
public final class Lunar {

    public static final String[] GAN = {"甲", "乙", "丙", "丁", "戊", "己", "庚", "辛", "壬", "癸"};
    public static final String[] ZHI = {"子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥"};
    public static final String[] ZODIAC = {"鼠", "牛", "虎", "兔", "龙", "蛇", "马", "羊", "猴", "鸡", "狗", "猪"};
    public static final String[] SHU = {"鼠", "牛", "虎", "兔", "龙", "蛇", "马", "羊", "猴", "鸡", "狗", "猪"};

    public static final String[] MONTH_CN = {"正", "二", "三", "四", "五", "六", "七", "八", "九", "十", "冬", "腊"};
    private static final String[] DAY_CN_1 = {"初", "十", "廿", "三"};
    private static final String[] NUM_CN = {"一", "二", "三", "四", "五", "六", "七", "八", "九", "十"};

    public static final String[] XIU_28 = {"角", "亢", "氐", "房", "心", "尾", "箕",
            "斗", "牛", "女", "虚", "危", "室", "壁", "奎", "娄", "胃", "昴", "毕", "觜", "参",
            "井", "鬼", "柳", "星", "张", "翼", "轸"};
    public static final String[] JIAN_CHU = {"建", "除", "满", "平", "定", "执", "破", "危", "成", "收", "开", "闭"};

    /** 六十甲子纳音（两个干支一组） */
    private static final String[] NA_YIN = {
            "海中金", "炉中火", "大林木", "路旁土", "剑锋金", "山头火",
            "涧下水", "城头土", "白蜡金", "杨柳木", "泉中水", "屋上土",
            "霹雳火", "松柏木", "长流水", "沙中金", "山下火", "平地木",
            "壁上土", "金箔金", "覆灯火", "天河水", "大驿土", "钗钏金",
            "桑柘木", "大溪水", "沙中土", "天上火", "石榴木", "大海水"
    };

    private Lunar() {
    }

    /* ==================== 基础公历工具 ==================== */

    /** 公历日期转为儒略日数（JDN，当天 0 时）。 */
    public static long toJDN(int y, int m, int d) {
        int a = (14 - m) / 12;
        int yy = y + 4800 - a;
        int mm = m + 12 * a - 3;
        return d + (153L * mm + 2) / 5 + 365L * yy + yy / 4 - yy / 100 + yy / 400 - 32045;
    }

    /** JDN 转公历 {年,月,日}。 */
    public static int[] fromJDN(long jdn) {
        long a = jdn + 32044;
        long b = (4 * a + 3) / 146097;
        long c = a - 146097 * b / 4;
        long d = (4 * c + 3) / 1461;
        long e = c - 1461 * d / 4;
        long m = (5 * e + 2) / 153;
        int day = (int) (e - (153 * m + 2) / 5 + 1);
        int month = (int) (m + 3 - 12 * (m / 10));
        int year = (int) (100 * b + d - 4800 + m / 10);
        return new int[]{year, month, day};
    }

    /** 星期：0=周日 … 6=周六 */
    public static int dayOfWeek(int y, int m, int d) {
        return (int) ((toJDN(y, m, d) + 1) % 7);
    }

    public static int daysInMonth(int y, int m) {
        switch (m) {
            case 2:
                boolean leap = (y % 4 == 0 && y % 100 != 0) || y % 400 == 0;
                return leap ? 29 : 28;
            case 4:
            case 6:
            case 9:
            case 11:
                return 30;
            default:
                return 31;
        }
    }

    public static String weekName(int dow) {
        return "周" + "日一二三四五六".charAt(dow);
    }

    /** 星座 */
    public static String constellation(int m, int d) {
        int[] starts = {20, 19, 21, 20, 21, 22, 23, 23, 23, 24, 23, 22};
        String[] names = {"摩羯座", "水瓶座", "双鱼座", "白羊座", "金牛座", "双子座",
                "巨蟹座", "狮子座", "处女座", "天秤座", "天蝎座", "射手座", "摩羯座"};
        return d < starts[m - 1] ? names[m - 1] : names[m];
    }

    /* ==================== 农历核心 ==================== */

    public static class LDate {
        public int year;
        public int month;
        public int day;
        public boolean leap;

        public LDate(int y, int m, int d, boolean leapMonth) {
            year = y;
            month = m;
            day = d;
            leap = leapMonth;
        }

        /** 例：二〇二七年六月廿八 */
        public String full() {
            StringBuilder sb = new StringBuilder();
            for (char c : String.valueOf(year).toCharArray()) {
                sb.append("〇一二三四五六七八九".charAt(c - '0'));
            }
            sb.append("年").append(leap ? "闰" : "").append(monthName(month)).append("月").append(dayName(day));
            return sb.toString();
        }

        /** 例：六月廿八 */
        public String md() {
            return (leap ? "闰" : "") + monthName(month) + "月" + dayName(day);
        }
    }

    private static int monthData(int year) {
        int idx = year - LUNAR_MONTHS[0];
        if (idx < 0 || idx >= LUNAR_MONTHS.length) return -1;
        return LUNAR_MONTHS[idx];
    }

    private static int newYearData(int year) {
        int idx = year - NEW_YEAR_DAYS[0];
        if (idx < 0 || idx >= NEW_YEAR_DAYS.length) return -1;
        return NEW_YEAR_DAYS[idx];
    }

    /** 农历年正月一的公历 JDN，失败返回 -1 */
    public static long lunarNewYearJDN(int lunarYear) {
        int v = newYearData(lunarYear);
        if (v < 0) return -1;
        int y = (v >> 9) & 0xFFF;
        int m = (v >> 5) & 0xF;
        int d = v & 0x1F;
        return toJDN(y, m, d);
    }

    /** 闰月月份，0 表示无闰月 */
    public static int leapMonth(int lunarYear) {
        int v = monthData(lunarYear);
        return v < 0 ? 0 : (v >> 13) & 0xF;
    }

    /** 第 seq 个朔望月（1..13）的天数 */
    private static int seqMonthDays(int lunarYear, int seq) {
        int v = monthData(lunarYear);
        if (v < 0) return 30;
        return ((v >> (13 - seq)) & 1) == 1 ? 30 : 29;
    }

    /** 农历某年某月（含闰月参数）的天数 */
    public static int monthDays(int lunarYear, int month, boolean leap) {
        int l = leapMonth(lunarYear);
        int seq = month;
        if (l != 0 && (month > l || (month == l && leap))) {
            seq = month + 1;
        }
        return seqMonthDays(lunarYear, seq);
    }

    public static LDate fromSolar(int y, int m, int d) {
        long jdn = toJDN(y, m, d);
        int ly = y;
        // 找到农历年
        for (int i = 0; i < 3; i++) {
            long ny = lunarNewYearJDN(ly);
            if (ny < 0) break;
            if (jdn < ny) {
                ly--;
                continue;
            }
            long nextNy = lunarNewYearJDN(ly + 1);
            if (nextNy > 0 && jdn >= nextNy) {
                ly++;
                continue;
            }
            break;
        }
        long ny = lunarNewYearJDN(ly);
        if (ny < 0) return new LDate(ly, 1, 1, false);
        int offset = (int) (jdn - ny);
        int leap = leapMonth(ly);
        int month = 1;
        boolean isLeap = false;
        int guard = 0;
        while (guard++ < 15) {
            int md = monthDays(ly, month, isLeap);
            if (offset < md) break;
            offset -= md;
            if (leap != 0 && month == leap && !isLeap) {
                isLeap = true;
            } else {
                if (isLeap) isLeap = false;
                month++;
            }
        }
        return new LDate(ly, month, offset + 1, isLeap);
    }

    /** 农历转公历，返回 {年,月,日} */
    public static int[] toSolar(int ly, int lm, int ld, boolean leap) {
        long ny = lunarNewYearJDN(ly);
        if (ny < 0) return null;
        int offset = 0;
        int leapM = leapMonth(ly);
        for (int m = 1; m < lm; m++) {
            offset += monthDays(ly, m, false);
            if (leapM == m) offset += monthDays(ly, m, true);
        }
        if (leap && leapM == lm) offset += monthDays(ly, lm, false);
        offset += ld - 1;
        return fromJDN(ny + offset);
    }

    /* ==================== 干支 ==================== */

    private static final String[] JIAZI = buildJiaZi();

    private static String[] buildJiaZi() {
        String[] r = new String[60];
        for (int i = 0; i < 60; i++) r[i] = GAN[i % 10] + ZHI[i % 12];
        return r;
    }

    public static String jiaZi(int index) {
        return JIAZI[((index % 60) + 60) % 60];
    }

    /** 以 1949-10-01 为甲子日锚点计算日干支序号(0=甲子) */
    private static final long DAY_GANZHI_ANCHOR = toJDN(1949, 10, 1);

    public static int dayGanZhiIndex(int y, int m, int d) {
        long diff = toJDN(y, m, d) - DAY_GANZHI_ANCHOR;
        return (int) (((diff % 60) + 60) % 60);
    }

    /** 年干支（以立春为界，用于八字/黄历） */
    public static String solarYearGanZhi(int y, int m, int d) {
        int ly = y;
        // 立春约在 2 月 4 日
        if (m < 2 || (m == 2 && d < 4)) ly = y - 1;
        return jiaZi(ly - 4);
    }

    /** 月干支：以节气分月，寅月为正月 */
    public static String monthGanZhi(int y, int m, int d) {
        int[] term = SolarTerm.termDayOfMonth(y, m);
        int boundary = term != null ? term[1] : 6;
        int branch = m % 12; // 3月卯(3) … 12月子(0) … 1月丑(1) 2月寅(2)
        if (d < boundary) branch = (branch + 11) % 12;
        int order = ((branch - 2 + 12) % 12) + 1; // 寅=1
        String yGz = solarYearGanZhi(y, m, d);
        int ys = indexOf(GAN, yGz.substring(0, 1));
        int stem = (ys * 2 + order + 1) % 10;
        return GAN[stem] + ZHI[branch];
    }

    private static int indexOf(String[] arr, String v) {
        for (int i = 0; i < arr.length; i++) if (arr[i].equals(v)) return i;
        return 0;
    }

    public static String naYin(int ganZhiIndex) {
        return NA_YIN[(ganZhiIndex % 60) / 2];
    }

    public static String zodiac(int lunarYear) {
        return ZODIAC[((lunarYear - 4) % 12 + 12) % 12];
    }

    /* ==================== 名称 ==================== */

    public static String monthName(int m) {
        return MONTH_CN[(m - 1 + 12) % 12];
    }

    public static String dayName(int d) {
        if (d == 10) return "初十";
        if (d == 20) return "二十";
        if (d == 30) return "三十";
        int tens = (d - 1) / 10;
        int unit = d % 10;
        return DAY_CN_1[tens] + NUM_CN[unit - 1];
    }

private static final int[] LUNAR_MONTHS = {
        1887, 0x1694, 0x16aa, 0x4ad5, 0xab6, 0xc4b7, 0x4ae, 0xa56, 0xb52a, 0x1d2a, 0xd54, 0x75aa,
        0x156a, 0x1096d, 0x95c, 0x14ae, 0xaa4d, 0x1a4c, 0x1b2a, 0x8d55, 0xad4, 0x135a, 0x495d,
        0x95c, 0xd49b, 0x149a, 0x1a4a, 0xbaa5, 0x16a8, 0x1ad4, 0x52da, 0x12b6, 0xe937, 0x92e,
        0x1496, 0xb64b, 0xd4a, 0xda8, 0x95b5, 0x56c, 0x12ae, 0x492f, 0x92e, 0xcc96, 0x1a94, 0x1d4a,
        0xada9, 0xb5a, 0x56c, 0x726e, 0x125c, 0xf92d, 0x192a, 0x1a94, 0xdb4a, 0x16aa, 0xad4,
        0x955b, 0x4ba, 0x125a, 0x592b, 0x152a, 0xf695, 0xd94, 0x16aa, 0xaab5, 0x9b4, 0x14b6,
        0x6a57, 0xa56, 0x1152a, 0x1d2a, 0xd54, 0xd5aa, 0x156a, 0x96c, 0x94ae, 0x14ae, 0xa4c,
        0x7d26, 0x1b2a, 0xeb55, 0xad4, 0x12da, 0xa95d, 0x95a, 0x149a, 0x9a4d, 0x1a4a, 0x11aa5,
        0x16a8, 0x16d4, 0xd2da, 0x12b6, 0x936, 0x9497, 0x1496, 0x1564b, 0xd4a, 0xda8, 0xd5b4,
        0x156c, 0x12ae, 0xa92f, 0x92e, 0xc96, 0x6d4a, 0x1d4a, 0x10d65, 0xb58, 0x156c, 0xb26d,
        0x125c, 0x192c, 0x9a95, 0x1a94, 0x1b4a, 0x4b55, 0xad4, 0xf55b, 0x4ba, 0x125a, 0xb92b,
        0x152a, 0x1694, 0x96aa, 0x15aa, 0x12ab5, 0x974, 0x14b6, 0xca57, 0xa56, 0x1526, 0x8e95,
        0xd54, 0x15aa, 0x49b5, 0x96c, 0xd4ae, 0x149c, 0x1a4c, 0xbd26, 0x1aa6, 0xb54, 0x6d6a,
        0x12da, 0x1695d, 0x95a, 0x149a, 0xda4b, 0x1a4a, 0x1aa4, 0xbb54, 0x16b4, 0xada, 0x495b,
        0x936, 0xf497, 0x1496, 0x154a, 0xb6a5, 0xda4, 0x15b4, 0x6ab6, 0x126e, 0x1092f, 0x92e,
        0xc96, 0xcd4a, 0x1d4a, 0xd64, 0x956c, 0x155c, 0x125c, 0x792e, 0x192c, 0xfa95, 0x1a94,
        0x1b4a, 0xab55, 0xad4, 0x14da, 0x8a5d, 0xa5a, 0x1152b, 0x152a, 0x1694, 0xd6aa, 0x15aa,
        0xab4, 0x94ba, 0x14b6, 0xa56, 0x7527, 0xd26, 0xee53, 0xd54, 0x15aa, 0xa9b5, 0x96c, 0x14ae,
        0x8a4e, 0x1a4c, 0x11d26, 0x1aa4, 0x1b54, 0xcd6a, 0xada, 0x95c, 0x949d, 0x149a, 0x1a2a,
        0x5b25, 0x1aa4, 0xfb52, 0x16b4, 0xaba, 0xa95b, 0x936, 0x1496, 0x9a4b, 0x154a, 0x136a5,
        0xda4, 0x15ac
    };

    private static final int[] NEW_YEAR_DAYS = {
        1887, 0xec04c, 0xec23f, 0xec435, 0xec649, 0xec83e, 0xeca51, 0xecc46, 0xece3a, 0xed04d,
        0xed242, 0xed436, 0xed64a, 0xed83f, 0xeda53, 0xedc48, 0xede3d, 0xee050, 0xee244, 0xee439,
        0xee64d, 0xee842, 0xeea36, 0xeec4a, 0xeee3e, 0xef052, 0xef246, 0xef43a, 0xef64e, 0xef843,
        0xefa37, 0xefc4b, 0xefe41, 0xf0054, 0xf0248, 0xf043c, 0xf0650, 0xf0845, 0xf0a38, 0xf0c4d,
        0xf0e42, 0xf1037, 0xf124a, 0xf143e, 0xf1651, 0xf1846, 0xf1a3a, 0xf1c4e, 0xf1e44, 0xf2038,
        0xf224b, 0xf243f, 0xf2653, 0xf2848, 0xf2a3b, 0xf2c4f, 0xf2e45, 0xf3039, 0xf324d, 0xf3442,
        0xf3636, 0xf384a, 0xf3a3d, 0xf3c51, 0xf3e46, 0xf403b, 0xf424e, 0xf4443, 0xf4638, 0xf484c,
        0xf4a3f, 0xf4c52, 0xf4e48, 0xf503c, 0xf524f, 0xf5445, 0xf5639, 0xf584d, 0xf5a42, 0xf5c35,
        0xf5e49, 0xf603e, 0xf6251, 0xf6446, 0xf663b, 0xf684f, 0xf6a43, 0xf6c37, 0xf6e4b, 0xf703f,
        0xf7252, 0xf7447, 0xf763c, 0xf7850, 0xf7a45, 0xf7c39, 0xf7e4d, 0xf8042, 0xf8254, 0xf8449,
        0xf863d, 0xf8851, 0xf8a46, 0xf8c3b, 0xf8e4f, 0xf9044, 0xf9237, 0xf944a, 0xf963f, 0xf9853,
        0xf9a47, 0xf9c3c, 0xf9e50, 0xfa045, 0xfa238, 0xfa44c, 0xfa641, 0xfa836, 0xfaa49, 0xfac3d,
        0xfae52, 0xfb047, 0xfb23a, 0xfb44e, 0xfb643, 0xfb837, 0xfba4a, 0xfbc3f, 0xfbe53, 0xfc048,
        0xfc23c, 0xfc450, 0xfc645, 0xfc839, 0xfca4c, 0xfcc41, 0xfce36, 0xfd04a, 0xfd23d, 0xfd451,
        0xfd646, 0xfd83a, 0xfda4d, 0xfdc43, 0xfde37, 0xfe04b, 0xfe23f, 0xfe453, 0xfe648, 0xfe83c,
        0xfea4f, 0xfec44, 0xfee38, 0xff04c, 0xff241, 0xff436, 0xff64a, 0xff83e, 0xffa51, 0xffc46,
        0xffe3a, 0x10004e, 0x100242, 0x100437, 0x10064b, 0x100841, 0x100a53, 0x100c48, 0x100e3c,
        0x10104f, 0x101244, 0x101438, 0x10164c, 0x101842, 0x101a35, 0x101c49, 0x101e3d, 0x102051,
        0x102245, 0x10243a, 0x10264e, 0x102843, 0x102a37, 0x102c4b, 0x102e3f, 0x103053, 0x103247,
        0x10343b, 0x10364f, 0x103845, 0x103a38, 0x103c4c, 0x103e42, 0x104036, 0x104249, 0x10443d,
        0x104651, 0x104846, 0x104a3a, 0x104c4e, 0x104e43, 0x105038, 0x10524a, 0x10543e, 0x105652,
        0x105847, 0x105a3b, 0x105c4f, 0x105e45, 0x106039, 0x10624c, 0x106441, 0x106635, 0x106849,
        0x106a3d, 0x106c51, 0x106e47, 0x10703c, 0x10724f, 0x107444, 0x107638, 0x10784c, 0x107a3f,
        0x107c53, 0x107e48
    };
}
