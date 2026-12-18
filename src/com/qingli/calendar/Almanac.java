package com.qingli.calendar;

import java.util.List;

/**
 * 黄历信息：干支、建除十二神、冲煞、五行纳音、宜忌等（传统历法推算，仅供文化参考）。
 */
public final class Almanac {

    private static final String[] JIAN_CHU_YI = {
            "出行,上任,会友,上书,见工",                 // 建
            "除服,疗病,出行,拆卸,入宅",                 // 除
            "祈福,祭祀,结亲,开市,交易",                 // 满
            "祭祀,修饰垣墙,平治道涂",                   // 平
            "祭祀,祈福,嫁娶,进人口,移徙,安床",          // 定
            "祈福,祭祀,求子,结婚,立约,交易",            // 执
            "求医,治病,破屋,坏垣",                      // 破
            "祭祀,祈福,安床,出行,交易,纳财",            // 危
            "嫁娶,开市,修造,动土,出行,安床,入宅",       // 成
            "祭祀,求财,纳财,纳畜,捕捉",                 // 收
            "祭祀,祈福,开市,交易,出行,入宅,动土,求医",  // 开
            "祭祀,祈福,筑堤,埋穴,安葬"                  // 闭
    };

    private static final String[] JIAN_CHU_JI = {
            "动土,开仓,嫁娶,纳采",       // 建
            "求官,上任,开张,搬家,探病",   // 除
            "服药,求医,栽种,动土,迁移",   // 满
            "移徙,入宅,嫁娶,开市,安葬",   // 平
            "诉讼,出行,交涉",             // 定
            "开市,出财,搬家,出行",        // 执
            "动土,出行,移徙,开市,修造,嫁娶", // 破
            "登高,行船,安葬,入宅",        // 危
            "诉讼,争讼",                  // 成
            "开市,安葬,破土,出行,嫁娶",   // 收
            "安葬,破土",                  // 开
            "开市,出行,嫁娶,动土,针灸"    // 闭
    };

    private static final String[] JIAN_CHU_DESC = {
            "建者，健也，万物生育之气。宜出行谋事，忌动土兴工。",
            "除者，除旧布新。宜疗病除服、扫舍去秽，忌求官上任。",
            "满者，丰收盈满。宜祈福结亲、开市交易，忌服药求医。",
            "平者，平常安稳。宜修饰墙垣、平治道路，忌婚嫁移徙。",
            "定者，安定成事。宜祭祀嫁娶、入宅安床，忌诉讼出行。",
            "执者，操持守成。宜祈福立约、求子交易，忌开市远行。",
            "破者，破败之日。宜破屋坏垣、求医治病，忌诸般吉事。",
            "危者，危险之日。宜祭祀安床，忌登高行船、入宅安葬。",
            "成者，成就之日。宜嫁娶开市、修造入宅，忌诉讼争端。",
            "收者，收获之日。宜纳财纳畜、捕捉收敛，忌开市安葬。",
            "开者，开通之日。宜开市交易、出行祈福，忌安葬破土。",
            "闭者，闭藏之日。宜筑堤埋穴、休养生息，忌开市出行。"
    };

    private static final String[] XIU_LUCK = {
            "吉", "凶", "凶", "吉", "凶", "吉", "吉", "吉", "凶", "凶", "凶", "凶", "吉", "吉",
            "凶", "吉", "吉", "凶", "吉", "凶", "吉", "吉", "凶", "凶", "凶", "吉", "凶", "吉"
    };

    /** 二十八宿全名，如「房日兔」「角木蛟」 */
    private static final String[] XIU_FULL = {
            "角木蛟", "亢金龙", "氐土貉", "房日兔", "心月狐", "尾火虎", "箕水豹",
            "斗木獬", "牛金牛", "女土蝠", "虚日鼠", "危月燕", "室火猪", "壁水貐",
            "奎木狼", "娄金狗", "胃土雉", "昴日鸡", "毕月乌", "觜火猴", "参水猿",
            "井木犴", "鬼金羊", "柳土獐", "星日马", "张月鹿", "翼火蛇", "轸水蚓"
    };

