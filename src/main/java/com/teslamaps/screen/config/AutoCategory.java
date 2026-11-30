package com.teslamaps.screen.config;

import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.render.gui.GuiSounds;
import com.teslamaps.render.gui.GuiStyle;
import com.teslamaps.screen.*;
import net.minecraft.client.Minecraft;

public final class AutoCategory {

    private AutoCategory() {}

    public static void build(ConfigBuilder b, TeslaMapsConfig config) {
        b.label("Auto GFS");
        b.toggle("Auto GFS", () -> config.autoGFS, v -> config.autoGFS = v).desc("Refills pearls, Jerry, TNT and leaps from sacks");
        b.label("Triggers");
        b.toggle("Refill on Dungeon Start", () -> config.autoGFSOnStart, v -> config.autoGFSOnStart = v).desc("Refills when the dungeon run starts");
        b.toggle("Skip While Dead", () -> config.autoGFSSkipDead, v -> config.autoGFSSkipDead = v).fresh().desc("No refill while you are dead");
        b.slider("Min Missing Before Refill", 1f, 16f,
                () -> (float) config.autoGFSMinMissing, v -> config.autoGFSMinMissing = Math.round(v), 0).fresh()
                .desc("Pearls, Jerry, TNT refill only past this many missing");
        b.label("Items to Refill");
        b.toggle("Ender Pearls", () -> config.autoGFSPearls, v -> config.autoGFSPearls = v).desc("Tops up ender pearls to 16");
        b.toggle("Inflatable Jerry", () -> config.autoGFSJerry, v -> config.autoGFSJerry = v).desc("Tops up Inflatable Jerry to 64");
        b.toggle("Superboom TNT", () -> config.autoGFSTNT, v -> config.autoGFSTNT = v).desc("Tops up Superboom TNT to 64");
        b.toggle("Spirit Leaps", () -> config.autoGFSLeaps, v -> config.autoGFSLeaps = v).fresh()
                .desc("Up to 16, only once 4 or more are missing");
        b.toggle("Twilight Arrow Poison (M7)", () -> config.autoGFSTwilight, v -> config.autoGFSTwilight = v).fresh()
                .desc("Refills Twilight arrows at Storm, Core and Wither King");
        b.slider("  Twilight Amount", 4f, 8f,
                () -> (float) config.autoGFSTwilightAmount, v -> config.autoGFSTwilightAmount = Math.round(v), 0).fresh();
        b.keybind("Pearl Refill Key (next 16)", () -> config.autoGFSPearlKey, v -> config.autoGFSPearlKey = v).fresh().desc("Pulls pearls up to the next full stack of 16");
        b.info("Also /tmap ep, ij, sl, sb, dd, tap, twap [amount] (fills up to the amount)").fresh();
        b.label("Get From Sacks");
        b.toggle("Queued GFS", () -> config.gfsQueued, v -> config.gfsQueued = v).desc("Queues /gfs commands so none get dropped");
        b.info("Spaces /gfs out so Hypixel stops dropping them");
        if (com.teslamaps.features.GetFromSacks.SKYHANNI) {
            b.info("§cInactive: SkyHanni handles /gfs");
        }
        b.slider("  Default Amount", 1f, 64f,
                () -> (float) config.gfsDefaultAmount, v -> config.gfsDefaultAmount = v.intValue());
        b.keybind("GFS Key (over a slot)",
                () -> config.gfsKeybind, v -> config.gfsKeybind = v).desc("Hover an item in a menu, press to /gfs all of it");
        b.toggle("Tab-Complete Sack Items", () -> config.gfsSuggestions, v -> config.gfsSuggestions = v);
        b.toggle("Bazaar Fallback", () -> config.gfsBazaar, v -> config.gfsBazaar = v).desc("Offers the missing rest from the bazaar");
        b.toggle("  Mark Item On Bazaar Page", () -> config.bzPurchaseHelper, v -> config.bzPurchaseHelper = v).fresh()
                .desc("Marks the searched item green on the bazaar page");
        b.info("Offers the missing rest from the bazaar");
        b.toggle("Supercraft Grab Link", () -> config.gfsSuperCraft, v -> config.gfsSuperCraft = v).desc("Clickable chat link to grab supercrafted items");

        b.label("Special");
        b.toggle("Auto Draft on Puzzle Fail", () -> config.autoGFSDraft, v -> config.autoGFSDraft = v).desc("Gets Architect's First Draft after a puzzle fail");
        b.dropdown("  Draft Mode", com.teslamaps.features.AutoGFS.DRAFT_MODES,
                () -> config.draftMode, v -> config.draftMode = v).fresh()
                .desc("Click in Chat: clickable line instead of auto /gfs");
        b.toggle("  Also on Party Fails", () -> config.draftPartyFails, v -> config.draftPartyFails = v).fresh();
        b.toggle("  Draft Alert Title", () -> config.autoGFSDraftAlert, v -> config.autoGFSDraftAlert = v);
        b.toggle("  Announce Draft Reset (/pc)", () -> config.autoGFSDraftAnnounce, v -> config.autoGFSDraftAnnounce = v).fresh();
        b.label("Auto Wish");
        b.toggle("Auto Wish (Healer Ult)", () -> config.autoWish, v -> config.autoWish = v).desc("Healer: uses Wish at Maxor enrage and Goldor");
        b.toggle("Last Breath Pull Sound", () -> config.lastBreathSound, v -> config.lastBreathSound = v).desc("Sound that rises while you charge Last Breath");
        b.toggle("  Charge HUD (ticks)", () -> config.lastBreathHud, v -> config.lastBreathHud = v).fresh();
        b.toggle("  Target Per Dragon (M7 P5)", () -> config.lastBreathPerDragon, v -> config.lastBreathPerDragon = v).fresh()
                .desc("Target ticks follow the dragon box you look at");
        b.slider("    Red", 0f, 21f, () -> (float) config.lastBreathRed, v -> config.lastBreathRed = Math.round(v), 0).fresh();
        b.slider("    Orange", 0f, 21f, () -> (float) config.lastBreathOrange, v -> config.lastBreathOrange = Math.round(v), 0).fresh();
        b.slider("    Green", 0f, 21f, () -> (float) config.lastBreathGreen, v -> config.lastBreathGreen = Math.round(v), 0).fresh();
        b.slider("    Blue", 0f, 21f, () -> (float) config.lastBreathBlue, v -> config.lastBreathBlue = Math.round(v), 0).fresh();
        b.slider("    Purple", 0f, 21f, () -> (float) config.lastBreathPurple, v -> config.lastBreathPurple = Math.round(v), 0).fresh();
        b.label("Chests");
        b.toggle("Auto Close Chests", () -> config.autoCloseChests, v -> config.autoCloseChests = v).cheat().desc("Closes dungeon chest screens after the delay below");
        b.slider("  Auto Close Delay (ticks)", 0, 20, () -> (float) config.autoCloseDelay, v -> config.autoCloseDelay = v.intValue());
        b.slider("  Randomization (ticks)", 0, 10, () -> (float) config.autoCloseRandomization, v -> config.autoCloseRandomization = v.intValue());
        b.toggle("Close Chest On Input", () -> config.closeChestOnInput, v -> config.closeChestOnInput = v).desc("Any key press closes an open chest");
        b.label("Movement");
        b.toggle("Auto Sprint", () -> config.autoSprint, v -> config.autoSprint = v).desc("Sprints on its own while you move");
        b.toggle("  In Garden", () -> config.autoSprintGarden, v -> config.autoSprintGarden = v).fresh()
                .desc("Off = no auto sprint in the Garden");
        b.toggle("  Pause With Farming Tool", () -> config.autoSprintFarmTool, v -> config.autoSprintFarmTool = v).fresh()
                .desc("No auto sprint while holding a farming tool");
    }
}
