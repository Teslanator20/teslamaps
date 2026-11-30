package com.teslamaps.screen.config;

import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.render.gui.GuiSounds;
import com.teslamaps.render.gui.GuiStyle;
import com.teslamaps.screen.*;
import net.minecraft.client.Minecraft;

public final class RenderCategory {

    private RenderCategory() {}

    public static void build(ConfigBuilder b, TeslaMapsConfig config) {
        b.label("World");
        b.toggle("Fullbright", () -> config.fullbright, v -> config.fullbright = v)
                .desc("Everything fully lit, no dark caves");
        b.toggle("Night Vision Control", () -> config.nightVisionControl, v -> config.nightVisionControl = v).fresh()
                .desc("Dims Hypixel's permanent night vision");
        b.slider("  Night Vision Strength", 0f, 100f,
                () -> config.nightVisionStrength, v -> config.nightVisionStrength = v).fresh();
        b.toggle("  No Night Vision Blinking", () -> config.nightVisionNoBlink, v -> config.nightVisionNoBlink = v).fresh();
        b.label("Zoom");
        b.toggle("Zoom (hold key)", () -> config.zoomEnabled, v -> config.zoomEnabled = v)
                .desc("Hold the zoom key to zoom in");
        b.keybind("  Zoom Key", () -> config.zoomKey, v -> config.zoomKey = v);
        b.slider("  Zoom FOV", 1f, 110f,
                () -> (float) config.zoomFov, v -> config.zoomFov = v.intValue());
        b.toggle("  Smooth Zoom", () -> config.zoomSmooth, v -> config.zoomSmooth = v);
        b.slider("    Zoom Speed", 1f, 30f,
                () -> config.zoomSmoothSpeed, v -> config.zoomSmoothSpeed = v, 1);
        b.toggle("  Toggle Instead Of Hold", () -> config.zoomToggle, v -> config.zoomToggle = v);
        b.toggle("  Remember Scroll Adjustment", () -> config.zoomRememberScroll, v -> config.zoomRememberScroll = v);
        b.toggle("  Relative Sensitivity", () -> config.zoomRelativeSensitivity, v -> config.zoomRelativeSensitivity = v);
        b.toggle("  Hide Hand While Zoomed", () -> config.zoomHideHand, v -> config.zoomHideHand = v);
        b.label("Motion Blur");
        b.toggle("Motion Blur", () -> config.motionBlur, v -> config.motionBlur = v)
                .desc("Blends previous frames while you move the camera");
        b.slider("  Blur Strength", 0f, 0.9f,
                () -> config.motionBlurStrength, v -> config.motionBlurStrength = v, 3);
        b.toggle("  Skip While A Menu Is Open", () -> config.motionBlurWorldOnly, v -> config.motionBlurWorldOnly = v);
        b.label("Smoothness");
        b.toggle("Smooth Entity Movement", () -> config.smoothEntities, v -> config.smoothEntities = v)
                .desc("Longer interpolation so mobs glide instead of jumping");
        b.slider("  Interpolation Ticks", 3f, 12f,
                () -> (float) config.smoothEntitySteps, v -> config.smoothEntitySteps = v.intValue());
        b.label("HUD");
        b.toggle("Sprint Indicator (HUD)", () -> config.sprintingOverlay, v -> config.sprintingOverlay = v)
                .desc("Shows on screen while you are sprinting");
        b.label("Loading Screens");
        b.toggle("Disable World Loading Screen", () -> config.disableWorldLoadingScreen, v -> config.disableWorldLoadingScreen = v)
                .desc("Skips the dirt screen when changing worlds");
        b.toggle("  Seamless Server Switch", () -> config.seamlessServerSwitch, v -> config.seamlessServerSwitch = v).fresh()
                .desc("No Reconfiguring screen, a /warp looks like a teleport");
        b.toggle("No Texture Reload Screen", () -> config.noReloadScreen, v -> config.noReloadScreen = v)
                .desc("Hides the Mojang loading overlay on resource reload");
        b.label("Beacons & Lines");
        b.toggle("Real Beacon Beams", () -> config.realBeaconBeam, v -> config.realBeaconBeam = v)
                .desc("Waypoint beams use the vanilla beacon beam look");
        b.toggle("Glow Ribbons (Tracers & Lines)", () -> config.glowRibbons, v -> config.glowRibbons = v)
                .desc("Tracers and beams drawn as soft glowing ribbons");
        b.slider("  Ribbon Width", 0.5f, 4f, () -> config.glowRibbonWidth, v -> config.glowRibbonWidth = v, 1);
        b.toggle("Waypoint Label Background", () -> config.waypointLabelBackground, v -> config.waypointLabelBackground = v)
                .desc("Dark box behind waypoint labels");
        b.label("Block Overlay");
        b.toggle("Block Overlay", () -> config.blockOverlay, v -> config.blockOverlay = v)
                .desc("Custom outline on the block you look at");
        b.color("  Block Overlay Color", () -> config.blockOverlayColor, v -> config.blockOverlayColor = v);
        b.dropdown("  Block Overlay Style", com.teslamaps.features.BlockOverlay.STYLES,
                () -> config.blockOverlayStyle, v -> config.blockOverlayStyle = v);
        b.color("  Block Overlay Fill Color", () -> config.blockOverlayFillColor, v -> config.blockOverlayFillColor = v);
        b.slider("  Block Overlay Line Width", 0.5f, 10f, () -> config.blockOverlayLineWidth, v -> config.blockOverlayLineWidth = v, 1);
        b.toggle("  Block Overlay Through Walls", () -> config.blockOverlayThroughWalls, v -> config.blockOverlayThroughWalls = v);
        b.toggle("  Exact Block Shape", () -> config.blockOverlayExactShape, v -> config.blockOverlayExactShape = v);
        b.toggle("  Hide Vanilla Outline", () -> config.blockOverlayHideVanilla, v -> config.blockOverlayHideVanilla = v);
        b.toggle("  Hide While Etherwarping", () -> config.blockOverlayHideEtherwarp, v -> config.blockOverlayHideEtherwarp = v);
        b.label("Chat Waypoint");
        b.toggle("Chat Waypoint (coords)", () -> config.chatWaypoint, v -> config.chatWaypoint = v)
                .desc("Coords posted in chat become a waypoint");
        b.toggle("  More Formats (x y z, Inquisitor)", () -> config.chatWaypointMoreFormats, v -> config.chatWaypointMoreFormats = v);
        b.toggle("  Ignore All-Chat", () -> config.chatWaypointIgnoreAllChat, v -> config.chatWaypointIgnoreAllChat = v);
        b.toggle("  Ignore Own Messages", () -> config.chatWaypointIgnoreOwn, v -> config.chatWaypointIgnoreOwn = v);
        b.toggle("  Show Sender, Area & Distance", () -> config.chatWaypointDetails, v -> config.chatWaypointDetails = v);
        b.toggle("  Remove On Arrival (5 blocks)", () -> config.chatWaypointRemoveOnArrival, v -> config.chatWaypointRemoveOnArrival = v);
        b.color("  Chat Waypoint Color", () -> config.chatWaypointColor, v -> config.chatWaypointColor = v);
        b.toggle("  /tmap sendcoords Adds Area", () -> config.chatWaypointShareArea, v -> config.chatWaypointShareArea = v);
        b.dropdown("  /tmap sendcoords Channel", new String[] {"Party", "Current", "All", "Guild", "Coop"},
                () -> config.sendCoordsChannel, v -> config.sendCoordsChannel = v).fresh()
                .desc("Chat that /tmap sendcoords posts to");
        b.toggle("  /tmap wp Commands", () -> config.chatWaypointCommands, v -> config.chatWaypointCommands = v).fresh()
                .desc("/tmap wp addtemp, share and clear");
        b.label("NPC Finder");
        b.toggle("NPC Finder (/tmap npc)", () -> config.npcFinder, v -> config.npcFinder = v)
                .desc("Search an NPC, get a waypoint and the nearest warp");
        b.toggle("  Use Nearest Unlocked Warp", () -> config.npcNearestWarp, v -> config.npcNearestWarp = v);
        b.info("Learns locked warps from the 'not unlocked' chat message");
        b.toggle("  Warp Twice", () -> config.npcWarpTwice, v -> config.npcWarpTwice = v);
        b.keybind("  NPC Waypoint Key", () -> config.npcWaypointKey, v -> config.npcWaypointKey = v);
        b.info("Over an NPC item (Abiphone): track, Shift: also warp");
        b.info("In the world: open the finder, Shift: warp to the target");
        b.toggle("  Visitor's Logbook Navigation", () -> config.visitorLogbookNav, v -> config.visitorLogbookNav = v).fresh()
                .desc("Key over a visitor in the Logbook tracks or warps to it")
                .tags("visitor", "logbook", "garden", "navigate");
        b.keybind("    Logbook Key", () -> config.visitorLogbookKey, v -> config.visitorLogbookKey = v).fresh();
        b.label("Rare Drop Effects");
        b.toggle("Rare Drops", () -> config.rareDropEffects, v -> config.rareDropEffects = v)
                .desc("Title, sound and particles on a RARE DROP line");
        b.dropdown("  Post Drops To", com.teslamaps.features.RareDropEffects.ANNOUNCE,
                () -> config.rareDropAnnounce, v -> config.rareDropAnnounce = v).fresh()
                .desc("Sends RARE DROP lines with a counter to party/guild");
        b.slider("    Only Over (million, 0 = all)", 0f, 100f,
                () -> config.rareDropAnnounceMin, v -> config.rareDropAnnounceMin = v, 1).fresh();
        b.toggle("  Copy Drop Line To Clipboard", () -> config.rareDropCopy, v -> config.rareDropCopy = v).fresh();
        b.dropdown("  Burrowing Spores Alarm", com.teslamaps.features.RareDropEffects.SPORES_ALARM,
                () -> config.burrowingSporesAlarm, v -> config.burrowingSporesAlarm = v).fresh()
                .desc("Alert for the Burrowing Spores rare crop drop")
                .tags("garden", "rare crop", "spores");
        b.toggle("  Snow Minion Gift Alert", () -> config.snowMinionGiftAlert, v -> config.snowMinionGiftAlert = v).fresh()
                .desc("Title and beep when a gift gives a Snow Minion")
                .tags("gift", "jerry", "winter", "snow minion");
        b.toggle("Dungeon Chest Rewards", () -> config.rareDungeonDropEffects, v -> config.rareDungeonDropEffects = v)
                .desc("Effect for rare items from dungeon chests");
        b.toggle("Dye Drops", () -> config.rareDyeDropEffects, v -> config.rareDyeDropEffects = v)
                .desc("Effect when a dye drops");
        b.toggle("Crimson Boss Drops", () -> config.crimsonDropAlert, v -> config.crimsonDropAlert = v).fresh()
                .desc("Alert for rare ground drops after a Crimson miniboss")
                .tags("crimson", "miniboss", "ashfang", "bladesoul", "magma boss", "drop", "loot")
                .gatedBy("Crimson Isle");
        b.toggle("  Crimson Boss Loot Tracker", () -> config.crimsonLootTracker, v -> config.crimsonLootTracker = v).fresh()
                .desc("Counts those drops, HUD in /tmap gui")
                .gatedBy("Crimson Isle");
        b.buttonRow(new String[]{"Reset Session", "Reset Total", "Session / Total"},
                new Runnable[]{() -> com.teslamaps.features.crimson.CrimsonDrops.resetTracker(false),
                        () -> com.teslamaps.features.crimson.CrimsonDrops.resetTracker(true),
                        com.teslamaps.features.crimson.CrimsonDrops::toggleView}).fresh();
        b.toggle("Dungeon Ground Drops", () -> config.rareGroundDrops, v -> config.rareGroundDrops = v).fresh()
                .desc("Title + sound for Ice Spray Wand / SM Chestplate drops");
        b.toggle("  SM Chestplate On All Floors", () -> config.rareGroundDropsSmAllFloors, v -> config.rareGroundDropsSmAllFloors = v).fresh()
                .desc("Off = only in M7");
        b.slider("  Title Time (s)", 0.5f, 5f, () -> config.rareGroundDropsTime, v -> config.rareGroundDropsTime = v, 1).fresh();
        b.toggle("Show Item Name", () -> config.rareDropText, v -> config.rareDropText = v)
                .desc("Item name in the rare drop title");
        b.toggle("Show Item Value", () -> config.rareDropPrice, v -> config.rareDropPrice = v)
                .desc("Coin value in the rare drop title");
        b.slider("Any Drop Worth Over (million)", 0f, 50f,
                () -> config.rareDropMinValue, v -> config.rareDropMinValue = v, 1)
                .desc("Effect for any RARE DROP above this value");
        b.info("0 = off. Plays the effect for any RARE DROP over this value");
        b.toggle("Valuable Drop Warning (Trackers)", () -> config.valuableDropWarn, v -> config.valuableDropWarn = v).fresh()
                .desc("Warns on any tracker or sack gain above a value")
                .tags("expensive", "item warning", "tracker");
        b.slider("  Chat Line Over (million)", 0.1f, 50f,
                () -> config.valuableDropChatValue, v -> config.valuableDropChatValue = v, 1).fresh();
        b.slider("  Title Over (million, 0 = off)", 0f, 200f,
                () -> config.valuableDropTitleValue, v -> config.valuableDropTitleValue = v, 1).fresh();
        b.label("Etherwarp");
        b.toggle("Etherwarp Guess Box", () -> config.etherwarp, v -> config.etherwarp = v)
                .desc("Box on the block your etherwarp will land on");
        b.toggle("  Show When Failed", () -> config.etherwarpShowFail, v -> config.etherwarpShowFail = v);
        b.toggle("  Fail On Skull", () -> config.etherwarpSkullFail, v -> config.etherwarpSkullFail = v);
        b.toggle("  Filled Box", () -> config.etherwarpFilled, v -> config.etherwarpFilled = v);
        b.toggle("    Outline On Filled Box", () -> config.etherwarpOutline, v -> config.etherwarpOutline = v);
        b.slider("  Eye Height Offset", -0.5f, 0.5f,
                () -> config.etherwarpEyeOffset, v -> config.etherwarpEyeOffset = v, 3);
        b.color("  Etherwarp Box Color", () -> config.colorEtherwarp, v -> config.colorEtherwarp = v);
        b.color("  Etherwarp Fail Color", () -> config.colorEtherwarpFail, v -> config.colorEtherwarpFail = v);
        b.slider("  Etherwarp Line Width", 1f, 8f, () -> config.etherwarpLineWidth, v -> config.etherwarpLineWidth = v, 1);
        b.toggle("  Etherwarp Through Walls", () -> config.etherwarpThroughWalls, v -> config.etherwarpThroughWalls = v);
        b.toggle("  Use Block Shape", () -> config.etherwarpBlockShape, v -> config.etherwarpBlockShape = v);
        b.toggle("  Use Server Position", () -> config.etherwarpServerPos, v -> config.etherwarpServerPos = v);
        b.toggle("  Fail Reason HUD", () -> config.etherwarpFailReason, v -> config.etherwarpFailReason = v);
        b.label("Cape");
        b.toggle("Custom Cape", () -> config.capeEnabled, v -> config.capeEnabled = v)
                .desc("Wear a TeslaMaps cape");
        b.info("Worn capes are visible to every TeslaMaps user");
        b.slider("  Waviness", 0f, 1f,
                () -> config.capeWaviness, v -> config.capeWaviness = v, 2);
        b.button("Choose Cape",
                () -> Minecraft.getInstance().gui.setScreen(new CapeScreen(Minecraft.getInstance().gui.screen())))
                .desc("Pick your cape design");
    }
}
