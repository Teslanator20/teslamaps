package com.teslamaps.adm.misc;

import com.teslamaps.adm.Adm;
import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.dungeon.DungeonManager;
import com.teslamaps.player.PlayerTracker;
import com.teslamaps.registry.Feature;
import com.teslamaps.registry.HudEditElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Player;

import java.util.Locale;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Ported from ADM's misc/Timers.kt: run countdowns in server ticks, each its own HUD
public final class Timers {
    private static final int CAMP_TICKS = 50 * 20;
    private static final int PORTAL_TICKS = 4 * 20;
    private static final int PORTAL_TEXT = 36;
    private static final int EXIT_CORE_TEXT = 16;
    private static final int NECRON_DPS = 89;

    private static final String WATCHER = "[BOSS] The Watcher: ";
    private static final String WATCHER_DONE = "[BOSS] The Watcher: You have proven yourself. You may pass.";
    private static final String GOLDOR_START = "[BOSS] Goldor: Who dares trespass into my domain?";
    private static final String CORE_OPENING = "The Core entrance is opening!";
    private static final String GATE = "The gate has been destroyed!";
    private static final Pattern TASK = Pattern.compile("^(.{1,16}) (activated|completed) a (terminal|lever|device)! \\((\\d)/(\\d)\\)$");
    private static final Set<String> NECRON_START = Set.of(
            "[BOSS] Necron: You went further than any human before, congratulations.",
            "[BOSS] Necron: Finally, I heard so much about you. The Eye likes you very much.");

    private static final AdmMisc.TickPump pump = new AdmMisc.TickPump();
    private static int serverTicks;
    private static Integer bossAt;
    private static boolean bloodSeen, portalOpen;
    private static int portalUntil;
    private static boolean coreOpen;
    private static int exitCoreUntil;
    private static Integer necronDpsAt;
    // section times
    private static boolean inP3;
    private static int sectionStart, completed, total = 7;
    private static boolean gateBlown;
    private static String shownTime;
    private static long shownAt;

    private Timers() {}

    private static TeslaMapsConfig cfg() {
        return TeslaMapsConfig.get();
    }

    static void register() {
        AdmCore.onWorldLoad(Timers::reset);
        TeslaMapsConfig c = cfg();
        hud("admClearHud", "ADM Clear Countdown", () -> c.admClearCountdown, Timers::clearText, "§a41.3");
        hud("admPortalHud", "ADM Portal Text", () -> c.admPortalText,
                () -> !DungeonManager.isInBossArea() && portalUntil - serverTicks > 0 ? "§d§lPORTAL" : null, "§d§lPORTAL");
        hud("admExitCoreHud", "ADM Exit Core Text", () -> c.admExitCoreText,
                () -> exitCoreUntil - serverTicks > 0 ? "§d§lEXIT CORE" : null, "§d§lEXIT CORE");
        hud("admSectionHud", "ADM Section Time", () -> c.admSectionTime, Timers::sectionText, "§514.35");
        hud("admNecronHud", "ADM Necron DPS", () -> c.admNecronDps, () -> timer(left(necronDpsAt, NECRON_DPS), NECRON_DPS), "§7Necron: §c1.75s");
        Feature.of("AdmTimers").section(Adm.SECTION).when(() -> cfg().admTimers)
                .tick(Timers::tick)
                .serverChat(Timers::onChat)
                .config("ADM Timers", b -> {
                    b.label("Timers");
                    b.toggle("Timers", () -> c.admTimers, v -> c.admTimers = v)
                            .desc("Clear, exit core, section and Necron timers for F7");
                    b.toggle("  Clear Countdown", () -> c.admClearCountdown, v -> c.admClearCountdown = v)
                            .desc("54 s countdown to the boss from blood opening");
                    b.toggle("  Portal Text", () -> c.admPortalText, v -> c.admPortalText = v)
                            .desc("\"PORTAL\" in pink on screen for 1.8 s when the portal spawns");
                    b.toggle("  Exit Core Text", () -> c.admExitCoreText, v -> c.admExitCoreText = v)
                            .desc("Pink EXIT CORE text once everyone leapt in");
                    b.toggle("  Section Time", () -> c.admSectionTime, v -> c.admSectionTime = v)
                            .desc("How long each terminal section took");
                    b.slider("    Section Time Seconds", 0.5f, 10f, () -> c.admSectionTimeSeconds, v -> c.admSectionTimeSeconds = Math.round(v * 2f) / 2f, 1)
                            .desc("How long a section's time stays up");
                    b.toggle("  Necron DPS", () -> c.admNecronDps, v -> c.admNecronDps = v)
                            .desc("Countdown until Necron can first be damaged");
                });
    }

    private static void hud(String prefix, String label, BooleanSupplier on, Supplier<String> live, String sample) {
        HudEditElement el = HudEditElement.of(prefix, label).section(Adm.SECTION).ctx(HudEditElement.HudCtx.DUNGEON)
                .enabled(() -> cfg().admTimers && on.getAsBoolean())
                .size(() -> Minecraft.getInstance().font.width(sample), () -> 9)
                .scaleRange(0.5f, 8f)
                .preview((g, mc, x, y, s) -> draw(g, x, y, s, sample));
        Feature.of("AdmTimers." + prefix).section(Adm.SECTION).when(() -> cfg().admTimers && on.getAsBoolean())
                .hudHiddenInInventory(prefix.toLowerCase(Locale.ROOT), (g, d) -> {
                    if (Minecraft.getInstance().gui.hud.isHidden()) return;
                    String s = live.get();
                    if (s != null) draw(g, el.x(), el.y(), el.scale(), s);
                });
    }

