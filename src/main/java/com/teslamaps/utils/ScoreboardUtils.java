package com.teslamaps.utils;

import com.teslamaps.TeslaMaps;
import net.minecraft.client.Minecraft;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ScoreboardUtils {
    private static final Pattern COLOR_CODE_PATTERN = Pattern.compile("\u00A7[0-9a-fk-or]", Pattern.CASE_INSENSITIVE);
    private static final Pattern CLEARED_PATTERN = Pattern.compile("Cleared:\\s*(\\d+)%");

    private static List<String> cached = new ArrayList<>();
    private static long cachedTime = -1;

    public static List<String> getScoreboardLines() {
        long now = System.currentTimeMillis();
        if (now - cachedTime < 50) return cached;
        cachedTime = now;

        List<String> lines = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();

        if (mc.level == null) return cached = lines;

        Scoreboard scoreboard = mc.level.getScoreboard();
        Objective objective = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);

        if (objective == null) return cached = lines;

        // bottom row first, the reverse below puts the title on top
        List<net.minecraft.world.scores.PlayerScoreEntry> entries = new ArrayList<>(scoreboard.listPlayerScores(objective));
        entries.sort(java.util.Comparator.comparingInt(net.minecraft.world.scores.PlayerScoreEntry::value)
                .thenComparing(net.minecraft.world.scores.PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER.reversed()));
        for (net.minecraft.world.scores.PlayerScoreEntry e : entries) {
            PlayerTeam team = scoreboard.getPlayersTeam(e.owner());
            if (team == null) continue;
            String line = team.getPlayerPrefix().getString() + team.getPlayerSuffix().getString();
            if (!line.trim().isEmpty()) lines.add(line);
        }

        lines.add(objective.getDisplayName().getString());
        java.util.Collections.reverse(lines);

        return cached = lines;
    }

    /** Text of a location line ("⏣ Village"), null for any other line. */
    public static String areaName(String line) {
        if (line == null) return null;
        String s = cleanLine(line);
        if (s.isEmpty()) return null;
        char c = s.charAt(0);
        if (c != '⏣' && c != 'ф' && c != '\uE067' && c != '\uE020') return null;
        return s.substring(1).trim();
    }

    /** Scoreboard sub-area, "" when none. */
    public static String subArea() {
        for (String line : getScoreboardLines()) {
            String a = areaName(line);
            if (a != null) return a;
        }
        return "";
    }

    public static String cleanLine(String line) {
        return COLOR_CODE_PATTERN.matcher(line).replaceAll("").trim();
    }

    public static String getScoreboardTitle() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return "";

        Scoreboard scoreboard = mc.level.getScoreboard();
        Objective objective = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);

        if (objective == null) return "";

        return objective.getDisplayName().getString();
    }

    public static double getClearPercentage() {
        for (String line : getScoreboardLines()) {
            String clean = cleanLine(line);
            Matcher matcher = CLEARED_PATTERN.matcher(clean);
            if (matcher.find()) {
                try {
                    return Double.parseDouble(matcher.group(1)) / 100.0;
                } catch (NumberFormatException e) {
                    return 0;
                }
            }
        }
        return 0;
    }
}