    /** 十二值神（黄道 / 黑道日） */
    private static final String[] ZHI_SHEN = {"青龙", "明堂", "天刑", "朱雀", "金匮", "天德",
            "白虎", "玉堂", "天牢", "玄武", "司命", "勾陈"};
    private static final boolean[] ZHI_SHEN_GOOD = {true, true, false, false, true, true,
            false, true, false, false, true, false};

    /** 建除十二神对应的吉神宜趋 */
    private static final String[] JI_SHEN = {
            "天恩 月空 四相 守日", "天德 月德 天恩 四相", "天巫 福德 驿马 天仓",
            "天恩 四相 民日 天巫", "三合 临日 时阴 六仪", "天恩 四相 时德 要安",
            "天恩 驿马 天后 解神", "天恩 母仓 天医 天德", "三合 天喜 天医 天德",
            "母仓 金堂 宝光 天德", "月恩 四相 生气 时阳", "月恩 四相 续世 天医"
    };

    /** 建除十二神对应的凶神宜忌 */
    private static final String[] XIONG_SHEN = {
            "月建 土府 八专 小时", "月害 大时 血支 五虚", "大耗 灾煞 天火 月厌",
            "河魁 大时 月害 五虚", "月厌 地火 死气 往亡", "月害 天刑 月刑 大时",
            "月破 大耗 四击 九焦", "月煞 月虚 四击 血支", "月厌 地火 四耗 五墓",
            "河魁 大时 月刑 劫煞", "灾煞 天火 四忌 九空", "月煞 血支 五虚 土符"
    };

    /* 财神 / 喜神 / 福神 / 阳贵 方位，按日干（甲…癸） */
    private static final String[] CAI_SHEN = {"东北", "东北", "西南", "西南", "正北", "正北",
            "正东", "正东", "正南", "正南"};
    private static final String[] XI_SHEN = {"东北", "西北", "西南", "正南", "东南",
            "东北", "西北", "西南", "正南", "东南"};
    private static final String[] FU_SHEN = {"东南", "正东", "正东", "正南", "正北",
            "西南", "西南", "西北", "西北", "正西"};
    private static final String[] YANG_GUI = {"西南", "正北", "西北", "西北", "东北",
            "正北", "东北", "东北", "正东", "正东"};

    /* 胎神：日干定所在，日支定方位 */
    private static final String[] TAI_SHEN_GAN = {"门", "碓磨", "厨灶", "仓库", "房床"};
    private static final String[] TAI_SHEN_ZHI = {"门外正北", "房内东北", "房内东北", "房内正东",
            "房内东南", "房内东南", "房内正南", "房内西南", "房内西南", "门外东南",
            "房内西北", "房内西北"};

    /* 彭祖百忌：天干、地支各一句八字 */
    private static final String[] PENG_ZU_GAN = {"甲不开仓财物耗散", "乙不栽植千株不长", "丙不修灶必见灾殃",
            "丁不剃头头必生疮", "戊不受田田主不祥", "己不破券二比并亡", "庚不经络织机虚张",
            "辛不合酱主人不尝", "壬不汲水更难提防", "癸不词讼理弱敌强"};
    private static final String[] PENG_ZU_ZHI = {"子不问卜自惹祸殃", "丑不冠带主不还乡", "寅不祭祀神鬼不尝",
            "卯不穿井水泉不香", "辰不哭泣必主重丧", "巳不远行财物伏藏", "午不苫盖屋主更张",
            "未不服药毒气入肠", "申不安床鬼祟入房", "酉不会客醉坐颠狂", "戌不吃犬作怪上床",
            "亥不嫁娶不利新郎"};

    public final int year, month, day, week;
    public final Lunar.LDate lunar;
    public final String ganZhiYear, ganZhiMonth, ganZhiDay;
    public final String zodiac, naYin, constellation, weekName, lunarFull;
    public final String jianChu, jianChuDesc, chong, sha, xiu, xiuLuck, phase;
    public final String chongShort;
    public final String term;
    public final List<String> festivals;
    public final String[] yi;
    public final String[] ji;

