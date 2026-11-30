package com.teslamaps.profileviewer.data;

public class SkillData {
    private final String displayName;
    private final double totalXp;
    private final String apiKey;
    private final int level;
    private final double progressXp;
    private final double xpToNext;
    private final double progress;

    private static final double[] SKILL_XP_TABLE = {
            0, 50, 175, 375, 675, 1175, 1925, 2925, 4425, 6425,
            9925, 14925, 22425, 32425, 47425, 67425, 97425, 147425, 222425, 322425,
            522425, 822425, 1222425, 1722425, 2322425, 3022425, 3822425, 4722425, 5722425, 6822425,
            8022425, 9322425, 10722425, 12222425, 13822425, 15522425, 17322425, 19222425, 21222425, 23322425,
            25522425, 27822425, 30222425, 32722425, 35322425, 38072425, 40972425, 44072425, 47472425, 51172425,
            55172425, 59472425, 64072425, 68972425, 74172425, 79672425, 85472425, 91572425, 97972425, 104672425,
            111672425
    };

    private static final double[] SOCIAL_XP_TABLE = {
            0, 50, 150, 300, 550, 1050, 1800, 2800, 4050, 5550,
            7550, 10050, 13050, 16800, 21300, 27300, 35300, 45300, 57800, 72800,
            92800, 117800, 147800, 182800, 222800, 272800
    };

    private static final double[] RUNECRAFTING_XP_TABLE = {
            0, 50, 150, 275, 435, 635, 885, 1200, 1600, 2100,
            2725, 3510, 4510, 5760, 7360, 9360, 11825, 14950, 18950, 23950,
            30150, 37950, 47750, 59950, 75250, 94300
    };

    // past the cap hypixel keeps levelling: 7.6M for the first one, growing by the slope,
    // and the slope doubles every tenth level
    private static final double OVERFLOW_BASE = 7_000_000;
    private static final double OVERFLOW_SLOPE = 600_000;

    private final int overflowLevel;
    private final double overflowProgressXp;
    private final double overflowXpToNext;
    private final double overflowProgress;

    public static double xpForLevel(int level) {
        return SKILL_XP_TABLE[Math.max(0, Math.min(SKILL_XP_TABLE.length - 1, level))];
    }

    public SkillData(String displayName, double totalXp, String apiKey) {
        this(displayName, totalXp, apiKey, 60);
    }

    public SkillData(String displayName, double totalXp, String apiKey, int cap) {
        this.displayName = displayName;
        this.totalXp = totalXp;
        this.apiKey = apiKey;

        double[] table = apiKey.equals("runecrafting") ? RUNECRAFTING_XP_TABLE
                : apiKey.equals("social") ? SOCIAL_XP_TABLE : SKILL_XP_TABLE;
        int maxLevel = Math.min(table.length - 1, Math.max(1, cap));

        int lvl = 0;
        for (int i = 0; i <= maxLevel; i++) {
            if (totalXp >= table[i]) {
                lvl = i;
            } else {
                break;
            }
        }
        this.level = lvl;

        if (lvl < maxLevel) {
            double currentLevelXp = table[lvl];
            double nextLevelXp = table[lvl + 1];
            this.progressXp = totalXp - currentLevelXp;
            this.xpToNext = nextLevelXp - currentLevelXp;
            this.progress = xpToNext > 0 ? progressXp / xpToNext : 1.0;
        } else {
            this.progressXp = 0;
            this.xpToNext = 0;
            this.progress = 1.0;
        }

        // only the 60 skills overflow, runecrafting/social stop at their cap
        if (lvl < maxLevel || maxLevel < 60) {
            this.overflowLevel = level;
            this.overflowProgressXp = progressXp;
            this.overflowXpToNext = xpToNext;
            this.overflowProgress = progress;
        } else {
            double remaining = totalXp - table[maxLevel];
            int extra = 0;
            double slope = OVERFLOW_SLOPE;
            double next = OVERFLOW_BASE + slope;
            while (remaining >= next) {
                remaining -= next;
                extra++;
                next += slope;
                if ((maxLevel + extra) % 10 == 0) slope *= 2;
            }
            this.overflowLevel = maxLevel + extra;
            this.overflowProgressXp = remaining;
            this.overflowXpToNext = next;
            this.overflowProgress = next > 0 ? remaining / next : 1.0;
        }
    }

    public String getDisplayName() { return displayName; }
    public double getTotalXp() { return totalXp; }
    public String getApiKey() { return apiKey; }
    public int getLevel() { return level; }
    public double getProgressXp() { return progressXp; }
    public double getXpToNext() { return xpToNext; }
    public double getProgress() { return progress; }

    public int getOverflowLevel() { return overflowLevel; }
    public double getOverflowProgress() { return overflowProgress; }
    public boolean hasOverflow() { return overflowLevel > level; }

    public String getFormattedProgress() {
        if (xpToNext == 0) return "MAX";
        return formatNumber(progressXp) + " / " + formatNumber(xpToNext);
    }

    public String getFormattedOverflowProgress() {
        if (overflowXpToNext == 0) return "MAX";
        return formatNumber(overflowProgressXp) + " / " + formatNumber(overflowXpToNext);
    }

    public String getFormattedTotalXp() {
        return formatNumber(totalXp);
    }

    /** Billions got no step of their own, so a maxed skill read 2367.4M. */
    private static String formatNumber(double num) {
        if (num >= 1_000_000_000) {
            return String.format(java.util.Locale.ROOT, "%.3fB", num / 1_000_000_000);
        } else if (num >= 1_000_000) {
            return String.format(java.util.Locale.ROOT, "%.1fM", num / 1_000_000);
        } else if (num >= 1_000) {
            return String.format(java.util.Locale.ROOT, "%.1fK", num / 1_000);
        } else {
            return String.format(java.util.Locale.ROOT, "%.0f", num);
        }
    }
}
