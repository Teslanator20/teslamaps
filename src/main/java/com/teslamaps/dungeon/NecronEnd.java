package com.teslamaps.dungeon;

// Fallbacks after FishMod's BossPhase/NecronDeath and NoammAddons' F7Listener
import com.teslamaps.features.DungeonCleanEnd;
import com.teslamaps.features.KingRelics;
import com.teslamaps.features.TimerTriggers;
import com.teslamaps.registry.Feature;
import com.teslamaps.utils.ServerTickTimer;
import com.teslamaps.utils.StringUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.LerpingBossEvent;

/** Necron's death in F7/M7, once per run: his last line, or "ARGH!" + empty boss bar, or the Wither King's first line. */
public final class NecronEnd {

    public static final String LINE = "[BOSS] Necron: All this, for nothing...";
    private static final String ARGH = "[BOSS] Necron: ARGH!";
    private static final String WK = "[BOSS] Wither King: You... again?";
    private static final int WAIT_FOR_LINE = 4;
    // his bar empties about a tick before the line would come (relics: 46 ticks after the empty bar, 45 after the line)
    private static final int LINE_AFTER_BAR = 1;

    private static boolean argh, fired;
    private static long zeroTick = -1;
    private static Object lastLevel;

    private NecronEnd() {}

    public static void register() {
        Feature.of("NecronEnd").tick(NecronEnd::tick).serverChat(NecronEnd::onChat);
    }

    private static boolean floor7() {
        DungeonFloor f = DungeonManager.getCurrentFloor();
        return f != null && f.getLevel() == 7 && DungeonManager.isInDungeon();
    }

    private static void onChat(String raw) {
        if (fired || !floor7()) return;
        String t = StringUtil.stripTrim(raw);
        if (t.equals(LINE)) fire(ServerTickTimer.now(), false, "line");
        else if (t.equals(ARGH)) argh = true;
        else if (t.equals(WK)) fire(zeroTick >= 0 ? zeroTick + LINE_AFTER_BAR : ServerTickTimer.now(), true, "wither king");
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != lastLevel) {
            lastLevel = mc.level;
            argh = fired = false;
            zeroTick = -1;
        }
        if (!argh || fired || !floor7()) return;
        long now = ServerTickTimer.now();
        if (zeroTick < 0) {
            if (barEmpty(mc)) zeroTick = now;
        } else if (now - zeroTick >= WAIT_FOR_LINE) {
            fire(zeroTick + LINE_AFTER_BAR, true, "empty bar");
        }
    }

    private static boolean barEmpty(Minecraft mc) {
        var events = ((com.teslamaps.mixin.BossHealthOverlayAccessor) mc.gui.hud.getBossOverlay()).teslamaps$getEvents();
        if (events == null) return false;
        for (LerpingBossEvent ev : events.values()) {
            if (ev.getName() != null && ev.getName().getString().contains("Necron") && ev.getProgress() <= 0f) return true;
        }
        return false;
    }

    private static void fire(long tick, boolean synthetic, String via) {
        fired = true;
        com.teslamaps.TeslaMaps.LOGGER.info("necron end via {}, {} ticks late", via, ServerTickTimer.now() - tick);
        if (synthetic) Splits.onChatMessage(LINE);
        KingRelics.onNecronEnd(tick);
        TimerTriggers.onNecronEnd(tick);
        DungeonCleanEnd.onNecronEnd();
    }
}