    /* 新版黄历页用到的补充信息 */
    public final String zhiShen, caiShen, xiShen, fuShen, yangGui, taiShen, xiuFull;
    public final boolean zhiShenGood;
    public final String pengZuGan, pengZuZhi;
    public final String[] jiShen, xiongShen;
    public final int huangDiYear;

    private Almanac(int y, int m, int d) {
        year = y;
        month = m;
        day = d;
        week = Lunar.dayOfWeek(y, m, d);
        weekName = "星期" + "日一二三四五六".charAt(week);
        lunar = Lunar.fromSolar(y, m, d);
        lunarFull = lunar.full();
        ganZhiYear = Lunar.solarYearGanZhi(y, m, d);
        ganZhiMonth = Lunar.monthGanZhi(y, m, d);
        int dIdx = Lunar.dayGanZhiIndex(y, m, d);
        ganZhiDay = Lunar.jiaZi(dIdx);
        zodiac = Lunar.zodiac(lunar.year);
        naYin = Lunar.naYin(dIdx);
        constellation = Lunar.constellation(m, d);
        term = SolarTerm.termNameOfDay(y, m, d);
        festivals = Holiday.of(y, m, d);
        phase = phaseOf(lunar);

        int monthZhi = "子丑寅卯辰巳午未申酉戌亥".indexOf(ganZhiMonth.charAt(1));
        int dayZhi = "子丑寅卯辰巳午未申酉戌亥".indexOf(ganZhiDay.charAt(1));
        int jc = ((dayZhi - monthZhi) % 12 + 12) % 12;
        jianChu = Lunar.JIAN_CHU[jc];
        jianChuDesc = JIAN_CHU_DESC[jc];
        yi = JIAN_CHU_YI[jc].split(",");
        ji = JIAN_CHU_JI[jc].split(",");

        int chongZhi = (dayZhi + 6) % 12;
        chong = "冲" + Lunar.ZODIAC[chongZhi] + "（" + Lunar.ZHI[chongZhi] + "）";
        chongShort = "冲" + Lunar.ZODIAC[chongZhi];
        // 申子辰煞南，巳酉丑煞东，寅午戌煞北，亥卯未煞西
        if (dayZhi == 0 || dayZhi == 4 || dayZhi == 8) sha = "煞南";
        else if (dayZhi == 1 || dayZhi == 5 || dayZhi == 9) sha = "煞东";
        else if (dayZhi == 2 || dayZhi == 6 || dayZhi == 10) sha = "煞北";
        else sha = "煞西";

        int xiuIdx = (int) ((Lunar.toJDN(y, m, d) + 11) % 28);
        xiu = Lunar.XIU_28[xiuIdx] + "宿";
        xiuLuck = XIU_LUCK[xiuIdx];
        xiuFull = XIU_FULL[xiuIdx];

        /* 值神：青龙随月支起，阳月子、丑月戌…依次顺排 */
        int qingLongZhi = (2 * monthZhi + 8) % 12;
        int zs = ((dayZhi - qingLongZhi) % 12 + 12) % 12;
        zhiShen = ZHI_SHEN[zs];
        zhiShenGood = ZHI_SHEN_GOOD[zs];

        int ganIdx = dIdx % 10;
        caiShen = CAI_SHEN[ganIdx];
        xiShen = XI_SHEN[ganIdx];
        fuShen = FU_SHEN[ganIdx];
        yangGui = YANG_GUI[ganIdx];
        taiShen = TAI_SHEN_GAN[ganIdx % 5] + TAI_SHEN_ZHI[dayZhi];
        pengZuGan = PENG_ZU_GAN[ganIdx];
        pengZuZhi = PENG_ZU_ZHI[dayZhi];
        jiShen = JI_SHEN[jc].split(" ");
        xiongShen = XIONG_SHEN[jc].split(" ");
        huangDiYear = y + 2697;
    }

