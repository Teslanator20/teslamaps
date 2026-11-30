package com.teslamaps.screen.config;

import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.render.gui.GuiSounds;
import com.teslamaps.render.gui.GuiStyle;
import com.teslamaps.screen.*;
import net.minecraft.client.Minecraft;

public final class TimersCategory {

    private TimersCategory() {}

    public static void build(ConfigBuilder b, TeslaMapsConfig config) {
        b.info("All timers share one movable HUD block (/tmap gui).");
        b.label("Cooldowns");
        b.toggle("Warp Cooldown", () -> config.warpCooldown, v -> config.warpCooldown = v)
                .desc("30s countdown after entering or warping into a dungeon");
        b.toggle("  Per Player", () -> config.warpCooldownPerPlayer, v -> config.warpCooldownPerPlayer = v);
        b.toggle("  Only Own Cooldown", () -> config.warpCooldownOwnOnly, v -> config.warpCooldownOwnOnly = v);
        b.toggle("  Sound When Ready", () -> config.warpCooldownSound, v -> config.warpCooldownSound = v);
        b.slider("    Warp Sound Volume", 0f, 5f, () -> config.warpCooldownVolume, v -> config.warpCooldownVolume = v);
        b.toggle("  Block /joininstance", () -> config.warpCooldownBlockJoin, v -> config.warpCooldownBlockJoin = v).fresh()
                .desc("Blocks /joininstance and /instancerequeue during the cooldown");
        b.toggle("  \"Cooldown Over\" Message", () -> config.warpCooldownEndMessage, v -> config.warpCooldownEndMessage = v).fresh();
        b.toggle("  Wait Out Transfer Cooldown", () -> config.warpTransferWait, v -> config.warpTransferWait = v).fresh()
                .desc("Holds /warp, /is, /hub until the 3s transfer cooldown ends");
        b.toggle("    \"Transfer Cooldown Ended\" Message", () -> config.warpTransferWaitMessage, v -> config.warpTransferWaitMessage = v).fresh();
        b.toggle("Wither Shield Timer (W-Impact)", () -> config.witherShieldTimer, v -> config.witherShieldTimer = v)
                .desc("Cooldown of the Wither Impact shield ability");
        b.toggle("  Shield HUD", () -> config.witherShieldHud, v -> config.witherShieldHud = v);
        b.toggle("    Hide When Ready", () -> config.witherShieldHideReady, v -> config.witherShieldHideReady = v);
        b.toggle("    Compact", () -> config.witherShieldCompact, v -> config.witherShieldCompact = v);
        b.toggle("  Chime When Ready", () -> config.witherShieldChime, v -> config.witherShieldChime = v);
        b.toggle("Tactical Insertion Timer", () -> config.tacticalInsertionTimer, v -> config.tacticalInsertionTimer = v)
                .desc("Countdown after placing a Tactical Insertion");
        b.toggle("  Tactical HUD", () -> config.tacticalHud, v -> config.tacticalHud = v);
        b.toggle("  Return Waypoint", () -> config.tacticalWaypoint, v -> config.tacticalWaypoint = v);
        b.espStyle("  Tactical Waypoint", () -> config.tacticalWaypointEsp);
        b.toggle("Invincibility Timer", () -> config.invincibilityTimer, v -> config.invincibilityTimer = v)
                .desc("Bonzo, Spirit Mask and Phoenix Pet cooldowns after a save")
                .tags("mask", "bonzo", "spirit", "phoenix");
        b.toggle("  Announce Invincibility", () -> config.invincibilityAnnounce, v -> config.invincibilityAnnounce = v);
        b.toggle("  Announce Counter (n/3)", () -> config.invincibilityAnnounceCount, v -> config.invincibilityAnnounceCount = v);
        b.toggle("  Proc Title", () -> config.invincibilityTitle, v -> config.invincibilityTitle = v);
        b.dropdown("  Show", new String[]{"Default", "Always", "Any", "When Active", "On Cooldown"},
                () -> config.invincibilityShow, v -> config.invincibilityShow = v);
        b.toggle("  Hide Bonzo", () -> config.invincibilityHideBonzo, v -> config.invincibilityHideBonzo = v);
        b.toggle("  Hide Spirit", () -> config.invincibilityHideSpirit, v -> config.invincibilityHideSpirit = v);
        b.toggle("  Hide Phoenix", () -> config.invincibilityHidePhoenix, v -> config.invincibilityHidePhoenix = v);
        b.toggle("  Only In Dungeons", () -> config.invincibilityOnlyDungeon, v -> config.invincibilityOnlyDungeon = v);
        b.toggle("  Only In Boss", () -> config.invincibilityOnlyBoss, v -> config.invincibilityOnlyBoss = v);
        b.toggle("  Equipped Mask Marker", () -> config.invincibilityEquippedMarker, v -> config.invincibilityEquippedMarker = v);
        b.color("    Marker Color", () -> config.invincibilityEquippedColor, v -> config.invincibilityEquippedColor = v);
        b.toggle("  Cooldown On Mask Items", () -> config.invincibilityItemOverlay, v -> config.invincibilityItemOverlay = v);
        b.toggle("    As Durability Bar", () -> config.invincibilityItemDurability, v -> config.invincibilityItemDurability = v);
        b.toggle("    Phoenix On First Slot", () -> config.invincibilityPhoenixSlot, v -> config.invincibilityPhoenixSlot = v);
        b.color("    Item Cooldown Color", () -> config.invincibilityItemColor, v -> config.invincibilityItemColor = v);
        b.label("Dungeon");
        b.toggle("Spirit Pet Reminder (boss)", () -> config.spiritPetReminder, v -> config.spiritPetReminder = v)
                .desc("Reminds you to equip a Spirit pet for the boss");
        b.toggle("  Party Check (before start)", () -> config.spiritPetPartyCheck, v -> config.spiritPetPartyCheck = v).fresh()
                .desc("Chat and title when a party member shows a Spirit pet");
        b.toggle("Livid Invuln Timer (F5/M5)", () -> config.lividTimerHud, v -> config.lividTimerHud = v)
                .desc("Countdown of the Livid's invulnerability");
        b.toggle("  Ice Spray Alert", () -> config.lividIceSprayAlert, v -> config.lividIceSprayAlert = v);
        b.toggle("Fire Freeze Timer (F3/M3)", () -> config.fireFreezeTimer, v -> config.fireFreezeTimer = v).fresh()
                .desc("Countdown to the Fire Freeze Staff freeze, F3/M3");
        b.toggle("  Anvil Sound on NOW", () -> config.fireFreezeSound, v -> config.fireFreezeSound = v).fresh();
        b.toggle("Guardian HP Labels (F3/M3)", () -> config.guardianHealth, v -> config.guardianHealth = v).fresh()
                .desc("Health shown above the Professor's guardians");
        b.toggle("Bossbar Health (❤)", () -> config.bossbarHealth, v -> config.bossbarHealth = v)
                .desc("Shows boss health numbers on the boss bar");
        b.toggle("  Percent for All Other Bosses", () -> config.bossbarHealthPercent, v -> config.bossbarHealthPercent = v).fresh()
                .desc("Bosses with no known max HP and Kuudra show a percent");
        b.toggle("  Sadan's Interest Countdown (F6/M6)", () -> config.sadanInterest, v -> config.sadanInterest = v).fresh()
                .desc("Bar shows the real time left of the terracotta phase");
        b.toggle("  Hide Useless Bossbars", () -> config.bossbarHideUseless, v -> config.bossbarHideUseless = v).fresh()
                .desc("Hides Hypixel's ad and event bars, keeps boss bars");
        b.toggle("Scarf Spawn Timer (F2/M2)", () -> config.scarfSpawnTimer, v -> config.scarfSpawnTimer = v).fresh()
                .desc("Countdown to Scarf's undeads (7.75s) and Scarf (10s)");
        b.dropdown("Timer Format",
                new String[]{"Seconds", "Ticks", "Both"}, () -> config.tickTimerFormat, v -> config.tickTimerFormat = v)
                .desc("Show tick-based timers as seconds, ticks or both");
        b.toggle("  Hide Timer Prefix", () -> config.tickTimerNoPrefix, v -> config.tickTimerNoPrefix = v);
        b.toggle("  Hide Timer Suffix (s/t)", () -> config.tickTimerNoSuffix, v -> config.tickTimerNoSuffix = v);
        b.label("Kicked");
        b.toggle("Kick Handling", () -> config.kickedTimer, v -> config.kickedTimer = v)
                .desc("Wait timer and alerts after a kick or failed join");
        b.toggle("  Send /pc kicked", () -> config.kickedPartyMessage, v -> config.kickedPartyMessage = v);
        b.toggle("  Center Warning", () -> config.kickedCenterWarning, v -> config.kickedCenterWarning = v);
        b.slider("  Wait Time (s)", 10f, 180f, () -> (float) config.kickedWaitSeconds, v -> config.kickedWaitSeconds = Math.round(v), 0);
        b.toggle("  Rejoin Title", () -> config.kickedTitle, v -> config.kickedTitle = v);
        b.toggle("  Limbo Alert", () -> config.kickedLimboAlert, v -> config.kickedLimboAlert = v).fresh()
                .desc("Title, sound and chat line when you land in Limbo");
    }
}
