package com.teslamaps.screen.config;

import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.render.gui.GuiSounds;
import com.teslamaps.render.gui.GuiStyle;
import com.teslamaps.screen.*;
import net.minecraft.client.Minecraft;

public final class SkillsCategory {

    private SkillsCategory() {}

    public static void build(ConfigBuilder b, TeslaMapsConfig config) {
        b.label("Skill Tracker");
        b.toggle("Tracker HUD (XP/h and skill rates)", () -> config.skillTracker, v -> config.skillTracker = v)
                .desc("Session XP, XP/h and rates for the skill you train");
        b.toggle("  Only While Inventory Open", () -> config.skillTrackerHidden, v -> config.skillTrackerHidden = v);
        b.toggle("  Show in Dungeon", () -> config.skillTrackerInDungeon, v -> config.skillTrackerInDungeon = v);
        b.toggle("  Slayer Stats (avg kill/spawn, slayer XP/h)", () -> config.skillTrackerSlayerStats, v -> config.skillTrackerSlayerStats = v).fresh()
                .desc("Combat panel: avg kill/spawn time and slayer XP/h");
        String[] pinOptions = new String[com.teslamaps.features.SkillTracker.skills().length + 1];
        pinOptions[0] = "Auto";
        System.arraycopy(com.teslamaps.features.SkillTracker.skills(), 0, pinOptions, 1, pinOptions.length - 1);
        b.dropdown("  Tracker Skill", pinOptions,
                () -> config.skillTrackerPin == null || config.skillTrackerPin.isEmpty() ? "Auto" : config.skillTrackerPin,
                v -> config.skillTrackerPin = "Auto".equals(v) ? "" : v);
        b.info("Auto follows the XP, a skill keeps the panel on it");
        b.label("  Tracker Lines");
        for (String line : com.teslamaps.features.SkillTracker.LINES) {
            b.toggle("    Show " + line, () -> !config.skillTrackerHiddenLines.contains(line), v -> {
                if (v) config.skillTrackerHiddenLines.remove(line); else config.skillTrackerHiddenLines.add(line);
                com.teslamaps.features.SkillTracker.invalidate();
            });
        }
        b.toggle("  Pause Threshold per Skill", () -> config.skillTrackerPauseCustom, v -> config.skillTrackerPauseCustom = v).fresh()
                .desc("Idle seconds before the session clock pauses, per skill");
        String[] pauseSkills = com.teslamaps.features.SkillTracker.skills();
        String[] pauseSel = {pauseSkills[0]};
        b.dropdown("    Threshold Skill", pauseSkills, () -> pauseSel[0], v -> pauseSel[0] = v).fresh();
        b.slider("    Pause After (s)", 5f, 300f,
                () -> (float) (com.teslamaps.features.SkillTracker.idleCapMs(pauseSel[0]) / 1000L),
                v -> config.skillTrackerPauseSec.put(pauseSel[0], Math.round(v)), 0).fresh();
        b.label("Flare Mode");
        b.toggle("Flare Mode HUD", () -> config.flareMode, v -> config.flareMode = v)
                .desc("Hunting + Combat panel with flare kill counts");
        b.info("Hunting and Combat at once, plus the flare bestiary count");
        b.info("3x check reads the Book of Stats kill counter on the held weapon");
        b.info("Open the Bestiary menu once for the absolute kill total");
        b.toggle("  Chat Warning on 1x", () -> config.flareWarnChat, v -> config.flareWarnChat = v);
        b.toggle("  Warning Sound", () -> config.flareWarnSound, v -> config.flareWarnSound = v);
        b.slider("  Warning Interval (s)", 5f, 120f,
                () -> (float) config.flareWarnSeconds, v -> config.flareWarnSeconds = Math.round(v), 0);
        b.info("/tmap flare on|off · pause · reset · mob <name>");
        b.info("[Pause]/[Reset] sit on the panel while the inventory is open");
        b.label("Pet");
        b.toggle("Pet HUD", () -> config.petOverlay, v -> config.petOverlay = v)
                .desc("Equipped pet with level and XP progress");
        b.info("Equipped pet with level, XP progress and held item");
        b.info("Needs the Pet tab widget (/widget). Move it in /tmap gui");
        b.info("Open /pets once: rarity, skin and exact XP are then remembered per profile");
        b.toggle("  Skin Icon", () -> config.petOverlaySkinIcon, v -> config.petOverlaySkinIcon = v);
        b.toggle("  XP Ring Around Icon", () -> config.petOverlayRing, v -> config.petOverlayRing = v);
        b.toggle("  XP/h Line", () -> config.petOverlayXpRate, v -> config.petOverlayXpRate = v);
        b.toggle("  Time to Next / Max Level", () -> config.petOverlayEta, v -> config.petOverlayEta = v);
        b.toggle("  Show Last Pet", () -> config.petOverlayLastPet, v -> config.petOverlayLastPet = v);
        b.toggle("  Exp Share Pets", () -> config.petOverlayExpShare, v -> config.petOverlayExpShare = v).fresh()
                .desc("Small icons and lines for your Exp Share pets");
        b.toggle("  Animate XP Ring", () -> config.petOverlayAnimate, v -> config.petOverlayAnimate = v).fresh();
        b.toggle("  Session Leveling", () -> config.petOverlaySession, v -> config.petOverlaySession = v)
                .desc("Levels gained, levels/h and time to max. Reset: /tmap petlevel reset")
                .tags("pet", "golden dragon", "gdrag", "exp share", "level", "tracker", "pet leveling");
        b.toggle("    Progress Bars", () -> config.petLevelTrackerBars, v -> config.petLevelTrackerBars = v)
                .desc("Level progress bar under each pet whose xp is known");
        b.toggle("  Level 100 / Max Alert", () -> config.petLevelMilestone, v -> config.petLevelMilestone = v)
                .desc("Title + sound when a pet hits level 100 or max");
        b.lineOrder("  Lines (drag to sort, click to hide)", com.teslamaps.features.pets.PetOverlay.LINES_ID).fresh();
        b.info("Pet XP estimate counts Diana, Beastmaster Crest, Battle Experience and Exp Share").fresh();
        b.toggle("  Pet Panel In Inventory", () -> config.petInventoryPanel, v -> config.petInventoryPanel = v).fresh()
                .desc("Active pet above your inventory. Click it to open /pets");
        b.toggle("  Kat: Level After Upgrade", () -> config.petKatLevel, v -> config.petKatLevel = v).fresh()
                .desc("Kat's menu: the pet's level at the next rarity, next to the menu");
        b.toggle("  Pet Swap Title", () -> config.petSwapTitle, v -> config.petSwapTitle = v).fresh()
                .desc("Big title with the new pet when Autopet swaps")
                .tags("autopet", "title");
        b.toggle("    Also On Summon", () -> config.petSwapTitleSummon, v -> config.petSwapTitleSummon = v).fresh();
        b.toggle("    Only In Dungeons", () -> config.petSwapTitleDungeonOnly, v -> config.petSwapTitleDungeonOnly = v).fresh();
        b.toggle("    Sound", () -> config.petSwapTitleSound, v -> config.petSwapTitleSound = v).fresh();
        b.slider("    Duration (s)", 0.5f, 5f, () -> config.petSwapTitleSeconds, v -> config.petSwapTitleSeconds = v, 1).fresh();
        b.toggle("  Pet Maxed Title", () -> config.petMaxedTitle, v -> config.petMaxedTitle = v).fresh()
                .desc("\"Pet is Maxed!\" title and sound at max level");
        b.toggle("Pet Level On Slots", () -> config.petSlotLevel, v -> config.petSlotLevel = v).fresh()
                .desc("Level in the corner of every pet item");
        b.toggle("  Hide At Max Level", () -> config.petSlotLevelHideMax, v -> config.petSlotLevelHideMax = v).fresh();
        b.toggle("  Level Progress %", () -> config.petSlotLevelPercent, v -> config.petSlotLevelPercent = v).fresh();
        b.toggle("Pet XP Tooltip", () -> config.petExpTooltip, v -> config.petExpTooltip = v).fresh()
                .desc("Pet tooltip: progress to max level and total XP (Shift)");
        b.toggle("  Without Shift", () -> config.petExpTooltipAlways, v -> config.petExpTooltipAlways = v).fresh();
        b.toggle("  Level XP Numbers", () -> config.petExpTooltipLevelXp, v -> config.petExpTooltipLevelXp = v).fresh()
                .desc("EXP: 2,345/10,000 line under the level bar");
        b.toggle("Favorite Pets", () -> config.petFavorites, v -> config.petFavorites = v).fresh()
                .desc("Key over a pet in the menu marks it with a color");
        b.keybind("  Favorite Key", () -> config.petFavoriteKey, v -> config.petFavoriteKey = v).fresh();
        b.color("  Favorite Color", () -> config.petFavoriteColor, v -> config.petFavoriteColor = v).fresh();
        b.label("Skill XP Display");
        b.toggle("Skill XP Display", () -> config.skillExpDisplay, v -> config.skillExpDisplay = v)
                .desc("Skill XP gain as its own HUD element");
        b.info("Cuts the +XP out of the action bar into its own HUD element");
        b.toggle("  Skill Icon", () -> config.skillExpIcon, v -> config.skillExpIcon = v);
        b.toggle("  Level Prefix", () -> config.skillExpLevel, v -> config.skillExpLevel = v);
        String[] xpFormats = {"As Sent", "Percent", "XP / Needed"};
        b.dropdown("  Progress Format", xpFormats,
                () -> xpFormats[Math.max(0, Math.min(2, config.skillExpFormat))],
                v -> config.skillExpFormat = java.util.Arrays.asList(xpFormats).indexOf(v));
        b.toggle("  Actions Left", () -> config.skillExpActionsLeft, v -> config.skillExpActionsLeft = v);
        b.toggle("  Progress Bar", () -> config.skillExpBar, v -> config.skillExpBar = v);
        b.slider("    Bar Width", 40f, 250f, () -> (float) config.skillExpBarWidth, v -> config.skillExpBarWidth = Math.round(v), 0);
        b.color("    Bar Color", () -> config.skillExpBarColor, v -> config.skillExpBarColor = v);
        b.info("Level, Percent <-> XP and Actions Left need the Skills tab widget");
        b.info("Move it in /tmap gui");
        b.info("Keeps tracking either way — [Hide]/[Show] in the panel does the same");
        b.toggle("Overflow Levels (menu + chat)", () -> config.skillOverflow, v -> config.skillOverflow = v)
                .desc("Skill levels past the cap in menus and chat");
        b.toggle("  Crop Milestones Too", () -> config.cropMilestoneOverflow, v -> config.cropMilestoneOverflow = v).fresh()
                .desc("Crop milestone tiers past 46 in the menu and chat")
                .tags("garden", "milestone", "farming");
        b.toggle("    Average Crop Milestone", () -> config.cropMilestoneAverage, v -> config.cropMilestoneAverage = v).fresh();
        b.toggle("  Tier On Crop / Composter Upgrades", () -> config.gardenUpgradeStackTier, v -> config.gardenUpgradeStackTier = v).fresh()
                .tags("garden", "composter");
        b.toggle("Overflow Skill Avg. (menu tooltip)", () -> config.skillAvgOverflow, v -> config.skillAvgOverflow = v)
                .desc("Skill average counts overflow levels");
        b.toggle("Level as Stack Size (skills menu)", () -> config.skillLevelStackSize, v -> config.skillLevelStackSize = v)
                .desc("Skill level as the item count in the skills menu");
        b.toggle("  Also Dungeon Menus (Cata/Class/SB Level)", () -> config.dungeonLevelSlotText, v -> config.dungeonLevelSlotText = v).fresh()
                .desc("Levels on Dungeoneering, Classes, Ready Up, Profile head");
        b.info("Combat adds kills/bosses/cocoons, Fishing double hooks, Foraging gifts and whispers");
        String[] catchSources = {"Auto", "Sea Creatures", "Every Catch"};
        b.dropdown("Fishing Counts", catchSources,
                () -> catchSources[Math.max(0, Math.min(2, config.fishingCatchSource))],
                v -> config.fishingCatchSource = switch (v) {
                    case "Sea Creatures" -> 1;
                    case "Every Catch" -> 2;
                    default -> 0;
                })
                .desc("What the fishing tracker counts as a catch");
        b.info("Sea Creatures = chat lines only, Every Catch = counts by Fishing XP");
        b.info("Auto counts creatures while they keep coming in, otherwise every catch");
        b.info("The panel shows the session time and a Reset button in the inventory");
        b.info("Open the Skills menu once so the tracker knows your total XP");
        b.label("Deployables");
        b.toggle("Deployable Overlay",
                () -> config.deployableOverlay, v -> config.deployableOverlay = v)
                .desc("Time left on nearby orbs, lanterns and flares");
        b.info("Time left on power orbs, lanterns, Umberella");
        b.toggle("  Only Highest Tier",
                () -> config.deployableHighestTierOnly, v -> config.deployableHighestTierOnly = v);
        b.toggle("  Big Icon (strongest only)",
                () -> config.deployableIconMode, v -> config.deployableIconMode = v);
        b.toggle("    Spinning 3D Orb",
                () -> config.deployableOrb3d, v -> config.deployableOrb3d = v).fresh()
                .desc("Rotating 3D orb/lantern instead of a flat icon");
        b.toggle("  Power Orbs",
                () -> config.deployableFlux, v -> config.deployableFlux = v);
        b.toggle("  Lanterns",
                () -> config.deployableLantern, v -> config.deployableLantern = v);
        b.toggle("  Umberella",
                () -> config.deployableUmbrella, v -> config.deployableUmbrella = v);
        b.toggle("  Black Hole",
                () -> config.deployableBlackHole, v -> config.deployableBlackHole = v);
        b.toggle("  Flares",
                () -> config.deployableFlare, v -> config.deployableFlare = v);
        b.toggle("    Flare Extras", () -> config.deployableFlareExtras, v -> config.deployableFlareExtras = v).fresh()
                .desc("Flare range, timer at the flare, expiry warning")
                .tags("flare", "sos", "alert", "warning", "range", "mana");
        b.dropdown("      Range Display", com.teslamaps.features.FlareExtras.RANGE_MODES,
                () -> config.deployableFlareRange, v -> config.deployableFlareRange = v).fresh();
        b.color("      Warning Flare Color", () -> config.colorFlareWarning, v -> config.colorFlareWarning = v).fresh();
        b.color("      Alert Flare Color", () -> config.colorFlareAlert, v -> config.colorFlareAlert = v).fresh();
        b.color("      SOS Flare Color", () -> config.colorFlareSos, v -> config.colorFlareSos = v).fresh();
        b.toggle("      Timer At Flare", () -> config.deployableFlareWorldText, v -> config.deployableFlareWorldText = v).fresh();
        b.toggle("      Mana Regen Buff In Overlay", () -> config.deployableFlareManaBuff, v -> config.deployableFlareManaBuff = v).fresh();
        b.slider("      Expiry Warning (s, 0 = off)", 0, 60,
                () -> (float) config.deployableFlareWarn, v -> config.deployableFlareWarn = Math.round(v), 0).fresh();
        b.toggle("      Screen Flash While Expiring", () -> config.deployableFlareFlash, v -> config.deployableFlareFlash = v).fresh();
        b.color("        Flash Color", () -> config.deployableFlareFlashColor, v -> config.deployableFlareFlashColor = v).fresh();
        b.toggle("      Hide Flame Particles", () -> config.deployableFlareHideParticles, v -> config.deployableFlareHideParticles = v).fresh();
        b.info("Flares have no nametag, the timer starts when you see them");
        b.toggle("  Other Deployables (flares, ...)",
                () -> config.deployableOthers, v -> config.deployableOthers = v);
        b.toggle("  Reminder: Nothing Placed",
                () -> config.deployableReminder, v -> config.deployableReminder = v).fresh()
                .desc("Title + sound when no orb/lantern/Umberella is up")
                .tags("power orb", "lantern", "umberella", "reminder", "forgot");
        b.toggle("    Power Orb in Slayer Boss",
                () -> config.deployableReminderSlayer, v -> config.deployableReminderSlayer = v).fresh();
        b.toggle("    Lantern in Mineshaft",
                () -> config.deployableReminderMineshaft, v -> config.deployableReminderMineshaft = v).fresh();
        b.toggle("    Umberella on Trophy Fish",
                () -> config.deployableReminderTrophy, v -> config.deployableReminderTrophy = v).fresh();
        b.slider("    Delay (s)", 0f, 30f,
                () -> config.deployableReminderDelay, v -> config.deployableReminderDelay = v, 0).fresh();
        b.toggle("  Totem of Corruption",
                () -> config.deployableTotem, v -> config.deployableTotem = v).fresh()
                .desc("Time left and owner of the nearest Totem of Corruption")
                .tags("totem", "corruption", "fishing");
        b.toggle("    Only Own Totem",
                () -> config.deployableTotemOwnOnly, v -> config.deployableTotemOwnOnly = v).fresh();
        b.dropdown("    Range Display", new String[] {"Off", "Wireframe", "Ring At Feet"},
                () -> config.deployableTotemRange, v -> config.deployableTotemRange = v).fresh();
        b.color("    Range Color",
                () -> config.colorTotemRange, v -> config.colorTotemRange = v).fresh();
        b.slider("    Expiry Warning (s, 0 = off)", 0, 60,
                () -> (float) config.deployableTotemWarn, v -> config.deployableTotemWarn = Math.round(v), 0).fresh();
        b.toggle("    Hide Witch Particles",
                () -> config.deployableTotemHideParticles, v -> config.deployableTotemHideParticles = v).fresh();
        b.toggle("  Soulflow Display",
                () -> config.soulflowDisplay, v -> config.soulflowDisplay = v).fresh()
                .desc("Internalized soulflow amount on screen");
        b.toggle("  Low Soulflow Warning",
                () -> config.lowSoulflowWarning, v -> config.lowSoulflowWarning = v).fresh()
                .desc("\"Low Soulflow\" title once it drops to the threshold");
        b.slider("    Threshold", 0, 1000, () -> (float) config.lowSoulflowThreshold,
                v -> config.lowSoulflowThreshold = Math.round(v), 0).fresh();
        b.info("Position and scale in /tmap gui");
        b.toggle("Hide Deployable Particles",
                () -> config.deployableHideParticles, v -> config.deployableHideParticles = v)
                .desc("Hides orb and lantern particles");
        b.label("Fixes");
        b.toggle("Fix Item Double Clicks",
                () -> config.fixDoubleClicks, v -> config.fixDoubleClicks = v)
                .desc("Blocks the duplicate click on daggers and rods");
        b.info("Hypixel fires blaze daggers and autopet rods twice on blocks");
    }
}
