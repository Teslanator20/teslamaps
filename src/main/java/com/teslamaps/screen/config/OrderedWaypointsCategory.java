package com.teslamaps.screen.config;

import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.render.gui.GuiSounds;
import com.teslamaps.render.gui.GuiStyle;
import com.teslamaps.screen.*;
import net.minecraft.client.Minecraft;

public final class OrderedWaypointsCategory {

    private OrderedWaypointsCategory() {}

    public static void build(ConfigBuilder b, TeslaMapsConfig config) {
        b.info("Routes outside dungeons - Coleweight / Skytils format");
        b.toggle("Show Route",
                () -> config.orderedWaypoints, v -> config.orderedWaypoints = v)
                .desc("Draws the loaded route and the next waypoints");
        b.button("Manage Routes",
                () -> Minecraft.getInstance().schedule(() -> Minecraft.getInstance().gui.setScreen(new WaypointRoutesScreen())))
                .desc("Open the route list to load, edit or delete");
        b.button("Import From Clipboard",
                () -> MapConfigScreen.orderedFeedback(com.teslamaps.features.waypoints.OrderedWaypoints.importClipboard()))
                .desc("Loads a route copied in a supported format");
        b.button("Unload Route",
                () -> MapConfigScreen.orderedFeedback(com.teslamaps.features.waypoints.OrderedWaypoints.unload()))
                .desc("Stops using the current route");
        b.info("/tmap waypoints for the GUI, /tmap route ... for commands");
        b.info("Import: Coleweight, Skytils V1, Skyblocker, Firmament, Waypointer (WP:), Soopy, JSON");
        b.button("Export All Routes (Skyblocker)",
                () -> MapConfigScreen.orderedFeedback(com.teslamaps.features.waypoints.OrderedWaypoints.exportAll("skyblocker")))
                .desc("Copies every saved route in Skyblocker format");
        b.button("Save All Routes As JSON File",
                () -> MapConfigScreen.orderedFeedback(com.teslamaps.features.waypoints.OrderedWaypoints.exportFile()))
                .desc("Writes every saved route to a JSON file");

        b.label("Display");
        b.color("Current Color", () -> config.orderedColorCurrent, v -> config.orderedColorCurrent = v);
        b.color("Previous Color", () -> config.orderedColorPrevious, v -> config.orderedColorPrevious = v);
        b.color("Next Color", () -> config.orderedColorNext, v -> config.orderedColorNext = v);
        b.slider("Next Waypoints", 1f, 5f,
                () -> (float) config.orderedNextCount, v -> config.orderedNextCount = Math.round(v))
                .desc("How many waypoints ahead are drawn");
        b.toggle("Filled Boxes", () -> config.orderedFillBlock, v -> config.orderedFillBlock = v)
                .desc("Fills the waypoint boxes");
        b.slider("Outline Thickness", 1f, 10f,
                () -> config.orderedOutlineThickness, v -> config.orderedOutlineThickness = v)
                .desc("Line width of the waypoint boxes");
        b.toggle("Show Number", () -> config.orderedShowName, v -> config.orderedShowName = v)
                .desc("Waypoint number above each box");
        b.toggle("Show Distance", () -> config.orderedShowDistance, v -> config.orderedShowDistance = v)
                .desc("Distance label on each waypoint");
        b.toggle("Show All Waypoints", () -> config.orderedShowAll, v -> config.orderedShowAll = v)
                .desc("Draws the whole route at once");
        b.color("  All Color", () -> config.orderedColorAll, v -> config.orderedColorAll = v);
        b.toggle("Use Imported Names & Colors", () -> config.orderedImportedStyle, v -> config.orderedImportedStyle = v)
                .desc("Keeps names and colors from the imported route");

        b.label("Trace Line");
        b.toggle("Trace Line", () -> config.orderedTraceLine, v -> config.orderedTraceLine = v)
                .desc("Line from you to the current waypoint");
        b.color("  Trace Line Color", () -> config.orderedColorTraceLine, v -> config.orderedColorTraceLine = v);
        b.slider("  Trace Line Thickness", 1f, 10f,
                () -> config.orderedTraceThickness, v -> config.orderedTraceThickness = v, 1).fresh();

        b.label("Progression");
        b.slider("Waypoint Range", 1f, 10f,
                () -> config.orderedWaypointRange, v -> config.orderedWaypointRange = v, 1)
                .desc("Distance that counts as reached");
        b.toggle("Auto-Skip Forward", () -> config.orderedAutoSkipForward, v -> config.orderedAutoSkipForward = v)
                .desc("Reaching a later waypoint skips the ones before");
        b.toggle("Skip Air Waypoints", () -> config.orderedSkipAir, v -> config.orderedSkipAir = v)
                .desc("Jumps over waypoints placed in air");
        b.info("Waypoints on an air block are jumped over (19 -> 21 if 20 is air)");
        b.toggle("Advance Only On Ground", () -> config.orderedOnGround, v -> config.orderedOnGround = v).fresh()
                .desc("A waypoint only counts once you land near it, not while jumping past");
        b.toggle("Unload On World Change", () -> config.orderedAutoUnload, v -> config.orderedAutoUnload = v)
                .desc("Drops the route when you change world");
        b.toggle("Auto-Load Route Named Like Area", () -> config.orderedAutoLoadByArea, v -> config.orderedAutoLoadByArea = v)
                .desc("Loads the saved route that matches the area name");
        b.info("Save a route as e.g. \"Crystal Hollows\" to load it there");
        b.toggle("Auto-Load Route Named Like Mineshaft", () -> config.orderedAutoLoadShaft, v -> config.orderedAutoLoadShaft = v).fresh()
                .desc("Loads the route named like the shaft type, e.g. TOPA_1")
                .tags("mineshaft", "glacite", "shaft");
        b.toggle("  Unload On Leaving Mineshaft", () -> config.orderedAutoUnloadShaft, v -> config.orderedAutoUnloadShaft = v).fresh();

        b.label("Setup Mode");
        b.toggle("Setup Mode", () -> config.orderedSetupMode, v -> config.orderedSetupMode = v)
                .desc("Edit routes: shows nearby waypoints and their line");
        b.info("Shows nearby waypoints + the line between them");
        b.color("  Setup Waypoint Color", () -> config.orderedColorSetup, v -> config.orderedColorSetup = v);
        b.color("  Setup Line Color", () -> config.orderedColorSetupLine, v -> config.orderedColorSetupLine = v);
        b.slider("  Setup Range", 1f, 100f,
                () -> config.orderedSetupRange, v -> config.orderedSetupRange = v);
        b.slider("  Setup Line Thickness", 1f, 10f,
                () -> config.orderedSetupLineThickness, v -> config.orderedSetupLineThickness = v);
        b.toggle("  Sneaking During Route", () -> config.orderedSneaking, v -> config.orderedSneaking = v);
    }
}
