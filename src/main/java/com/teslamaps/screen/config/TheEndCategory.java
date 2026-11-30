package com.teslamaps.screen.config;

import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.render.gui.GuiSounds;
import com.teslamaps.render.gui.GuiStyle;
import com.teslamaps.screen.*;
import net.minecraft.client.Minecraft;

public final class TheEndCategory {

    private TheEndCategory() {}

    public static void build(ConfigBuilder b, TeslaMapsConfig config) {
        b.label("End Stone Protector");
        b.toggle("End Stone Protector Tracker", () -> config.endProtector, v -> config.endProtector = v)
                .desc("Tracks the protector stage, spawn and loot");
        b.info("Stage comes from the protector head and the tremor chat line");
        b.info("The Protector tab widget (/tab) is only a fallback");
        b.toggle("  Status HUD", () -> config.endProtectorStatusHud, v -> config.endProtectorStatusHud = v);
        b.toggle("  Loot Tracker HUD", () -> config.endProtectorLootHud, v -> config.endProtectorLootHud = v);
        b.toggle("  Spawn Beacon", () -> config.endProtectorBeacon, v -> config.endProtectorBeacon = v);
        b.toggle("  Spawn World Label", () -> config.endProtectorWorldText, v -> config.endProtectorWorldText = v);
        b.toggle("  Tracer To Spawn", () -> config.endProtectorTracer, v -> config.endProtectorTracer = v).fresh()
                .desc("Line from your crosshair to the spawn marker during stage 4/5");
        b.toggle("  Day 30 Restart Warning", () -> config.endProtectorDay30Warning, v -> config.endProtectorDay30Warning = v).fresh()
                .desc("Warns at stage 4 on day 30+, the lobby may restart first")
                .tags("day", "restart", "reboot", "lobby");
        b.fresh(() -> com.teslamaps.features.theend.DragonFight.config(b));
        b.label("Stage Alerts");
        b.toggle("Protector Stage 4/5 Alert", () -> config.endProtectorStage4Title, v -> config.endProtectorStage4Title = v)
                .desc("Title when the protector reaches stage 4 or 5");
        b.toggle("Stage 4 Duration in Chat", () -> config.endProtectorStage4Duration, v -> config.endProtectorStage4Duration = v)
                .desc("Chat line with how long stage 4 lasted");
        b.label("Fight Summary");
        b.toggle("Protector DPS in Chat", () -> config.endProtectorDpsChat, v -> config.endProtectorDpsChat = v)
                .desc("Chat summary of the fight DPS");
        b.info("Hover the line for the top 3 damagers' DPS");
        b.toggle("Loot Quality in Chat", () -> config.endProtectorLootQualityChat, v -> config.endProtectorLootQualityChat = v)
                .desc("Chat line with your loot quality score");
        b.info("Placement + damage share + zealots; hover shows which drops it reaches");
        b.toggle("Protector Rare Drop Alert", () -> config.endProtectorDropAlert, v -> config.endProtectorDropAlert = v)
                .desc("Title and sound on a rare protector drop");
        b.toggle("  Skip Tier Boost Core", () -> config.endProtectorIgnoreTbc, v -> config.endProtectorIgnoreTbc = v).fresh()
                .desc("Still counted, just no alert");
        b.toggle("  Skip Legendary Golem Pet", () -> config.endProtectorIgnoreLegPet, v -> config.endProtectorIgnoreLegPet = v).fresh();
        b.toggle("  Skip Epic Golem Pet", () -> config.endProtectorIgnoreEpicPet, v -> config.endProtectorIgnoreEpicPet = v).fresh();
        b.button("Reset Loot Counts", () -> {
            config.protectorTierBoostCores = 0;
            config.protectorLegendaryPets = 0;
            config.protectorEpicPets = 0;
            TeslaMapsConfig.save();
        }).desc("Sets Tier Boost Core and golem pet counts to 0");
    }
}
