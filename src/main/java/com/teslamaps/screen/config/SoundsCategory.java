package com.teslamaps.screen.config;

import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.render.gui.GuiSounds;
import com.teslamaps.render.gui.GuiStyle;
import com.teslamaps.screen.*;
import net.minecraft.client.Minecraft;

public final class SoundsCategory {

    private SoundsCategory() {}

    public static void build(ConfigBuilder b, TeslaMapsConfig config) {
        b.label("Wither Key");
        b.toggle("Wither Key Pickup/Spawn Title", () -> config.keyPickupTitle, v -> config.keyPickupTitle = v)
                .desc("Title when a Wither or Blood Key is picked up or spawns");
        b.toggle("  Name Who Picked It Up", () -> config.keyPickupWho, v -> config.keyPickupWho = v).fresh()
                .desc("Shows who picked it up, in class colour");
        b.toggle("Wither Key Pickup Sound", () -> config.keyPickupSoundEnabled, v -> config.keyPickupSoundEnabled = v)
                .desc("Sound when a Wither or Blood Key is picked up");
        b.soundDropdown("  Pickup Sound",
                com.teslamaps.utils.SoundOptions.keys(),
                () -> config.keyPickupSound, v -> config.keyPickupSound = v);
        b.slider("  Pickup Volume", 0f, 4f,
                () -> config.keyPickupVolume, v -> config.keyPickupVolume = v, 2);
        b.toggle("Wither Key Spawn Sound", () -> config.keyOnGroundSoundEnabled, v -> config.keyOnGroundSoundEnabled = v)
                .desc("Sound when a key drops on the ground");
        b.soundDropdown("  Spawn Sound",
                com.teslamaps.utils.SoundOptions.keys(),
                () -> config.keyOnGroundSound, v -> config.keyOnGroundSound = v);
        b.slider("  Spawn Volume", 0f, 4f,
                () -> config.keyOnGroundVolume, v -> config.keyOnGroundVolume = v, 2);
        b.classFilter("Key Alerts: Only as Class", config.keySoundClasses);
        b.label("Secret Found");
        b.toggle("Secret Found Sound", () -> config.secretSound, v -> config.secretSound = v)
                .desc("Sound when you click or pick up a secret");
        b.dropdown("  Mode", new String[]{"Normal", "Rising Chime"},
                () -> config.secretSoundMode, v -> config.secretSoundMode = v)
                .desc("Rising Chime: pitch climbs per secret in the room");
        b.soundDropdown("Secret Sound Type",
                com.teslamaps.utils.SoundOptions.keys(),
                () -> config.secretSoundType, v -> config.secretSoundType = v)
                .desc("Sound used in Normal mode");
        b.slider("Secret Volume", 0f, 4f,
                () -> config.secretSoundVolume, v -> config.secretSoundVolume = v, 2)
                .desc("Volume of the secret sound");
        b.slider("Secret Pitch", 0.5f, 2f,
                () -> config.secretSoundPitch, v -> config.secretSoundPitch = v, 2)
                .desc("Pitch of the secret sound");
        b.toggle("Secret Item Pickup Sound", () -> config.secretItemPickupSound, v -> config.secretItemPickupSound = v)
                .desc("Also plays when you pick up a secret item");
        b.toggle("Secret Bat Kill Sound (replaces bat)", () -> config.secretSoundBatKill, v -> config.secretSoundBatKill = v).fresh()
                .desc("Killing a bat plays the secret sound, not the bat's");
        b.toggle("Only Real Secrets (skull id, no buttons)", () -> config.secretSoundRealOnly, v -> config.secretSoundRealOnly = v).fresh()
                .desc("Only chests, levers, essence/redstone skulls count");
        b.soundDropdown("  Chime Sound",
                com.teslamaps.utils.SoundOptions.keys(),
                () -> config.secretChimeSound, v -> config.secretChimeSound = v);
        b.slider("  Chime Volume", 0f, 4f,
                () -> config.secretChimeVolume, v -> config.secretChimeVolume = v, 2);
        b.toggle("  Mute Hypixel Chest Sound", () -> config.secretMuteChest, v -> config.secretMuteChest = v).fresh()
                .desc("Drops Hypixel's own chest secret sound (exact volume/pitch match)");
        b.toggle("  Mute Hypixel Lever Sound", () -> config.secretMuteLever, v -> config.secretMuteLever = v).fresh()
                .desc("Drops Hypixel's own lever secret sound (exact volume/pitch match)");
        b.label("Etherwarp");
        b.toggle("Custom Etherwarp Sound", () -> config.etherwarpCustomSound, v -> config.etherwarpCustomSound = v)
                .desc("Replaces the etherwarp sound with your own");
        b.toggle("  Zero-Ping Etherwarp Sound", () -> config.etherwarpZeroPing, v -> config.etherwarpZeroPing = v).fresh()
                .desc("Plays on click instead of waiting for the server");
        b.soundDropdown("  Etherwarp Sound",
                com.teslamaps.utils.SoundOptions.keys(),
                () -> config.etherwarpSound, v -> config.etherwarpSound = v);
        b.slider("  Etherwarp Volume", 0f, 20f,
                () -> config.etherwarpSoundVolume, v -> config.etherwarpSoundVolume = v, 1);
        b.slider("  Etherwarp Pitch", 0.5f, 2f,
                () -> config.etherwarpSoundPitch, v -> config.etherwarpSoundPitch = v, 2);
        b.label("Last Breath");
        b.slider("Last Breath Volume", 0f, 5f,
                () -> config.lastBreathVolume, v -> config.lastBreathVolume = v, 2)
                .desc("Volume of the bow charge ticks");
        b.slider("Last Breath Threshold (ticks)", 0f, 21f,
                () -> (float) config.lastBreathThreshold, v -> config.lastBreathThreshold = Math.round(v))
                .desc("Charge ticks before the ready sound plays");
        b.label("Sound Manager");
        b.toggle("Sound Manager (volume per sound)", () -> config.soundManager, v -> config.soundManager = v)
                .desc("Set the volume of any single game sound");
        b.button("  Open Sound Manager", () -> net.minecraft.client.Minecraft.getInstance()
                .gui.setScreen(new com.teslamaps.screen.SoundManagerScreen(Minecraft.getInstance().gui.screen())));
        b.info("Recent tab lists the last 100 played sounds");
        b.label("Sound & Particle Tracker");
        b.info("/tmap tracksounds [seconds|end|ignore <id>]");
        b.info("/tmap trackparticles [seconds|end|ignore <id>]");
        b.info("/tmap playsound <id> [pitch] [volume]");
        b.slider("  Shown For (s)", 1f, 20f,
                () -> (float) config.eventTrackerWindow, v -> config.eventTrackerWindow = Math.round(v));
        b.slider("  Max Lines", 1f, 100f,
                () -> (float) config.eventTrackerMaxLines, v -> config.eventTrackerMaxLines = Math.round(v));
        b.keybind("  Track Sounds Key", () -> config.trackSoundsKey, v -> config.trackSoundsKey = v);
        b.keybind("  Track Particles Key", () -> config.trackParticlesKey, v -> config.trackParticlesKey = v);
        b.label("Sound Hiders");
        b.toggle("Mute Bonzo Staff", () -> config.muteBonzoStaff, v -> config.muteBonzoStaff = v)
                .desc("Silences the Bonzo's Staff explosion sound");
        b.toggle("  Bonzo: Precise (keep real fireworks)", () -> config.muteBonzoStaffPrecise, v -> config.muteBonzoStaffPrecise = v);
        b.toggle("Mute Rat Pet", () -> config.muteRatPet, v -> config.muteRatPet = v).fresh()
                .desc("Bat squeak and chicken steps when no real one is near");
        b.toggle("  Squeak Only", () -> config.muteRatPetSqueakOnly, v -> config.muteRatPetSqueakOnly = v).fresh();
        b.toggle("Mute Backpack Opening Sound", () -> config.muteBackpackOpen, v -> config.muteBackpackOpen = v).fresh()
                .desc("No chest-open sound when a backpack opens");
        b.toggle("Mute Endermen In The End", () -> config.muteEndermanEnd, v -> config.muteEndermanEnd = v).fresh()
                .desc("All enderman sounds, only on The End island");
        b.toggle("Mute Blaze Slayer Sounds", () -> config.muteBlazeSounds, v -> config.muteBlazeSounds = v).fresh()
                .desc("Blaze, ghast, fire and lightning sounds, Crimson Isle only")
                .tags("slayer", "demonlord", "inferno", "blaze", "crimson");
        b.toggle("Mute Wolf Slayer Sounds", () -> config.muteWolfSounds, v -> config.muteWolfSounds = v).fresh()
                .desc("Every wolf sound, only in the Park and the Hub")
                .tags("slayer", "sven", "wolf");
        b.toggle("Mute Spider Slayer Sounds", () -> config.muteSpiderSounds, v -> config.muteSpiderSounds = v).fresh()
                .desc("Spider/bat/skeleton sounds,"
                        + "not while Demonlord is up")
                .tags("slayer", "tarantula", "spider", "skeleton");
        b.toggle("Mute Error Sound (wrong click / no mana)", () -> config.muteErrorSound, v -> config.muteErrorSound = v).fresh()
                .desc("Also the ability cooldown sound (enderman teleport, pitch 0, volume 8)").tags("cooldown", "ability", "mute");
        b.toggle("Mute Jerry-chine Gun", () -> config.muteJerrychine, v -> config.muteJerrychine = v).fresh()
                .desc("Villager sounds of Jerry-chine projectiles").tags("jerrygun", "villager");
        b.toggle("Mute Flower Of Truth", () -> config.muteFlowerOfTruth, v -> config.muteFlowerOfTruth = v).fresh()
                .desc("Eating sound of Flower of Truth projectiles").tags("truth", "eat");
        b.toggle("Quiet F7 Boss Sounds", () -> config.f7BossSounds, v -> config.f7BossSounds = v).fresh()
                .desc("Cuts ear-splitting F7 boss sounds above volume 1");
        b.toggle("  Cancel All Above 1.0", () -> config.f7BossSoundsAboveCap, v -> config.f7BossSoundsAboveCap = v).fresh();
        b.toggle("  Cap at 1.0 Instead of Cancel", () -> config.f7BossSoundsCap, v -> config.f7BossSoundsCap = v).fresh();
        b.toggle("Custom Hype Sound (wither blades)", () -> config.customHypeSound, v -> config.customHypeSound = v)
                .desc("Replaces the Hyperion wither blade sound");
        b.soundDropdown("  Hype Sound",
                com.teslamaps.utils.SoundOptions.keys(),
                () -> config.customHypeSoundType, v -> config.customHypeSoundType = v);
        b.slider("  Hype Sound Volume", 0f, 20f,
                () -> config.customHypeSoundVolume, v -> config.customHypeSoundVolume = v, 1);
        b.slider("  Hype Sound Pitch", 0.5f, 2f,
                () -> config.customHypeSoundPitch, v -> config.customHypeSoundPitch = v, 2);
    }
}