    static void draw(GuiGraphicsExtractor g, int x, int y, float scale, String s) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.text(Minecraft.getInstance().font, s, 0, 0, 0xFFFFFFFF, true);
        g.pose().popMatrix();
    }

    private static String clearText() {
        if (DungeonManager.isInBossArea() || bossAt == null) return null;
        if (DungeonManager.getCurrentFloor().getLevel() != 7) return null;
        int t = bossAt - serverTicks;
        if (t <= 0) return null;
        double left = t / 20.0;
        String colour = left > 30 ? "§a" : left > 20 ? "§e" : "§c";
        return colour + String.format(Locale.ROOT, "%.1f", left);
    }

    private static String sectionText() {
        if (shownTime == null || System.currentTimeMillis() - shownAt > cfg().admSectionTimeSeconds * 1000) return null;
        return shownTime;
    }

    private static Integer left(Integer at, int total) {
        if (at == null) return null;
        int l = at - serverTicks;
        return l >= 1 && l <= total ? l : null;
    }

    private static String colour(int left, int total) {
        if (left >= total * 0.66f) return "§a";
        if (left >= total * 0.33f) return "§6";
        return "§c";
    }

    private static String timer(Integer left, int total) {
        if (left == null) return null;
        return colour(left, total) + String.format(Locale.ROOT, "%.2fs", left / 20.0);
    }

    private static void onChat(String raw) {
        String message = AdmMisc.strip(raw);
        if (message.equals(WATCHER_DONE)) {
            bloodSeen = true;
            portalOpen = true;
            bossAt = serverTicks + PORTAL_TICKS;
            portalUntil = serverTicks + PORTAL_TEXT;
        } else if (message.startsWith(WATCHER) && !bloodSeen) {
            bloodSeen = true;
            bossAt = serverTicks + CAMP_TICKS + PORTAL_TICKS;
        } else if (message.equals(GOLDOR_START)) {
            inP3 = true;
            sectionStart = serverTicks;
            completed = 0; total = 7; gateBlown = false;
        } else if (message.equals(CORE_OPENING)) {
            coreOpen = true;
            if (inP3) sectionDone();
            inP3 = false;
        } else if (NECRON_START.contains(message)) {
            if (necronDpsAt == null) necronDpsAt = serverTicks + NECRON_DPS;
        } else if (inP3 && message.equals(GATE)) {
            if (completed > 0 && completed == total) sectionDone();
            else gateBlown = true;
        } else if (inP3) {
            Matcher m = TASK.matcher(message);
            if (!m.matches()) return;
            int cur = Integer.parseInt(m.group(4)), max = Integer.parseInt(m.group(5));
            if ((cur == max && gateBlown) || cur < completed) sectionDone();
            else { completed = cur; total = max; }
        }
    }

    /** A section's time measured elsewhere (P3 Sim), shown as Section Time. */
    public static void showSectionTime(int ticks) {
        shownTime = "§5" + String.format(Locale.ROOT, "%.2f", ticks / 20.0);
        shownAt = System.currentTimeMillis();
    }

    public static void clearSectionTime() {
        shownTime = null;
    }

    private static void sectionDone() {
        shownTime = "§5" + String.format(Locale.ROOT, "%.2f", (serverTicks - sectionStart) / 20.0);
        shownAt = System.currentTimeMillis();
        sectionStart = serverTicks;
        completed = 0; total = 7; gateBlown = false;
    }

    private static void tick() {
        int n = pump.poll();
        for (int i = 0; i < n; i++) {
            serverTicks++;
            if (bossAt != null) {
                if (!portalOpen && bossAt - serverTicks <= PORTAL_TICKS) bossAt = null;
                else if (bossAt - serverTicks <= 0) bossAt = null;
            }
        }
        watchCore();
    }

    private static void watchCore() {
        if (!coreOpen) return;
        Minecraft mc = Minecraft.getInstance();
        var level = mc.level;
        Player me = mc.player;
        if (level == null || me == null) return;
        String myName = me.getName().getString();
        if (!AdmCore.isDead(myName) && !inCore(me.getX(), me.getY(), me.getZ())) return;
        for (PlayerTracker.DungeonPlayer mate : PlayerTracker.getPlayers()) {
            if (mate.getName().equals(myName) || AdmCore.isDead(mate.getName())) continue;
            Player p = null;
            for (Player q : level.players()) if (q.getName().getString().equals(mate.getName())) { p = q; break; }
            if (p == null || !inCore(p.getX(), p.getY(), p.getZ())) return;
        }
        coreOpen = false;
        exitCoreUntil = serverTicks + EXIT_CORE_TEXT;
    }

    private static boolean inCore(double x, double y, double z) {
        return x >= 39 && x < 71 && y >= 110 && y < 155.5 && z >= 54 && z < 118;
    }

    private static void reset() {
        bossAt = null; bloodSeen = false; portalOpen = false; portalUntil = 0; coreOpen = false; exitCoreUntil = 0;
        necronDpsAt = null;
        inP3 = false; shownTime = null;
    }
}
