package com.teslamaps.screen.config;

import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.render.gui.GuiSounds;
import com.teslamaps.render.gui.GuiStyle;
import com.teslamaps.screen.*;
import net.minecraft.client.Minecraft;

public final class BloodCampCategory {

    private BloodCampCategory() {}

    public static void build(ConfigBuilder b, TeslaMapsConfig config) {
        b.classFilter("Blood Camp: Only as Class", config.bloodCampClasses);
        b.toggle("Blood Camp Move Timer", () -> config.bloodCampMoveTimer, v -> config.bloodCampMoveTimer = v).desc("HUD countdown to the Watcher's move");
        b.toggle("Blood Camp Move Message", () -> config.bloodCampMoveMessage, v -> config.bloodCampMoveMessage = v).desc("Chat line when the Watcher moves");
        b.toggle("Announce Move to Party", () -> config.bloodCampPartyMessage, v -> config.bloodCampPartyMessage = v).desc("Posts the Watcher move in party chat");
        b.label("Self Alert (title + sound)");
        b.toggle("\"KILL BLOOD\" on Watcher move", () -> config.bloodCampMoveAlert, v -> config.bloodCampMoveAlert = v).desc("Title and sound when the Watcher moves");
        b.soundDropdown("  Alert Sound",
                com.teslamaps.utils.SoundOptions.keys(), () -> config.bloodCampMoveSound, v -> config.bloodCampMoveSound = v);
        b.slider("  Alert Volume", 0f, 20f,
                () -> config.bloodCampMoveVolume, v -> config.bloodCampMoveVolume = v);
        b.label("Return to Blood Timer");
        b.toggle("Return to Blood Timer", () -> config.bloodReturnTimer, v -> config.bloodReturnTimer = v).desc("Estimated time left to get back to blood");
        b.label("Spawn Boxes (Assist)");
        b.toggle("Blood Camp Assist", () -> config.bloodCampAssist, v -> config.bloodCampAssist = v).desc("Predicts and boxes where blood mobs spawn");
        b.toggle("  Spawn Countdown Text", () -> config.bloodAssistTime, v -> config.bloodAssistTime = v);
        b.slider("    Countdown Decimals", 0f, 3f,
                () -> (float) config.bloodAssistDecimals, v -> config.bloodAssistDecimals = Math.round(v), 0).fresh();
        b.toggle("  Line to Spawn", () -> config.bloodAssistLine, v -> config.bloodAssistLine = v);
        b.toggle("  Camp Mob Sound (cowbell)", () -> config.bloodCampSound, v -> config.bloodCampSound = v).fresh()
                .desc("Cowbell once per mob when it should be hittable");
        b.slider("    Sound Threshold (ticks)", 0f, 10f,
                () -> config.bloodCampSoundTicks, v -> config.bloodCampSoundTicks = v, 1).fresh();
        b.slider("  Box Size", 0.1f, 1.0f,
                () -> config.bloodAssistBoxSize, v -> config.bloodAssistBoxSize = v);
        b.color("  Spawn Box", () -> config.colorBloodSpawn, v -> config.colorBloodSpawn = v);
        b.color("  Position Box", () -> config.colorBloodPosition, v -> config.colorBloodPosition = v);
        b.color("  Final Box", () -> config.colorBloodFinal, v -> config.colorBloodFinal = v);
        b.label("Advanced (tune in-game)");
        b.toggle("Ping Offset", () -> config.bloodAssistPingOffset, v -> config.bloodAssistPingOffset = v).desc("Uses your ping as the spawn offset");
        b.slider("Manual Offset (ms)", 0f, 300f,
                () -> config.bloodAssistManualOffset, v -> config.bloodAssistManualOffset = v).desc("Spawn offset when Ping Offset is off");
        b.slider("Tick Offset", -100f, 100f,
                () -> (float) config.bloodAssistOffset, v -> config.bloodAssistOffset = Math.round(v)).desc("Shifts the predicted spawn time (ms)");
        b.slider("Spawn Tick", 35f, 41f,
                () -> (float) config.bloodAssistTick, v -> config.bloodAssistTick = Math.round(v)).desc("Server tick the mobs spawn on");
        b.label("Watcher");
        b.toggle("Watcher Kill Alert (blood done)", () -> config.watcherKillAlert, v -> config.watcherKillAlert = v).desc("BLOOD DONE title and ping when the camp ends");
        b.toggle("Watcher Stats HUD", () -> config.watcherHud, v -> config.watcherHud = v).desc("Watcher dialogue, move and total times on screen");
        b.slider("  Watcher HUD Scale", 0.5f, 2.0f,
                () -> config.watcherHudScale, v -> config.watcherHudScale = v, 1);
        b.toggle("  Show for All Classes (not only Mage)", () -> config.watcherHudAllClasses, v -> config.watcherHudAllClasses = v).fresh();
        b.dropdown("  Time Format", new String[]{"Real Time", "Server Ticks", "Both"},
                () -> switch (config.watcherTimeFormat) { case 1 -> "Server Ticks"; case 2 -> "Both"; default -> "Real Time"; },
                v -> config.watcherTimeFormat = switch (v) { case "Server Ticks" -> 1; case "Both" -> 2; default -> 0; }).fresh();
        b.toggle("Watcher Splits in Chat (blood done)", () -> config.watcherChatSplits, v -> config.watcherChatSplits = v).fresh().desc("Prints the blood split times when it ends");
        b.toggle("Watcher Bossbar Kill Counter", () -> config.watcherBossbarKills, v -> config.watcherBossbarKills = v).fresh()
                .desc("Adds \"n/total\" kills to the Watcher boss bar");
        b.toggle("Hide Watcher Bossbar Outside Blood", () -> config.watcherBossbarHide, v -> config.watcherBossbarHide = v).fresh().desc("Watcher boss bar only shows in the blood room");
    }
}