    public static Almanac of(int y, int m, int d) {
        return new Almanac(y, m, d);
    }

    private static String phaseOf(Lunar.LDate ld) {
        int d = ld.day;
        if (d == 1) return "朔月";
        if (d <= 6) return "蛾眉月";
        if (d == 7 || d == 8) return "上弦月";
        if (d <= 14) return "盈凸月";
        if (d == 15) return "望月";
        if (d <= 21) return "亏凸月";
        if (d == 22 || d == 23) return "下弦月";
        return "残月";
    }

    /** 三伏 / 数九 阶段，无则返回 null */
    public String fuJiu() {
        int[] r = fuPhase(year, month, day);
        if (r != null) {
            return (r[0] == 0 ? "初伏" : r[0] == 1 ? "中伏" : "末伏") + "第" + r[1] + "天";
        }
        return ninePhase(year, month, day);
    }

    /** 返回 {伏阶段(0初/1中/2末), 第几天} */
    public static int[] fuPhase(int y, int m, int d) {
        long jdn = Lunar.toJDN(y, m, d);
        int[][] t = SolarTerm.termsOfYear(y);
        int[] xiaZhi = null, liQiu = null;
        for (int[] row : t) {
            if (row[2] == 11) xiaZhi = row;
            if (row[2] == 14) liQiu = row;
        }
        if (xiaZhi == null || liQiu == null) return null;
        long xz = Lunar.toJDN(y, xiaZhi[0], xiaZhi[1]);
        long lq = Lunar.toJDN(y, liQiu[0], liQiu[1]);

        int geng = 0;
        long fuStart = -1;
        for (long dd = xz; dd < xz + 40; dd++) {
            int[] ymd = Lunar.fromJDN(dd);
            if (Lunar.GAN[Lunar.dayGanZhiIndex(ymd[0], ymd[1], ymd[2]) % 10].equals("庚")) {
                geng++;
                if (geng == 3) {
                    fuStart = dd;
                    break;
                }
            }
        }
        if (fuStart < 0) return null;
        long moStart = -1;
        for (long dd = lq; dd < lq + 15; dd++) {
            int[] ymd = Lunar.fromJDN(dd);
            if (Lunar.GAN[Lunar.dayGanZhiIndex(ymd[0], ymd[1], ymd[2]) % 10].equals("庚")) {
                moStart = dd;
                break;
            }
        }
        if (moStart < 0) return null;
        if (jdn >= fuStart && jdn < fuStart + 10) return new int[]{0, (int) (jdn - fuStart) + 1};
        if (jdn >= fuStart + 10 && jdn < moStart) return new int[]{1, (int) (jdn - fuStart - 10) + 1};
        if (jdn >= moStart && jdn < moStart + 10) return new int[]{2, (int) (jdn - moStart) + 1};
        return null;
    }

    /** 数九：冬至起每九天一个「九」 */
    public static String ninePhase(int y, int m, int d) {
        long jdn = Lunar.toJDN(y, m, d);
        long dz = -1;
        for (int yy : new int[]{y - 1, y}) {
            int[][] t = SolarTerm.termsOfYear(yy);
            for (int[] row : t) {
                if (row[2] == 23) {
                    long cand = Lunar.toJDN(yy, row[0], row[1]);
                    if (cand <= jdn) dz = cand;
                }
            }
        }
        if (dz < 0) return null;
        long diff = jdn - dz;
        if (diff >= 81) return null;
        int n = (int) (diff / 9) + 1;
        return "数九·" + "一二三四五六七八九".charAt(n - 1) + "九第" + (diff % 9 + 1) + "天";
    }

    /** 今日一句提示 */
    public String tip() {
        String f = fuJiu();
        if (f != null && f.startsWith("中伏")) return "三伏天，注意防暑降温，饮食清淡。";
        if (term != null) return "今日" + term + "，节气交替，宜顺时调养。";
        return jianChuDesc;
    }

}
