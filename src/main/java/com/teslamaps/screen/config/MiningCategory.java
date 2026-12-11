package com.teslamaps.screen.config;

import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.render.gui.GuiSounds;
import com.teslamaps.render.gui.GuiStyle;
import com.teslamaps.screen.*;
import net.minecraft.client.Minecraft;

public final class MiningCategory {

    private MiningCategory() {}

    public static void build(ConfigBuilder b, TeslaMapsConfig config) {
        b.label("Crystal Hollows Scanner");
        b.toggle("Crystal Hollows Scanner", () -> config.chScanner, v -> config.chScanner = v)
                .desc("Boxes and alerts for Crystal Hollows structures");
        b.info("Scans loaded chunks, boxes + chat alert");
        b.label("Structures");
        b.toggle("Golden Dragon Nest", () -> config.chScanDragon, v -> config.chScanDragon = v)
                .desc("Marks the Golden Dragon nest");
        b.toggle("Crystals (King/Queen/Temple/City/Divan/Bal)", () -> config.chScanCrystals, v -> config.chScanCrystals = v)
                .desc("Marks the big crystals and cities");
        b.toggle("Mob Spots (Corleone/Keys/Xalx/Pete/Odawa)", () -> config.chScanMobSpots, v -> config.chScanMobSpots = v)
                .desc("Marks the special mob and NPC spots");
        b.toggle("Fairy Grottos", () -> config.chScanGrottos, v -> config.chScanGrottos = v)
                .desc("Marks fairy grottos");
        b.toggle("Landmarks (Goblin Hall, Ruined Forge, Mansion, ...)", () -> config.chScanLandmarks, v -> config.chScanLandmarks = v).fresh()
                .desc("26 smaller spots: caverns, forges, railways, trees")
                .tags("structure", "landmark", "goblin hall", "ruined forge", "jade pedestal", "crystal train", "mansion");
        b.label("Display");
        b.toggle("Tracers", () -> config.chScanTracers, v -> config.chScanTracers = v)
                .desc("Lines to the found structures");
        b.toggle("Chat Alert", () -> config.chScanChat, v -> config.chScanChat = v)
                .desc("Chat message when a structure is found");
        b.label("Named Waypoints").fresh();
        b.toggle("Named Waypoints (Chat / Manual / Shared)", () -> config.chWaypoints, v -> config.chWaypoints = v).fresh()
                .desc("Chat, manual or shared waypoints, kept 24h. Needs the scanner")
                .tags("crystal hollows", "waypoint", "coords", "share", "divan", "temple", "queen", "city", "khazad");
        b.toggle("  Read Coords From Chat", () -> config.chWaypointsFromChat, v -> config.chWaypointsFromChat = v).fresh()
                .desc("Named coords in chat become waypoints");
        b.toggle("  Waypoint From Scoreboard Area", () -> config.chWaypointsSubzone, v -> config.chWaypointsSubzone = v).fresh()
                .desc("Entering a known area sets a waypoint there");
        b.toggle("  Keep Across Lobby Rejoins", () -> config.chWaypointsPersist, v -> config.chWaypointsPersist = v).fresh()
                .desc("Waypoints survive a lobby rejoin");
        b.label("Individual Structures").fresh();
        String[] groups = {"Crystals", "Mob Spots", "Fairy Grottos", "Golden Dragon", null, "Landmarks"};
        java.util.Map<String, Integer> names = com.teslamaps.features.WorldScanner.structureNames();
        for (int g = 0; g < groups.length; g++) {
            if (groups[g] == null) continue;
            b.info(groups[g]).fresh();
            for (java.util.Map.Entry<String, Integer> e : names.entrySet()) {
                if (e.getValue() != g) continue;
                String name = e.getKey();
                b.toggle("  " + name, () -> com.teslamaps.features.WorldScanner.structureOn(name), v -> {
                    if (v) config.chScanStructures.remove(name);
                    else config.chScanStructures.put(name, false);
                }).fresh().tags("structure", "crystal hollows");
            }
        }
        b.label("Glacite Corpses");
        b.toggle("Mineshaft Exit Waypoint", () -> config.mineshaftExitWaypoint, v -> config.mineshaftExitWaypoint = v).fresh()
                .desc("Green Exit waypoint where you entered the mineshaft")
                .tags("mineshaft", "exit", "waypoint", "glacite");
        b.toggle("Mineshaft Waypoints", () -> config.mineshaftWaypoints, v -> config.mineshaftWaypoints = v).fresh()
                .desc("Entrance, ladder and corpse waypoints in mineshafts")
                .tags("mineshaft", "glacite", "ladder", "entrance", "corpse", "share", "waypoint",
                        "lapis", "tungsten", "umber", "vanguard", "corpse finder");
        b.toggle("  Entrance", () -> config.mineshaftWpEntrance, v -> config.mineshaftWpEntrance = v).fresh();
        b.toggle("  Ladder", () -> config.mineshaftWpLadder, v -> config.mineshaftWpLadder = v).fresh();
        b.toggle("  Corpse Waypoints", () -> config.mineshaftWpCorpses, v -> config.mineshaftWpCorpses = v).fresh()
                .desc("Shown as soon as loaded, green when looted. /tmap corpse share sends it");
        b.toggle("    Legit Outline (No Walls)", () -> config.mineshaftWpCorpsesLegit, v -> config.mineshaftWpCorpsesLegit = v)
                .desc("Plain outline, no walls, gone once looted");
        b.toggle("    Read Coords From Chat", () -> config.mineshaftWpCorpsesChat, v -> config.mineshaftWpCorpsesChat = v)
                .desc("Coords in party/all chat add a corpse waypoint");
        b.channel("    Share Channel", () -> config.corpseFinderChannel, v -> config.corpseFinderChannel = v);
        b.toggle("  Auto-Share Corpses In Party", () -> config.mineshaftAutoShareCorpses, v -> config.mineshaftAutoShareCorpses = v).fresh()
                .desc("Sends the corpse you stand at to party once");
        b.keybind("  Share Nearest Waypoint Key", () -> config.mineshaftShareKey, v -> config.mineshaftShareKey = v).fresh()
                .desc("Hold to share the nearest waypoint");
        b.label("Drill / Pickaxe Ability");
        b.toggle("Ability Cooldown Display",
                () -> config.pickaxeAbilityDisplay, v -> config.pickaxeAbilityDisplay = v)
                .desc("Pickaxe ability cooldown on the HUD");
        b.toggle("  Only On Mining Islands",
                () -> config.pickaxeAbilityMiningOnly, v -> config.pickaxeAbilityMiningOnly = v);
        b.toggle("  Hide While Available",
                () -> config.pickaxeAbilityOnlyOnCooldown, v -> config.pickaxeAbilityOnlyOnCooldown = v);
        b.toggle("  Show As Bar", () -> config.pickaxeAbilityBar, v -> config.pickaxeAbilityBar = v)
                .desc("Animated cooldown bar");
        b.toggle("    Vertical Bar", () -> config.pickaxeAbilityBarVertical, v -> config.pickaxeAbilityBarVertical = v);
        b.dropdown("    Ready Text", new String[] {"Off", "Right", "Left", "Top", "Bottom"},
                () -> config.pickaxeAbilityReadyText, v -> config.pickaxeAbilityReadyText = v);
        b.color("    Ready Color", () -> config.pickaxeAbilityReadyColor, v -> config.pickaxeAbilityReadyColor = v);
        b.color("    Empty Color", () -> config.pickaxeAbilityEmptyColor, v -> config.pickaxeAbilityEmptyColor = v);
        b.info("Needs the Pickaxe Ability tab widget: /tab");
        b.label("Mineshaft Pity");
        b.toggle("Pity Counter Display",
                () -> config.mineshaftPityDisplay, v -> config.mineshaftPityDisplay = v)
                .desc("Mineshaft pity HUD from the tab widget");
        b.toggle("  Needed To Pity Per Block",
                () -> config.mineshaftPityShowNeeded, v -> config.mineshaftPityShowNeeded = v);
        b.toggle("  Average Blocks Per Mineshaft",
                () -> config.mineshaftPityShowAverage, v -> config.mineshaftPityShowAverage = v);
        b.toggle("  Hide Chance Line", () -> config.mineshaftPityHideChance, v -> config.mineshaftPityHideChance = v);
        b.toggle("  Hide Last Mineshaft Line", () -> config.mineshaftPityHideLast, v -> config.mineshaftPityHideLast = v);
        b.toggle("  Hide Found Line", () -> config.mineshaftPityHideFound, v -> config.mineshaftPityHideFound = v);
        b.toggle("Chat Line On Mineshaft Found",
                () -> config.mineshaftFoundChat, v -> config.mineshaftFoundChat = v)
                .desc("Chat summary when a mineshaft is found");
        b.toggle("  Block Breakdown Hover",
                () -> config.mineshaftPityChatHover, v -> config.mineshaftPityChatHover = v);
        b.slider("Mineshaft Chance Bonus (%)", 0f, 100f,
                () -> config.mineshaftChanceBonus, v -> config.mineshaftChanceBonus = v, 1)
                .desc("Scales the pity estimate");
        b.info("Set from Surveyor + Core of the Mountain when you open the HOTM menu");
        b.button("Reset Mineshaft Stats",
                () -> com.teslamaps.features.mining.MineshaftPity.resetStats())
                .desc("Clears found counts and averages");
        b.info("Needs the Pity widget: /tab > Pity > Glacite Tunnels");
    }
}
