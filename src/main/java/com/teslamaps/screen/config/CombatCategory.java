package com.teslamaps.screen.config;

import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.render.gui.GuiSounds;
import com.teslamaps.render.gui.GuiStyle;
import com.teslamaps.screen.*;
import net.minecraft.client.Minecraft;

public final class CombatCategory {

    private CombatCategory() {}

    public static void build(ConfigBuilder b, TeslaMapsConfig config) {
        b.label("Slayer");
        b.info("Slayer kills/bosses live in the Tracker HUD under Skills");
        b.toggle("Only Track Own Slayer Boss", () -> config.slayerOnlyOwnBoss, v -> config.slayerOnlyOwnBoss = v).desc("Ignores other players' slayer bosses");
        b.info("Your boss always wins; a boss you hit is tracked too");
        b.toggle("Boss ESP", () -> config.slayerBossESP, v -> config.slayerBossESP = v).desc("Highlights your slayer boss");
        b.toggle("  Tracer To Boss", () -> config.slayerBossTracer, v -> config.slayerBossTracer = v).fresh()
                .desc("Line from the crosshair to the tracked slayer boss");
        b.toggle("  Demon Attunement Colors", () -> config.slayerAttunementDemons, v -> config.slayerAttunementDemons = v).fresh()
                .desc("Inferno: demons get their Hellion Shield colour");
        b.toggle("Miniboss ESP", () -> config.slayerMinibossESP, v -> config.slayerMinibossESP = v).desc("Highlights slayer minibosses");
        b.toggle("  Include Flare Demon", () -> config.slayerFlareDemon, v -> config.slayerFlareDemon = v).fresh()
                .desc("Inferno: Flare Demons count as slayer minibosses too");
        b.toggle("Miniboss Tracers", () -> config.slayerMinibossTracer, v -> config.slayerMinibossTracer = v).desc("Lines to slayer minibosses");
        b.slider("  Tracer Width", 1f, 5f, () -> config.slayerMinibossTracerWidth, v -> config.slayerMinibossTracerWidth = v, 1).fresh();
        b.slider("  Tracer Range (0 = any)", 0f, 64f, () -> (float) config.slayerMinibossTracerRange,
                v -> config.slayerMinibossTracerRange = Math.round(v), 0).fresh();
        b.toggle("  Only With Line Of Sight", () -> config.slayerMinibossTracerSight, v -> config.slayerMinibossTracerSight = v).fresh();
        b.toggle("  Mark Cocooned Minibosses", () -> config.slayerMinibossCocoon, v -> config.slayerMinibossCocoon = v).fresh().legit()
                .desc("Box (and tracer) on cocooned minibosses");
        b.toggle("Slayer Alerts", () -> config.slayerAlerts, v -> config.slayerAlerts = v).desc("Title and sound for boss, cocoon and miniboss");
        b.toggle("  Boss Spawn Title", () -> config.slayerAlertSpawnTitle, v -> config.slayerAlertSpawnTitle = v);
        b.toggle("  Boss Spawn Sound", () -> config.slayerAlertSpawnSound, v -> config.slayerAlertSpawnSound = v);
        b.toggle("  Cocoon Title", () -> config.slayerAlertCocoonTitle, v -> config.slayerAlertCocoonTitle = v);
        b.toggle("  Cocoon Sound", () -> config.slayerAlertCocoonSound, v -> config.slayerAlertCocoonSound = v);
        b.toggle("  Miniboss Title", () -> config.slayerAlertMinibossTitle, v -> config.slayerAlertMinibossTitle = v);
        b.toggle("  Miniboss Sound", () -> config.slayerAlertMinibossSound, v -> config.slayerAlertMinibossSound = v);
        b.toggle("  Miniboss Name in Title", () -> config.slayerAlertMinibossName, v -> config.slayerAlertMinibossName = v);
        b.slider("  Title Duration (ticks)", 5, 100, () -> (float) config.slayerAlertTicks,
                v -> config.slayerAlertTicks = Math.round(v), 0);
        b.toggle("  Custom Title Color", () -> config.slayerAlertCustomColor, v -> config.slayerAlertCustomColor = v);
        b.color("    Title Color", () -> config.slayerAlertColor, v -> config.slayerAlertColor = v);
        b.label("Slayer Kill Time");
        b.toggle("Slayer Kill Time in Chat", () -> config.slayerKillChat, v -> config.slayerKillChat = v).desc("Chat line with how long the boss took");
        b.info("Timed from the scoreboard's \"Slay the boss!\" line to the kill");
        b.toggle("  Show Server Ticks", () -> config.slayerKillTicks, v -> config.slayerKillTicks = v);
        b.toggle("Slayer Personal Bests", () -> config.slayerKillPb, v -> config.slayerKillPb = v).desc("Tracks your fastest kill per slayer and tier");
        b.info("One PB per slayer and tier, per profile. /tmap slayerpb lists them");
        b.channel("  Post New PB", () -> config.slayerPbChannel, v -> config.slayerPbChannel = v);
        b.label("Bestiary");
        b.toggle("Bestiary HUD (kills/h and tier ETA)", () -> config.bestiaryTracker, v -> config.bestiaryTracker = v).desc("Kills per hour and time to the next tier");
        b.info("Reads the Bestiary block in the tab list");
        b.toggle("  Auto Track Non-Maxed",
                () -> config.bestiaryAutoTrack, v -> config.bestiaryAutoTrack = v);
        b.info("Adds every non-maxed mob the tab shows, drops maxed ones");
        b.info("/tmap be add|remove <mob>, /tmap be auto|clear");
        b.info("Shows nothing until a mob was added");
        b.info("Kills to max ship with the mod, the Bestiary menu corrects them");
    }
}
