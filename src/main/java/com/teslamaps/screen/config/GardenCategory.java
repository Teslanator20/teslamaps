package com.teslamaps.screen.config;

import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.render.gui.GuiSounds;
import com.teslamaps.render.gui.GuiStyle;
import com.teslamaps.screen.*;
import net.minecraft.client.Minecraft;

public final class GardenCategory {

    private GardenCategory() {}

    public static void build(ConfigBuilder b, TeslaMapsConfig config) {
        b.label("Plot Teleport Grid");
        b.toggle("Plots Overlay",
                () -> config.gardenPlotsOverlay, v -> config.gardenPlotsOverlay = v).desc("Click a plot in a grid to teleport there");
        b.toggle("  Close Inventory On Teleport",
                () -> config.gardenPlotsCloseOnClick, v -> config.gardenPlotsCloseOnClick = v);
        b.toggle("  Pest Count Per Plot",
                () -> config.gardenPlotsPestCount, v -> config.gardenPlotsPestCount = v).fresh()
                .desc("Gold pest count on each plot in the grid")
                .tags("pests", "grid");
        b.label("Visitors");
        b.toggle("Charmed Visitor List",
                () -> config.charmedVisitorList, v -> config.charmedVisitorList = v).desc("Lists visitors charmed with the Gift Vinyl Set");
        b.info("Visitors charmed with the Gift Vinyl Set, click a name to drop it");
        b.button("Clear Charmed List",
                () -> com.teslamaps.features.CharmedVisitors.clear()).desc("Empties the charmed visitor list");
        b.toggle("6th Visitor Warning",
                () -> config.sixthVisitorWarning, v -> config.sixthVisitorWarning = v).desc("Estimates and warns before the 6th visitor");
        b.info("Hypixel hides the timer at 5 visitors, so this estimates it");
        b.soundDropdown("  Sound",
                com.teslamaps.utils.SoundOptions.keys(),
                () -> config.sixthVisitorSound, v -> config.sixthVisitorSound = v);
        b.slider("  Volume", 0f, 4f,
                () -> config.sixthVisitorVolume, v -> config.sixthVisitorVolume = v, 2);
        b.toggle("  Title On Visitor Arrival",
                () -> config.visitorArrivalTitle, v -> config.visitorArrivalTitle = v).fresh()
                .desc("Title with the visitor's name when one arrives")
                .tags("visitor", "arrival", "title", "notification");
        b.toggle("  Warp Link When Away",
                () -> config.visitorArrivalWarp, v -> config.visitorArrivalWarp = v).fresh()
                .desc("Away from the Garden: clickable /warp garden on arrival");
        b.toggle("  Queue Full Title + Sound",
                () -> config.visitorQueueFullTitle, v -> config.visitorQueueFullTitle = v).fresh()
                .desc("Title and low pling when the visitor queue is full");
        b.toggle("  Show Item Of Rare Visitors",
                () -> config.visitorRareArrivalItem, v -> config.visitorRareArrivalItem = v).fresh()
                .desc("Jerry, Spaceman, Rhino: their item shows big for 5s");
        b.toggle("  Visitor HUD",
                () -> config.visitorHud, v -> config.visitorHud = v).fresh()
                .desc("Visitor count with the next-visitor estimate")
                .tags("visitor", "timer", "hud", "next visitor");
        b.toggle("    Visitor Names",
                () -> config.visitorHudNames, v -> config.visitorHudNames = v).fresh();
        b.label("Harvest Feast");
        b.toggle("In-Season Crops Display",
                () -> config.feastSeasonDisplay, v -> config.feastSeasonDisplay = v).desc("Shows which crops are in season for the Feast");
        b.toggle("  Show Outside The Garden",
                () -> config.feastSeasonEverywhere, v -> config.feastSeasonEverywhere = v);
        b.info("Open Feast Chef Ted > All Crops once to fill it in");
        b.toggle("  Fetch From EliteSkyblock",
                () -> config.feastAutoFetch, v -> config.feastAutoFetch = v);
        b.info("Loads the rotation from api.eliteskyblock.com when none was read · /tmap feast fetch");
        b.toggle("  Outdated Data Warning",
                () -> config.feastOutdatedHint, v -> config.feastOutdatedHint = v);
        b.channel("  Share Channel",
                () -> config.feastShareChannel, v -> config.feastShareChannel = v);
        b.button("Share In-Season Crops",
                () -> com.teslamaps.features.HarvestFeast.share()).desc("Posts the in-season crops to the chosen channel");
        b.label("Pests");
        b.button("Pest Visuals (Mob Visuals)",
                () -> Minecraft.getInstance().gui.setScreen(new MobVisualScreen(Minecraft.getInstance().gui.screen()))).desc("Opens the pest and mob visual settings");
        b.toggle("Mute Vacuum Sound",
                () -> config.muteVacuum, v -> config.muteVacuum = v).fresh()
                .desc("Silences the vacuum sound in Garden and Torrhus")
                .tags("vacuum", "sound", "mute", "wither");
        b.label("Pest Tracker");
        b.toggle("Pest Overlay",
                () -> config.pestOverlay, v -> config.pestOverlay = v).desc("Panel with alive pests and spawn cooldown");
        b.toggle("  Alive + Infested Plots",
                () -> config.pestOverlayAlivePlots, v -> config.pestOverlayAlivePlots = v)
                .desc("Alive pests and one row per infested plot")
                .tags("pest", "finder", "infested", "plot");
        b.toggle("  Last Spawn + Average Spawn Time",
                () -> config.pestSpawnStats, v -> config.pestSpawnStats = v).fresh()
                .desc("Time since the last spawn and the average spawn time")
                .tags("pest", "spawn", "timer", "average");
        b.toggle("  Chat: Pests Spawned In <time>",
                () -> config.pestSpawnChat, v -> config.pestSpawnChat = v).fresh();
        b.toggle("  Spawn Title",
                () -> config.pestSpawnTitle, v -> config.pestSpawnTitle = v).fresh()
                .desc("Title with count and plot on every spawn");
        b.toggle("  Compact Clickable Spawn Message",
                () -> config.pestSpawnCompact, v -> config.pestSpawnCompact = v).fresh()
                .desc("One line replaces Hypixel's spawn message, click = /plottp");
        b.toggle("  Infested Plot Walls",
                () -> config.pestFinderBorders, v -> config.pestFinderBorders = v).fresh()
                .desc("Borders of infested plots in the world, your own plot red, others gold");
        b.toggle("    Plot Labels",
                () -> config.pestFinderLabels, v -> config.pestFinderLabels = v).fresh();
        b.toggle("    Only With Vacuum / Lasso",
                () -> config.pestFinderHeldOnly, v -> config.pestFinderHeldOnly = v).fresh();
        b.keybind("  Teleport To Nearest Infested Plot",
                () -> config.pestFinderKey, v -> config.pestFinderKey = v).fresh()
                .desc("Teleports to the nearest infested plot, or /tmap tpinfested");
        b.toggle("  'No Pests!' Title",
                () -> config.pestFinderNoPestTitle, v -> config.pestFinderNoPestTitle = v).fresh();
        b.toggle("  Pest Trap Warnings",
                () -> config.pestTrapWarn, v -> config.pestTrapWarn = v).fresh()
                .desc("Interval warnings for full, empty and unplaced traps")
                .tags("pest", "trap", "bait");
        b.toggle("    Full Traps", () -> config.pestTrapWarnFull, v -> config.pestTrapWarnFull = v).fresh();
        b.toggle("    No Bait", () -> config.pestTrapWarnNoBait, v -> config.pestTrapWarnNoBait = v).fresh();
        b.toggle("    Unplaced Traps", () -> config.pestTrapWarnUnplaced, v -> config.pestTrapWarnUnplaced = v).fresh();
        b.toggle("    Chat", () -> config.pestTrapWarnChat, v -> config.pestTrapWarnChat = v).fresh();
        b.toggle("    Title", () -> config.pestTrapWarnTitle, v -> config.pestTrapWarnTitle = v).fresh();
        b.slider("    Interval (sec)", 10f, 600f,
                () -> (float) config.pestTrapWarnInterval, v -> config.pestTrapWarnInterval = Math.round(v), 0).fresh();
        b.soundDropdown("    Sound", com.teslamaps.utils.SoundOptions.keys(),
                () -> config.pestTrapWarnSound, v -> config.pestTrapWarnSound = v).fresh();
        b.slider("    Volume", 0f, 4f,
                () -> config.pestTrapWarnVolume, v -> config.pestTrapWarnVolume = v, 2).fresh();
        b.toggle("  Trap Release Key",
                () -> config.pestTrapRelease, v -> config.pestTrapRelease = v).fresh().cheat()
                .desc("In a Pest / Mouse / Vermin Trap menu the key clicks the release slot");
        b.keybind("    Release Key",
                () -> config.pestTrapReleaseKey, v -> config.pestTrapReleaseKey = v).fresh();
        b.toggle("  Crop Fever Timer",
                () -> config.cropFeverTimer, v -> config.cropFeverTimer = v).fresh()
                .desc("60 second countdown row while Crop Fever is active");
        b.toggle("    Crop Fever Alert",
                () -> config.cropFeverAlert, v -> config.cropFeverAlert = v).fresh()
                .desc("Title and sound the moment Crop Fever starts");
        b.soundDropdown("    Crop Fever Sound",
                com.teslamaps.utils.SoundOptions.keys(),
                () -> config.cropFeverSound, v -> config.cropFeverSound = v).fresh();
        b.toggle("  Spray Per Plot",
                () -> config.pestOverlaySprayList, v -> config.pestOverlaySprayList = v).fresh()
                .desc("Each sprayed plot with time left, Not sprayed! on yours")
                .tags("spray", "sprayonator", "plot");
        b.toggle("  Spray Expired Chat",
                () -> config.sprayExpiryChat, v -> config.sprayExpiryChat = v).fresh()
                .desc("Chat line when a plot's spray runs out")
                .tags("spray", "sprayonator", "expired");
        b.toggle("  Always Show Pest Chance",
                () -> config.pestChanceAlways, v -> config.pestChanceAlways = v).fresh()
                .desc("Shows Bonus Pest Chance even without the loadout");
        b.slider("Profit Idle After (sec)", 30f, 600f,
                () -> (float) config.farmIdleSeconds,
                v -> config.farmIdleSeconds = (int) (float) v, 0).desc("Idle time after which profit/h pauses");
        b.toggle("Remind: Pest Chance Gear",
                () -> config.pestGearReminder, v -> config.pestGearReminder = v).desc("Reminds you to wear pest chance gear");
        b.toggle("Remind: Teleport To Pests",
                () -> config.pestTpReminder, v -> config.pestTpReminder = v).desc("Reminds you to teleport to infested plots");
        b.slider("  Min Pests (0 = Fortune Debuff)", 0f, 8f,
                () -> (float) config.pestTpReminderMin, v -> config.pestTpReminderMin = Math.round(v), 0).fresh()
                .desc("0 warns from 8 pests, where the fortune debuff starts");
        b.slider("  Repeat Every (sec)", 1f, 60f,
                () -> (float) config.pestTpReminderInterval, v -> config.pestTpReminderInterval = Math.round(v), 0).fresh();
        b.toggle("Custom Pest Cooldown",
                () -> config.pestCustomCooldown, v -> config.pestCustomCooldown = v).desc("Use your own pest cooldown length");
        b.slider("  Custom Cooldown (sec)", 30f, 600f,
                () -> (float) config.pestCustomCooldownSeconds,
                v -> config.pestCustomCooldownSeconds = (int) (float) v, 0);
        b.toggle("  Own Length With Pest Eradicator",
                () -> config.pestFinneganCooldown, v -> config.pestFinneganCooldown = v).fresh()
                .desc("Own cooldown length while Pest Eradicator is active");
        b.slider("    Pest Eradicator Cooldown (sec)", 30f, 600f,
                () -> (float) config.pestFinneganCooldownSeconds,
                v -> config.pestFinneganCooldownSeconds = (int) (float) v, 0).fresh();
        b.slider("Warn Seconds Before Ready", 0f, 30f,
                () -> (float) config.pestCooldownWarnAt, v -> config.pestCooldownWarnAt = (int) (float) v, 0).desc("Warns this many seconds before pests are ready");
        b.toggle("Cooldown Title",
                () -> config.pestCooldownTitle, v -> config.pestCooldownTitle = v).desc("Title when the pest cooldown ends");
        b.toggle("Cooldown Sound",
                () -> config.pestCooldownSound, v -> config.pestCooldownSound = v).desc("Sound when the pest cooldown ends");
        b.soundDropdown("Cooldown Sound Type",
                com.teslamaps.utils.SoundOptions.keys(),
                () -> config.pestCooldownSoundName, v -> config.pestCooldownSoundName = v);
        b.slider("Cooldown Volume", 0f, 4f,
                () -> config.pestCooldownVolume, v -> config.pestCooldownVolume = v, 2);
        b.label("Panels");
        b.toggle("Move Panels From Inventory",
                () -> config.hudDragInInventory, v -> config.hudDragInInventory = v).desc("Drag HUD panels while your inventory is open");
        b.toggle("  Container Panels Too (Alt + Drag)",
                () -> config.containerPanelDrag, v -> config.containerPanelDrag = v).fresh()
                .desc("Alt + drag moves panels next to chest menus, Alt + right click resets")
                .tags("croesus", "shard", "move", "position");
        b.label("Spray");
        b.toggle("Queue Trip When Spray Runs Out",
                () -> config.sprayRoutine, v -> config.sprayRoutine = v).desc("Starts a spray trip when a plot's spray runs out");
        b.label("Profit");
        b.toggle("Farming Profit Tracker",
                () -> config.farmProfit, v -> config.farmProfit = v).desc("Tracks coins earned while farming");
        b.slider("  Items Listed", 0f, 12f,
                () -> (float) config.farmProfitRows, v -> config.farmProfitRows = (int) (float) v, 0).desc("Rows shown in the profit panel");
        b.dropdown("Price Basis",
                new String[]{"Instant Sell", "Sell Offer", "NPC"},
                () -> config.farmPriceMode, v -> config.farmPriceMode = v).desc("Price used to value farming drops");
        b.toggle("Subtract Replenish Cost",
                () -> config.farmProfitReplenish, v -> config.farmProfitReplenish = v).desc("Subtracts the Replenish enchant cost from profit");
        b.toggle("Pest Tracker Panel",
                () -> config.pestKillTracker, v -> config.pestKillTracker = v).fresh()
                .desc("Kills, drops and spray costs per pest species")
                .tags("pest", "kills", "spray", "profit", "tracker");
        b.toggle("  Subtract Spray Cost",
                () -> config.pestKillTrackerSprays, v -> config.pestKillTrackerSprays = v).fresh();
        b.toggle("  Rare Drop Rates",
                () -> config.pestKillTrackerRates, v -> config.pestKillTrackerRates = v).fresh();
        b.toggle("  Count Kill Coins (Purse)",
                () -> config.pestKillTrackerCoins, v -> config.pestKillTrackerCoins = v).fresh();
        b.toggle("  Hide Pest Drop Chat",
                () -> config.pestKillTrackerHideDropChat, v -> config.pestKillTrackerHideDropChat = v).fresh();
        b.priceSource("  Price Source",
                () -> config.pestKillTrackerPriceSource, v -> config.pestKillTrackerPriceSource = v).fresh();
        b.button("  Reset Pest Tracker Session", () -> {
            com.teslamaps.features.PestKillTracker.tracker().resetSession();
            com.teslamaps.features.PestKillTracker.resetRates();
        }).fresh();
        b.button("  Reset Pest Tracker Total",
                () -> com.teslamaps.features.PestKillTracker.tracker().resetTotal()).fresh();
        b.button("  Session / Total",
                () -> com.teslamaps.features.PestKillTracker.tracker().toggleView()).fresh();
        b.toggle("Pest Species In Breakdown",
                () -> config.farmProfitPestTypes, v -> config.farmProfitPestTypes = v).desc("Lists pest species in the profit breakdown");
        b.info("/tmap profit exclude <item> leaves an item out, run again to count it");
        b.toggle("  Item Options On Click",
                () -> config.farmProfitItemOptions, v -> config.farmProfitItemOptions = v).fresh()
                .desc("Click a panel item for its own price source, right click hides")
                .tags("exclude", "price source", "profit");
        b.button("  Restore Hidden Items + Price Sources",
                () -> com.teslamaps.features.FarmProfit.clearItemOptions()).fresh();
        b.toggle("  Confirm Reset",
                () -> config.farmProfitResetConfirm, v -> config.farmProfitResetConfirm = v).fresh()
                .desc("The panel's reset needs a second click within 3 seconds");
        b.toggle("  Today + Mayor Windows",
                () -> config.farmProfitExtraWindows, v -> config.farmProfitExtraWindows = v).fresh()
                .desc("Adds Today and This Mayor time windows");
        b.button("Show Breakdown In Chat",
                () -> com.teslamaps.features.FarmProfit.printBreakdown()).desc("Prints the profit breakdown in chat");
        b.button("Reset Session Profit",
                () -> com.teslamaps.features.FarmProfit.resetSession()).desc("Clears this session's farming profit");
        b.button("Reset All Time Profit",
                () -> com.teslamaps.features.FarmProfit.resetAllTime()).desc("Clears all-time farming profit");
        b.label("Mouse");
        b.toggle("Lower Sensitivity With Tool",
                () -> config.farmingSensitivity, v -> config.farmingSensitivity = v).desc("Lowers mouse sensitivity while holding a farming tool");
        b.slider("Sensitivity While Farming", 0f, 1f,
                () -> config.farmingSensitivityValue, v -> config.farmingSensitivityValue = v, 2).desc("Mouse sensitivity used while farming");
        b.toggle("  Only On Ground",
                () -> config.farmingSensitivityGroundOnly, v -> config.farmingSensitivityGroundOnly = v);
        b.toggle("  Pause In The Barn",
                () -> config.farmingSensitivityPauseBarn, v -> config.farmingSensitivityPauseBarn = v);
        b.info("/tmap mouselock locks turning by hand until used again");
        b.toggle("Lock Mouse On Mousemat Snap",
                () -> config.farmingMouseLockOnMousemat, v -> config.farmingMouseLockOnMousemat = v).desc("Locks the mouse when the squeaky mousemat snaps you");
        b.keybind("  Release Key",
                () -> config.mousematReleaseKey, v -> config.mousematReleaseKey = v).fresh();
        b.toggle("Unlock Mouse On Teleport",
                () -> config.farmingMouseUnlockOnTeleport, v -> config.farmingMouseUnlockOnTeleport = v).desc("Releases a locked mouse after a teleport");
        b.toggle("Mouse Lock HUD",
                () -> config.farmingSensitivityHud, v -> config.farmingSensitivityHud = v).desc("HUD showing the mouse lock state");
        b.label("Farm Lane Bar");
        b.toggle("Farm Lane Bar",
                () -> config.farmBar, v -> config.farmBar = v).desc("Bar showing your position along the farm lane");
        b.slider("  Warn Distance", 0f, 20f,
                () -> config.farmWarnDistance, v -> config.farmWarnDistance = v, 0);
        b.soundDropdown("  Warn Sound",
                com.teslamaps.utils.SoundOptions.keys(),
                () -> config.farmWarnSound, v -> config.farmWarnSound = v);
        b.slider("  Warn Volume", 0f, 4f,
                () -> config.farmWarnVolume, v -> config.farmWarnVolume = v, 2);
        b.toggle("  Lane Per Crop",
                () -> config.farmLanePerCrop, v -> config.farmLanePerCrop = v);
        b.info("Breaking a crop picks its lane · /tmap farm detect: farm two rows to save one");
        b.toggle("  Show Time Until Lane End",
                () -> config.farmLaneTimeLeft, v -> config.farmLaneTimeLeft = v);
        b.slider("  Lane Switch Title (sec, 0 = off)", 0f, 10f,
                () -> (float) config.farmLaneWarnSeconds, v -> config.farmLaneWarnSeconds = Math.round(v), 0);
        b.button("Set Lane Point 1 (here)",
                () -> com.teslamaps.features.FarmProgress.setPoint(1)).desc("Sets one lane end at your position");
        b.button("Set Lane Point 2 (here)",
                () -> com.teslamaps.features.FarmProgress.setPoint(2)).desc("Sets the other lane end at your position");
        b.button("Detect Lane (farm two rows)",
                () -> com.teslamaps.features.FarmProgress.toggleDetection()).desc("Learns the lane from two rows you farm");
        b.toggle("Lane Corner Beacons",
                () -> config.farmLaneCorners, v -> config.farmLaneCorners = v).desc("Beacons at the two lane ends");
        b.label("Pest Fortune Buff");
        b.toggle("Pest Buff Expiry Warning",
                () -> config.pestBuffWarning, v -> config.pestBuffWarning = v).desc("Warns before the pest fortune buff runs out");
        b.toggle("  Call Phillip Button In Chat",
                () -> config.pestBuffCallButton, v -> config.pestBuffCallButton = v).fresh()
                .desc("Chat line when the buff runs out; clicking it calls Phillip");
        b.slider("Warn Seconds Before Expiry", 0f, 300f,
                () -> (float) config.philipWarnSeconds,
                v -> config.philipWarnSeconds = (int) (float) v, 0).desc("Lead time of the buff expiry warning");
        b.soundDropdown("Warning Sound",
                com.teslamaps.utils.SoundOptions.keys(),
                () -> config.pestBuffSound, v -> config.pestBuffSound = v);
        b.slider("Warning Volume", 0f, 4f,
                () -> config.pestBuffVolume, v -> config.pestBuffVolume = v, 2);
        b.label("Pest Routine");
        b.keybind("Pest Routine Key",
                () -> config.pestRoutineKey, v -> config.pestRoutineKey = v).desc("One routine step per press: loadout, plot, fight, warp");
        b.dropdown("Pest Chance Loadout", MapConfigScreen.LOADOUT_NAMES,
                () -> config.pestChanceLoadout, v -> config.pestChanceLoadout = v).desc("Loadout the routine swaps to for farming");
        b.dropdown("Rose Drag Loadout", MapConfigScreen.LOADOUT_NAMES,
                () -> config.roseDragLoadout, v -> config.roseDragLoadout = v).desc("Loadout the routine swaps to for fighting pests");
        b.toggle("Resume Attack After Loadout",
                () -> config.pestResumeAttack, v -> config.pestResumeAttack = v).desc("Holds attack again after the loadout swap");
        b.keybind("Attack Key (empty = vanilla)",
                () -> config.pestAttackKey, v -> config.pestAttackKey = v).desc("Key the routine holds to attack");
        b.toggle("Show Next Step HUD",
                () -> config.pestRoutineHud, v -> config.pestRoutineHud = v).desc("HUD showing the routine's next step");
        b.slider("Warp Delay", 0.0f, 5.0f,
                () -> config.pestWarpDelay, v -> config.pestWarpDelay = v, 1).desc("Wait before the routine warps (seconds)");
        b.label("Greenhouse Planner");
        b.toggle("Greenhouse Layout Ghost",
                () -> config.greenhousePlanner, v -> config.greenhousePlanner = v).desc("Ghost of a layout code in the Greenhouse");
        b.info("Only active in the Garden · paste a code with /tmap greenhouse <code>");
        b.info("SkyShards / SkyMutations links work too · /tmap greenhouse preset save|load <name>");
        b.dropdown("  Phase",
                new String[]{"Auto", "Floor", "Plants"},
                () -> com.teslamaps.features.GreenhousePlanner.phaseName(config.greenhousePhase),
                v -> config.greenhousePhase = "Floor".equals(v) ? 1 : "Plants".equals(v) ? 2 : 0);
        b.info("Auto shows the floor blocks first, plants once the floor is right");
        b.toggle("  Dim Everything But The Mutation",
                () -> config.greenhouseDimOthers, v -> config.greenhouseDimOthers = v);
        b.info("Rarest plant of the layout · /tmap greenhouse focus <plant|all>");
        b.toggle("  Growth Stage Colors",
                () -> config.greenhouseStages, v -> config.greenhouseStages = v);
        b.info("Red young to green ripe, with the stage over the plant");
        b.slider("    Highest Stage (0 = auto)", 0f, 20f,
                () -> (float) config.greenhouseStageMax, v -> config.greenhouseStageMax = Math.round(v), 0);
        b.toggle("    Stage 1 Is Ripe",
                () -> config.greenhouseStageInverted, v -> config.greenhouseStageInverted = v);
        b.info("/tmap greenhouse stages lists what is actually on the plot");
        b.toggle("  Plant Names",
                () -> config.greenhouseLabels, v -> config.greenhouseLabels = v);
        b.toggle("  Hide Placed Cells",
                () -> config.greenhouseHideDone, v -> config.greenhouseHideDone = v);
        b.toggle("  Through Walls",
                () -> config.greenhouseThroughWalls, v -> config.greenhouseThroughWalls = v);
        b.slider("  Ghost Opacity", 0.05f, 1f,
                () -> config.greenhouseAlpha, v -> config.greenhouseAlpha = v, 2);
        b.slider("  Rotation (x90°)", 0f, 3f,
                () -> (float) config.greenhouseRotation, v -> config.greenhouseRotation = Math.round(v), 0);
        b.toggle("  Mirror",
                () -> config.greenhouseMirror, v -> config.greenhouseMirror = v);
        b.toggle("  Real Plant Models",
                () -> config.greenhouseModels, v -> config.greenhouseModels = v).fresh()
                .desc("Missing plants show as see-through tinted plant heads");
        b.button("Manage Presets",
                () -> Minecraft.getInstance().gui.setScreen(new com.teslamaps.screen.GreenhousePresetsScreen(Minecraft.getInstance().gui.screen()))).fresh().desc("Save and load Greenhouse layouts");
        b.button("Paste Code From Clipboard", () -> {
            String err = com.teslamaps.features.GreenhousePlanner.load(
                    net.minecraft.client.Minecraft.getInstance().keyboardHandler.getClipboard());
            com.teslamaps.features.GreenhousePlanner.rescan();
            net.minecraft.client.Minecraft.getInstance().player.sendSystemMessage(
                    net.minecraft.network.chat.Component.literal(err == null
                            ? "§b[TeslaMaps] §fLayout loaded · " + com.teslamaps.features.GreenhousePlanner.status()
                            : "§b[TeslaMaps] §c" + err));
        }).desc("Loads a Greenhouse layout from your clipboard");
    }
}
