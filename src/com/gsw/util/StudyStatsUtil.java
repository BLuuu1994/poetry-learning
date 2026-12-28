package com.gsw.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 学习打卡连续天数与热力格计算（纯函数，便于单元测试） */
public final class StudyStatsUtil {

    private StudyStatsUtil() {}

    /**
     * 连续学习天数：今天已学则从今日往回数；今天尚未学则从昨日往回数（不打断昨日刚积累的连续记录）。
     */
    public static int currentStreak(Set<LocalDate> activeDates, LocalDate today) {
        if (activeDates == null || activeDates.isEmpty() || today == null) return 0;
        LocalDate cursor = activeDates.contains(today) ? today : today.minusDays(1);
        int streak = 0;
        while (activeDates.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    public static class HeatCell {
        private final String date;
        private final int count;
        private final int level;

        public HeatCell(String date, int count, int level) {
            this.date = date;
            this.count = count;
            this.level = level;
        }
        public String getDate() { return date; }
        public int getCount() { return count; }
        public int getLevel() { return level; }
        public String getLabel() {
            return count > 0 ? (date + " · 学习互动 " + count + " 次") : (date + " · 未学习");
        }
    }

    public static final int MAX_ACTIVE_PLANS = 50;

    /** 校验目标日期：必须为今天至未来 365 天之内，返回错误文案或 null（合法） */
    public static String validateTargetDate(LocalDate target, LocalDate today) {
        if (target == null) return "请选择背诵截止日期";
        if (target.isBefore(today)) return "截止日期不能早于今天";
        if (target.isAfter(today.plusDays(365))) return "截止日期最远不能超过 365 天后";
        return null;
    }

    public static int heatLevel(int count) {
        if (count <= 0) return 0;
        if (count <= 2) return 1;
        if (count <= 5) return 2;
        if (count <= 9) return 3;
        return 4;
    }

    /** 生成最近 days 天的热力格（按时间升序） */
    public static List<HeatCell> buildHeatmap(Map<String, Integer> counts, LocalDate today, int days) {
        List<HeatCell> list = new ArrayList<>();
        DateTimeFormatter fmt = DateTimeFormatter.ISO_LOCAL_DATE;
        for (int i = days - 1; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            Integer c = counts == null ? null : counts.get(d.format(fmt));
            int val = c == null ? 0 : c;
            list.add(new HeatCell(d.format(fmt), val, heatLevel(val)));
        }
        return list;
    }
}
