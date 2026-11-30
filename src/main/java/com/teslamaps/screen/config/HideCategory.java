package com.teslamaps.screen.config;

import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.render.gui.GuiSounds;
import com.teslamaps.render.gui.GuiStyle;
import com.teslamaps.screen.*;
import net.minecraft.client.Minecraft;

public final class HideCategory {

    private HideCategory() {}

    public static void build(ConfigBuilder b, TeslaMapsConfig config) {
        b.label("Hide Players");
        b.toggle("Hide Players", () -> config.hidePlayers, v -> config.hidePlayers = v)
                .desc("Other players are not drawn within the distance below");
        b.toggle("  Only In Dungeon", () -> config.hidePlayersOnlyDungeon, v -> config.hidePlayersOnlyDungeon = v);
        b.toggle("  Hide All (any distance)", () -> config.hidePlayersAll, v -> config.hidePlayersAll = v);
        b.toggle("  Only At SS / 4th Device (P3)", () -> config.hidePlayersOnlyDevs, v -> config.hidePlayersOnlyDevs = v).fresh()
                .desc("Only hides players while you stand at SS or 4th device (P3)");
        b.slider("  Hide Distance", 0f, 32f,
                () -> config.hidePlayersDistance, v -> config.hidePlayersDistance = v);
        b.toggle("  Hide After Leap", () -> config.hidePlayersAfterLeap, v -> config.hidePlayersAfterLeap = v);
        b.slider("    Hide After Leap (s)", 0.5f, 10f,
                () -> config.hidePlayersAfterLeapSeconds, v -> config.hidePlayersAfterLeapSeconds = v);
        b.toggle("  See-Through Instead Of Hidden", () -> config.hidePlayersTransparent, v -> config.hidePlayersTransparent = v).fresh()
                .desc("Draws players see-through instead of hiding them");
        b.slider("    Opacity %", 0f, 100f, () -> config.hidePlayersOpacity, v -> config.hidePlayersOpacity = v, 0).fresh();
        b.label("Hide Dungeon Objects");
        b.button("Toggle All Dungeon Objects", () -> {
            int on = 0, total = 11;
            if (config.hideDeadMobs) on++;
            if (config.hideSoulweaverSkull) on++;
            if (config.hideSkeletonSkull) on++;
            if (config.hideThrownBones) on++;
            if (config.hideSuperboomTnt) on++;
            if (config.hideBlessing) on++;
            if (config.hideReviveStone) on++;
            if (config.hidePremiumFlesh) on++;
            if (config.hideHealerOrbs) on++;
            if (config.hideHealerFairy) on++;
            if (config.hideCheapCoins) on++;
            boolean nv = on <= total / 2;
            config.hideDeadMobs = nv; config.hideSoulweaverSkull = nv; config.hideSkeletonSkull = nv;
            config.hideThrownBones = nv; config.hideSuperboomTnt = nv; config.hideBlessing = nv;
            config.hideReviveStone = nv; config.hidePremiumFlesh = nv;
            config.hideHealerOrbs = nv; config.hideHealerFairy = nv; config.hideCheapCoins = nv;
            TeslaMapsConfig.save();
        });
        b.toggle("Hide Dead Mobs", () -> config.hideDeadMobs, v -> config.hideDeadMobs = v)
                .desc("Dungeon mobs vanish the moment they die");
        b.toggle("  Dead Mobs Not Clickable", () -> config.deadMobsUnpickable, v -> config.deadMobsUnpickable = v).fresh().cheat()
                .desc("Clicks and hits pass through corpses")
                .tags("no mob leftover", "corpse", "pickable", "dead");
        b.toggle("Hide Soulweaver Skull", () -> config.hideSoulweaverSkull, v -> config.hideSoulweaverSkull = v)
                .desc("Dungeons: hides Soulweaver skulls on the floor");
        b.toggle("Hide Skeleton Skulls", () -> config.hideSkeletonSkull, v -> config.hideSkeletonSkull = v)
                .desc("Dungeons: hides skeleton skulls thrown at you");
        b.toggle("  Keep Thrown Skulls Visible", () -> config.showMovingSkulls, v -> config.showMovingSkulls = v);
        b.toggle("Highlight Thrown Skulls", () -> config.highlightMovingSkulls, v -> config.highlightMovingSkulls = v)
                .desc("Dungeons: glow on skulls that are flying");
        b.toggle("Hide Thrown Bones", () -> config.hideThrownBones, v -> config.hideThrownBones = v)
                .desc("Dungeons: hides bones thrown by skeletons");
        b.toggle("  Also Archer Passive (Bone Meal)", () -> config.hideArcherPassive, v -> config.hideArcherPassive = v).fresh()
                .desc("Hides the bone meal items circling an Archer");
        b.toggle("Hide Superboom TNT", () -> config.hideSuperboomTnt, v -> config.hideSuperboomTnt = v)
                .desc("Dungeons: hides dropped Superboom TNT items");
        b.toggle("Hide Blessing Orbs", () -> config.hideBlessing, v -> config.hideBlessing = v)
                .desc("Dungeons: hides the Blessing of ... orbs");
        b.toggle("Hide Revive Stone", () -> config.hideReviveStone, v -> config.hideReviveStone = v)
                .desc("Dungeons: hides dropped Revive Stones");
        b.toggle("Hide Premium Flesh", () -> config.hidePremiumFlesh, v -> config.hidePremiumFlesh = v)
                .desc("Dungeons: hides dropped Premium Flesh");
        b.toggle("Hide Healer Orbs", () -> config.hideHealerOrbs, v -> config.hideHealerOrbs = v)
                .desc("Dungeons: hides the orbs Healers drop");
        b.toggle("  Also Hide Orb Particles", () -> config.hideHealerOrbParticles, v -> config.hideHealerOrbParticles = v).fresh()
                .desc("Drops the dust trail within 8 blocks of a hidden orb");
        b.toggle("Hide Healer Fairy", () -> config.hideHealerFairy, v -> config.hideHealerFairy = v)
                .desc("Dungeons: hides the Healer's fairy");
        b.toggle("Hide Hidden Item Particles", () -> config.hideDungeonItemParticles, v -> config.hideDungeonItemParticles = v)
                .desc("No particles at hidden dungeon items");
        b.info("Firework/dust at hidden Superboom, Revive Stone, Premium Flesh and orbs");
        b.toggle("Hide Cheap Coins", () -> config.hideCheapCoins, v -> config.hideCheapCoins = v)
                .desc("Hides dropped coin heads");
        b.label("Screen & World Hiders");
        b.button("Toggle All Screen & World Hiders", () -> {
            int enabled = 0, total = 21;
            if (config.noFire) enabled++;
            if (config.noWaterOverlay) enabled++;
            if (config.noVignette) enabled++;
            if (config.noBlind) enabled++;
            if (config.noNausea) enabled++;
            if (config.noDeathAnimation) enabled++;
            if (config.hideInventoryEffects) enabled++;
            if (config.noEffects) enabled++;
            if (config.noLightning) enabled++;
            if (config.noExplosions) enabled++;
            if (config.noBlockBreaking) enabled++;
            if (config.noFallingBlocks) enabled++;
            if (config.noArrows) enabled++;
            if (config.noStuckArrows) enabled++;
            if (config.noFog) enabled++;
            if (config.noHurtCam) enabled++;
            if (config.noXpOrbs) enabled++;
            if (config.hideClouds) enabled++;
            if (config.noEnchantGlint) enabled++;
            if (config.hideArmorBar) enabled++;
            if (config.hideHungerBar) enabled++;
            boolean newValue = enabled <= total / 2;
            config.noFire = newValue;
            config.noWaterOverlay = newValue;
            config.noVignette = newValue;
            config.noBlind = newValue;
            config.noNausea = newValue;
            config.noDeathAnimation = newValue;
            config.hideInventoryEffects = newValue;
            config.noEffects = newValue;
            config.noLightning = newValue;
            config.noExplosions = newValue;
            config.noBlockBreaking = newValue;
            config.noFallingBlocks = newValue;
            config.noArrows = newValue;
            config.noStuckArrows = newValue;
            config.noFog = newValue;
            config.noHurtCam = newValue;
            config.noXpOrbs = newValue;
            config.hideClouds = newValue;
            config.noEnchantGlint = newValue;
            config.hideArmorBar = newValue;
            config.hideHungerBar = newValue;
            TeslaMapsConfig.save();
        });
        b.label("World & Weather");
        b.toggle("Hide Clouds",
                () -> config.hideClouds, v -> config.hideClouds = v)
                .desc("Sky has no clouds");
        b.toggle("  Only On Selected Islands", () -> config.hideCloudsIslands, v -> config.hideCloudsIslands = v).fresh()
                .desc("Clouds stay visible on the other islands");
        b.searchList("    Cloud Islands", () -> com.teslamaps.features.IslandClouds.ISLANDS,
                config.cloudHiderIslands::contains, t -> {
                    if (!config.cloudHiderIslands.remove(t)) config.cloudHiderIslands.add(t);
                }).fresh();
        b.toggle("Hide Fog", () -> config.noFog, v -> config.noFog = v)
                .desc("Removes world fog");
        b.toggle("Nether Fog (Crimson Isle)", () -> config.noNetherFog, v -> config.noNetherFog = v)
                .desc("Removes Crimson Isle fog");
        b.info("Removes the crimson isle fog even while Hide Fog is off");
        b.toggle("  Normal Fog Color Under Night Vision", () -> config.crimsonFogColorFix, v -> config.crimsonFogColorFix = v).fresh()
                .desc("Crimson Isle: night vision no longer brightens the fog")
                .tags("fog", "crimson", "night vision", "nether");
        b.toggle("Hide Lightning", () -> config.noLightning, v -> config.noLightning = v)
                .desc("Lightning bolts are not drawn");
        b.toggle("  Hide Sky Flash", () -> config.noLightningSkyFlash, v -> config.noLightningSkyFlash = v).fresh()
                .desc("The sky no longer lights up when lightning strikes");
        b.toggle("Hide Falling Blocks", () -> config.noFallingBlocks, v -> config.noFallingBlocks = v)
                .desc("Falling blocks are not drawn");
        b.toggle("Hide Block Breaking", () -> config.noBlockBreaking, v -> config.noBlockBreaking = v)
                .desc("No crack animation on blocks you mine");
        b.toggle("  Only In Garden", () -> config.noBlockBreakingGardenOnly, v -> config.noBlockBreakingGardenOnly = v).fresh();
        b.toggle("  Hide Block Hit Particles", () -> config.noBlockHitParticles, v -> config.noBlockHitParticles = v).fresh()
                .desc("Also drops the crack particles on every hit while mining or farming");
        b.toggle("Particle Hider", () -> config.particleHider, v -> config.particleHider = v).fresh()
                .desc("Hides particles by distance or type");
        b.toggle("  Far Particles (40+ blocks)", () -> config.particleHideFar, v -> config.particleHideFar = v).fresh()
                .desc("Not in the M7 boss");
        b.toggle("  Close Redstone Dust", () -> config.particleHideCloseRedstone, v -> config.particleHideCloseRedstone = v).fresh()
                .desc("Redstone dust within 2 blocks of you");
        b.toggle("  Fireball Smoke", () -> config.particleHideFireball, v -> config.particleHideFireball = v).fresh();
        b.toggle("  Blaze Particles", () -> config.particleHideBlaze, v -> config.particleHideBlaze = v).fresh();
        b.toggle("  Enderman Particles", () -> config.particleHideEnderman, v -> config.particleHideEnderman = v).fresh();
        b.toggle("  Fire Block Particles", () -> config.particleHideFireBlock, v -> config.particleHideFireBlock = v).fresh();
        b.toggle("  All Smoke", () -> config.particleHideSmoke, v -> config.particleHideSmoke = v).fresh();
        b.toggle("Hide XP Orbs", () -> config.noXpOrbs, v -> config.noXpOrbs = v)
                .desc("XP orbs are not drawn");
        b.toggle("Hide Firework Rockets", () -> config.hideFireworks, v -> config.hideFireworks = v).fresh()
                .desc("Bonzo Staff and all other firework rockets");
        b.toggle("Block At Packet Level", () -> config.packetHiders, v -> config.packetHiders = v)
                .desc("Drops lightning, falling block and XP orb spawns");
        b.info("Lightning/Falling Blocks/XP Orbs are then never created");
        b.info("Saves ticking them, not just drawing them");
        b.label("Combat Effects");
        b.toggle("Hide Explosions", () -> config.noExplosions, v -> config.noExplosions = v)
                .desc("No explosion particles and smoke");
        b.toggle("  Hide Wither Shield Hearts", () -> config.hideHypeHearts, v -> config.hideHypeHearts = v).fresh()
                .desc("Heart particles from Wither Shield healing");
        b.toggle("  Hide Enchant Rune Particles", () -> config.hideEnchantRunes, v -> config.hideEnchantRunes = v).fresh()
                .desc("Enchanting-table glyph particles from runes");
        b.toggle("  Not During Chicken Racing", () -> config.noExplosionsChickenRace, v -> config.noExplosionsChickenRace = v).fresh()
                .desc("Explosions stay visible during Chicken Racing (Jerry's Workshop)");
        b.toggle("Hide Wither Blade Implosion", () -> config.hideImplosions, v -> config.hideImplosions = v)
                .desc("Hides the Wither Blade implosion effect");
        b.info("Only near players holding Hyperion/Astraea/Valkyrie/Scylla");
        b.info("Use with Hide Explosions off to keep other smoke");
        b.toggle("Hide Arrows", () -> config.noArrows, v -> config.noArrows = v)
                .desc("Arrows are not drawn");
        b.toggle("  Only Arrows In The Ground", () -> config.noArrowsGroundedOnly, v -> config.noArrowsGroundedOnly = v).fresh()
                .desc("Flying arrows stay visible");
        b.toggle("  Only Own Arrows Nearby", () -> config.noArrowsOwnNearby, v -> config.noArrowsOwnNearby = v).fresh()
                .desc("Only your own arrows flying within 5 blocks");
        b.toggle("Hide Stuck Arrows", () -> config.noStuckArrows, v -> config.noStuckArrows = v)
                .desc("No arrows stuck in your body");
        b.toggle("Hide Death Animation", () -> config.noDeathAnimation, v -> config.noDeathAnimation = v)
                .desc("Dying mobs do not tip over and turn red");
        b.toggle("Hide Death Particles", () -> config.hideDeathParticles, v -> config.hideDeathParticles = v).fresh()
                .desc("No smoke puff when a mob dies");
        b.toggle("Hide Witherborn Withers", () -> config.hideWitherbornWithers, v -> config.hideWitherbornWithers = v).fresh()
                .desc("Withers from the Wither armor set bonus");
        b.toggle("Hide Armor On Armor Stands", () -> config.hideArmorStandArmor, v -> config.hideArmorStandArmor = v).fresh()
                .desc("Armor stands (displays, shops) are drawn without armor");
        b.label("Screen Overlays");
        b.toggle("Hide Fire Overlay", () -> config.noFire, v -> config.noFire = v)
                .desc("No flames over your screen while burning");
        b.toggle("  Hide Fire On All Entities", () -> config.hideEntityFire, v -> config.hideEntityFire = v).fresh()
                .desc("Burning mobs and players drawn without flames");
        b.toggle("  Shrink / Fade Instead Of Hide", () -> config.fireOverlayAdjust, v -> config.fireOverlayAdjust = v).fresh()
                .desc("Keeps the fire overlay on screen, with the height and opacity below");
        b.slider("    Fire Height %", 0f, 100f, () -> config.fireOverlayHeight, v -> config.fireOverlayHeight = v, 0).fresh();
        b.slider("    Fire Opacity %", 0f, 100f, () -> config.fireOverlayOpacity, v -> config.fireOverlayOpacity = v, 0).fresh();
        b.toggle("Hide Water Overlay", () -> config.noWaterOverlay, v -> config.noWaterOverlay = v)
                .desc("No blue tint when your view is underwater");
        b.toggle("Hide Vignette", () -> config.noVignette, v -> config.noVignette = v)
                .desc("No dark edges around the screen");
        b.toggle("Hide Blindness", () -> config.noBlind, v -> config.noBlind = v)
                .desc("Blindness effect no longer darkens your view");
        b.slider("  Blindness Fog Opacity %", 0f, 100f, () -> config.blindnessFogOpacity, v -> config.blindnessFogOpacity = v).fresh()
                .desc("0 removes blindness; above 0 only the fog fades to this");
        b.toggle("Hide Nausea", () -> config.noNausea, v -> config.noNausea = v)
                .desc("Nausea effect no longer warps your view");
        b.toggle("More Overlay Hiders", () -> config.moreOverlayHiders, v -> config.moreOverlayHiders = v).fresh()
                .desc("Master for the portal, pumpkin and in-block options");
        b.toggle("  Hide Portal Overlay", () -> config.hidePortalOverlay, v -> config.hidePortalOverlay = v).fresh();
        b.toggle("  Hide Pumpkin Overlay", () -> config.hidePumpkinOverlay, v -> config.hidePumpkinOverlay = v).fresh();
        b.toggle("  Hide In-Block Overlay", () -> config.hideInBlockOverlay, v -> config.hideInBlockOverlay = v).fresh()
                .desc("No block texture when your camera is inside a wall");
        b.toggle("  No Underwater FOV Change", () -> config.noWaterFov, v -> config.noWaterFov = v).fresh();
        b.toggle("  Hide Wither Impact Particles", () -> config.hideWitherImpactParticles, v -> config.hideWitherImpactParticles = v).fresh()
                .desc("Drops witch and heart particles (Hyperion spam)");
        b.label("Interface");
        b.toggle("Hide Potion Effects (Inventory)", () -> config.hideInventoryEffects, v -> config.hideInventoryEffects = v)
                .desc("No potion effect list beside the inventory");
        b.toggle("Hide Potion Effects (HUD)", () -> config.noEffects, v -> config.noEffects = v)
                .desc("No potion effect icons in the top-right");
        b.toggle("Hide Enchant Glint", () -> config.noEnchantGlint, v -> config.noEnchantGlint = v)
                .desc("Enchanted items lose their purple shimmer");
        b.toggle("  Only On Worn Armor", () -> config.noEnchantGlintArmorOnly, v -> config.noEnchantGlintArmorOnly = v).fresh()
                .desc("Items in inventory and hand keep their glint");
        b.toggle("Force Enchant Glint", () -> config.forceEnchantGlint, v -> config.forceEnchantGlint = v).fresh()
                .desc("Every enchanted item glints; Hide Enchant Glint wins");
        b.toggle("Hide Item Durability", () -> config.hideItemDurability, v -> config.hideItemDurability = v).fresh()
                .desc("No durability bar on items");
        b.toggle("Hide Armor Bar", () -> config.hideArmorBar, v -> config.hideArmorBar = v)
                .desc("No armor icons above the hotbar");
        b.toggle("Hide Hunger Bar", () -> config.hideHungerBar, v -> config.hideHungerBar = v)
                .desc("No hunger icons above the hotbar");
        b.toggle("Hide Item Cooldown Overlay", () -> config.hideItemCooldownOverlay, v -> config.hideItemCooldownOverlay = v).fresh()
                .desc("No white cooldown shading on items; own cooldown HUD stays");
        b.toggle("Hide Hotbar Item Name", () -> config.hideHotbarItemName, v -> config.hideHotbarItemName = v).fresh()
                .desc("SkyBlock: no item name above the hotbar when switching slots");
        b.toggle("Hide Health Hearts", () -> config.hideHealthBar, v -> config.hideHealthBar = v).fresh()
                .desc("No heart row above the hotbar");
        b.toggle("Hide Air Bubbles", () -> config.hideAirBar, v -> config.hideAirBar = v).fresh()
                .desc("No bubbles while underwater");
        b.toggle("Hide Absorption Hearts", () -> config.hideAbsorption, v -> config.hideAbsorption = v).fresh()
                .desc("No yellow hearts above the health bar");
        b.toggle("Hide Mount Health", () -> config.hideMountHealth, v -> config.hideMountHealth = v).fresh()
                .desc("Hearts of the horse or other mount you ride");
        b.toggle("Hide Boss Bar", () -> config.hideBossBar, v -> config.hideBossBar = v).fresh()
                .desc("Hides all boss bars, dungeon bosses included");
        b.toggle("Hide XP Bar", () -> config.hideXpBar, v -> config.hideXpBar = v).fresh()
                .desc("XP bar and level number; also horse jump and locator bar");
        b.toggle("Stop Hearts Bouncing", () -> config.stopHeartsBouncing, v -> config.stopHeartsBouncing = v).fresh()
                .desc("No regeneration wave over the health hearts");
        b.label("Action Bar");
        b.toggle("Filter Action Bar", () -> config.actionBarFilter, v -> config.actionBarFilter = v)
                .desc("Master for hiding single action bar segments");
        b.toggle("  Hide Entire Action Bar", () -> config.actionBarHideAll, v -> config.actionBarHideAll = v).fresh()
                .desc("Hides the whole action bar; features still read it");
        b.toggle("  Hide Health", () -> config.abHideHealth, v -> config.abHideHealth = v);
        b.toggle("  Hide Defense", () -> config.abHideDefense, v -> config.abHideDefense = v);
        b.toggle("  Hide Mana", () -> config.abHideMana, v -> config.abHideMana = v);
        b.toggle("  Hide Ability Mana Cost", () -> config.abHideAbilityMana, v -> config.abHideAbilityMana = v);
        b.toggle("  Hide Overflow Mana", () -> config.abHideOverflowMana, v -> config.abHideOverflowMana = v);
        b.toggle("  Hide Vitality", () -> config.abHideVitality, v -> config.abHideVitality = v);
        b.toggle("  Hide Armor Stacks", () -> config.abHideArmorStacks, v -> config.abHideArmorStacks = v);
        b.toggle("  Hide Location", () -> config.abHideLocation, v -> config.abHideLocation = v);
        b.toggle("  Hide Rift Time", () -> config.abHideRiftTime, v -> config.abHideRiftTime = v);
        b.toggle("  Hide Drill Fuel", () -> config.abHideDrillFuel, v -> config.abHideDrillFuel = v);
        b.toggle("  Hide Secrets", () -> config.abHideSecrets, v -> config.abHideSecrets = v);
        b.toggle("  Hide Skill XP", () -> config.abHideSkillXp, v -> config.abHideSkillXp = v);
        b.info("/tmap actionbar <text> hides any segment containing that text");
        b.info("/tmap debug actionbar prints the raw action bar + segments");
        b.label("Inventory");
        b.toggle("Hide Recipe Book Button", () -> config.hideRecipeBook, v -> config.hideRecipeBook = v)
                .desc("Removes the recipe book button in the inventory");
        b.toggle("Container Tweaks", () -> config.containerTweaks, v -> config.containerTweaks = v).fresh()
                .desc("Small cosmetic clean-ups for inventory and chest menus");
        b.toggle("  Remove Dark Background", () -> config.containerNoDim, v -> config.containerNoDim = v).fresh()
                .desc("No dark overlay behind open containers");
        b.toggle("  Custom Container Color", () -> config.containerTint, v -> config.containerTint = v).fresh()
                .desc("Tints the chest and inventory texture");
        b.color("  Container Color", () -> config.containerTintColor, v -> config.containerTintColor = v).fresh();
        b.toggle("  Hide Crafting Text", () -> config.hideCraftingText, v -> config.hideCraftingText = v).fresh()
                .desc("Hides the \"Crafting\" label in the inventory");
        b.toggle("  No Filler Pane Highlight", () -> config.noFillerPaneHighlight, v -> config.noFillerPaneHighlight = v).fresh()
                .desc("No hover highlight on unnamed glass panes");
        b.toggle("  Hide Offhand Slot Icon", () -> config.hideOffhandSlotIcon, v -> config.hideOffhandSlotIcon = v).fresh()
                .desc("Hides the shield placeholder in the empty offhand slot");
        b.label("Camera");
        b.toggle("No Hurt Camera Shake", () -> config.noHurtCam, v -> config.noHurtCam = v)
                .desc("Screen no longer tilts when you take damage");
        b.slider("  Hurt Tilt Strength", 0f, 2f,
                () -> config.hurtCamStrength, v -> config.hurtCamStrength = v, 2).fresh()
                .desc("0 = no tilt, 1 = vanilla, 2 = double");
    }
}
