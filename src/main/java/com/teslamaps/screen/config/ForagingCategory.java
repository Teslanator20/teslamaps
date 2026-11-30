package com.teslamaps.screen.config;

import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.render.gui.GuiSounds;
import com.teslamaps.render.gui.GuiStyle;
import com.teslamaps.screen.*;
import net.minecraft.client.Minecraft;

public final class ForagingCategory {

    private ForagingCategory() {}

    public static void build(ConfigBuilder b, TeslaMapsConfig config) {
        b.info("For Moonglade Marsh and Torrhus Canyon");
        b.label("Chat");
        b.toggle("Compact Tree Gifts",
                () -> config.foragingCompactGifts, v -> config.foragingCompactGifts = v).desc("Whole gift block as one line, hover kept");
        b.info("One line instead of the whole gift block, hover kept");
        b.toggle("  Session Totals in Hover", () -> config.foragingGiftTotals, v -> config.foragingGiftTotals = v).fresh()
                .desc("Adds this session's gift rewards per tree to the hover");
        b.toggle("  Hide Uncommon Drops", () -> config.foragingGiftHideUncommon, v -> config.foragingGiftHideUncommon = v)
                .desc("Stretching Sticks, Deep Root");
        b.toggle("  Hide Enchanted Books", () -> config.foragingGiftHideBooks, v -> config.foragingGiftHideBooks = v)
                .desc("First Impression, Missile, Karma");
        b.toggle("  Hide Boosters", () -> config.foragingGiftHideBoosters, v -> config.foragingGiftHideBoosters = v);
        b.toggle("  Hide Shards", () -> config.foragingGiftHideShards, v -> config.foragingGiftHideShards = v)
                .desc("Hummingbird, Chameleon");
        b.toggle("  Hide Runes", () -> config.foragingGiftHideRunes, v -> config.foragingGiftHideRunes = v);
        b.toggle("  Hide Misc Drops", () -> config.foragingGiftHideMisc, v -> config.foragingGiftHideMisc = v)
                .desc("Tree the Fish, pet item");
        b.toggle("  Hide Mobs", () -> config.foragingGiftHideMobs, v -> config.foragingGiftHideMobs = v)
                .desc("Phantoms and other mobs falling from the tree");
        b.toggle("Title For Mobs From The Tree", () -> config.foragingTreeMobTitle, v -> config.foragingTreeMobTitle = v).fresh()
                .desc("Red title when a mob falls from the Tree");
        b.toggle("Sweep Details HUD", () -> config.sweepDetailsHud, v -> config.sweepDetailsHud = v).fresh()
                .desc("Tree, toughness and sweep details on the HUD for 5s");
        b.toggle("Beeheemoth Spawn Title", () -> config.beeheemothTitle, v -> config.beeheemothTitle = v).fresh()
                .desc("BEEHEEMOTH! title with the sub-area it spawned in");
        b.toggle("Macaw Birdfeeder Title", () -> config.macawTitle, v -> config.macawTitle = v).fresh()
                .desc("MACAWS ATTRACTED! title when two Macaws come to the Birdfeeder");
        b.label("Sounds");
        b.toggle("Mute Phantoms",
                () -> config.foragingMutePhantoms, v -> config.foragingMutePhantoms = v).desc("Silences phantom sounds");
        b.toggle("  Also in Critter Safari",
                () -> config.foragingMutePhantomsSafari, v -> config.foragingMutePhantomsSafari = v).fresh()
                .desc("Haunted biome phantoms");
        b.toggle("Mute Fusion Machine",
                () -> config.foragingMuteFusion, v -> config.foragingMuteFusion = v).desc("Silences the loud Fusion Machine in Moonglade");
        b.toggle("Mute Tree Breaking",
                () -> config.foragingMuteTreeBreak, v -> config.foragingMuteTreeBreak = v).desc("Silences the tree breaking sound");
        b.info("Mutes it everywhere except Moonglade / Torrhus");
        b.toggle("  Also on Moonglade / Torrhus",
                () -> config.foragingMuteTreeBreakGalatea, v -> config.foragingMuteTreeBreakGalatea = v);
        b.label("Clean Tree View");
        b.toggle("Hide Block Break Effects",
                () -> config.foragingCleanTreeView, v -> config.foragingCleanTreeView = v).desc("Hides the flying logs when you chop a tree");
        b.toggle("Hide Rune Effects",
                () -> config.foragingHideRuneEffects, v -> config.foragingHideRuneEffects = v).desc("Hides the rune blocks around the tree");
        b.toggle("Hide Throwing Axe Particles",
                () -> config.hideThrowingAxeParticles, v -> config.hideThrowingAxeParticles = v).fresh()
                .desc("The wax trail of a flying Throwing Axe. Safari sparkles stay");
        b.label("Honeycomb");
        b.toggle("Lather Reminder",
                () -> config.latherReminder, v -> config.latherReminder = v).desc("Alert when a lathered tree runs out");
        b.info("12 min per tree, tracked for Helix / Fig / Mangrove");
        b.toggle("  Show Title",
                () -> config.latherReminderTitle, v -> config.latherReminderTitle = v);
        b.soundDropdown("  Sound",
                com.teslamaps.utils.SoundOptions.keys(),
                () -> config.latherReminderSound, v -> config.latherReminderSound = v);
        b.slider("  Volume", 0f, 4f,
                () -> config.latherReminderVolume, v -> config.latherReminderVolume = v, 2);
        b.toggle("Lather Overlay",
                () -> config.latherOverlay, v -> config.latherOverlay = v).desc("HUD with the lather time left per tree");
        b.toggle("  Foraging Islands Only",
                () -> config.latherOverlayForagingOnly, v -> config.latherOverlayForagingOnly = v);
        b.toggle("  Hide When Nothing Lathered",
                () -> config.latherOverlayOnlyWhenActive, v -> config.latherOverlayOnlyWhenActive = v);
        b.info("Position and scale in /tmap gui");

        b.label("Floor Drops");
        b.toggle("Floor Drop Highlight", () -> config.floorDrops, v -> config.floorDrops = v)
                .desc("Galatea, Torrhus and Safari. Gone once clicked")
                .tags("forest node", "string", "hunting");
        b.toggle("  Safari: Current Biome Only",
                () -> config.floorDropsSafariBiome, v -> config.floorDropsSafariBiome = v);
        b.color("  Floor Drop Color", () -> config.floorDropsColor, v -> config.floorDropsColor = v);

        b.label("Honeyhives");
        b.toggle("Queen Bee Title",
                () -> config.honeyhiveQueenBeeTitle, v -> config.honeyhiveQueenBeeTitle = v).desc("Title when the Queen Bee refills a hive");
        b.toggle("Honeyhive Helper", () -> config.honeyhiveHelper, v -> config.honeyhiveHelper = v)
                .desc("Tracks every hive's refill time from its nametag");
        b.toggle("  Hive List", () -> config.honeyhiveDisplay, v -> config.honeyhiveDisplay = v);
        b.info("Open an inventory to scroll it or click a hive for its waypoint");
        b.toggle("    List Outside Torrhus", () -> config.honeyhiveDisplayOutside, v -> config.honeyhiveDisplayOutside = v);
        b.slider("    Max Lines", 1f, 30f, () -> config.honeyhiveMaxLines, v -> config.honeyhiveMaxLines = v, 0);
        b.toggle("  Ready Waypoints", () -> config.honeyhiveReadyWaypoints, v -> config.honeyhiveReadyWaypoints = v);
        b.toggle("  Ready Sound", () -> config.honeyhiveReadySound, v -> config.honeyhiveReadySound = v);
        b.toggle("  Offer Navigation", () -> config.honeyhiveNavOffer, v -> config.honeyhiveNavOffer = v).fresh()
                .desc("After a hive, chat link paths you to the next ready one");
        b.label("Heart of the Forest");
        b.toggle("Highlight HotF Perks",
                () -> config.hotfHighlight, v -> config.hotfHighlight = v).desc("Colours perks by enabled, disabled or locked");
        b.color("  Enabled Color",
                () -> config.colorHotfEnabled, v -> config.colorHotfEnabled = v);
        b.color("  Disabled Color",
                () -> config.colorHotfDisabled, v -> config.colorHotfDisabled = v);
        b.color("  Locked Color",
                () -> config.colorHotfLocked, v -> config.colorHotfLocked = v);
        b.toggle("HotF Level As Stack Size",
                () -> config.hotfLevelStack, v -> config.hotfLevelStack = v).desc("Perk level shown as the item's stack size");
        b.toggle("HotF Tokens As Stack Size",
                () -> config.hotfTokenStack, v -> config.hotfTokenStack = v).desc("Token count shown as the item's stack size");
        b.toggle("Rotating Perk Display",
                () -> config.hotfPerkDisplay, v -> config.hotfPerkDisplay = v).desc("HUD with your Lottery and Beekeeper perk");
        b.toggle("  Foraging Islands Only",
                () -> config.hotfPerkDisplayForagingOnly, v -> config.hotfPerkDisplayForagingOnly = v);
        b.info("Position and scale in /tmap gui");

        b.label("Lasso");
        b.toggle("Lasso Display",
                () -> config.lassoDisplay, v -> config.lassoDisplay = v).desc("Lasso progress bar and REEL cue on the HUD");
        b.info("Progress bar and REEL on the HUD, position in /tmap gui");
        b.toggle("  Hide Bar Over The Animal", () -> config.lassoHideNametag, v -> config.lassoHideNametag = v).fresh()
                .desc("Removes the floating bar and REEL from the mob");
        b.toggle("  Background", () -> config.lassoBackground, v -> config.lassoBackground = v).fresh();
        b.soundDropdown("  Reel Sound",
                com.teslamaps.utils.SoundOptions.keys(),
                () -> config.lassoReelSound, v -> config.lassoReelSound = v);
        b.slider("  Volume", 0f, 4f,
                () -> config.lassoReelVolume, v -> config.lassoReelVolume = v, 2);
        b.slider("  Pitch", 0.5f, 2f,
                () -> config.lassoReelPitch, v -> config.lassoReelPitch = v, 2);
    }
}
