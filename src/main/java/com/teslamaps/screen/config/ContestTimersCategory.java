package com.teslamaps.screen.config;

import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.render.gui.GuiSounds;
import com.teslamaps.render.gui.GuiStyle;
import com.teslamaps.screen.*;
import net.minecraft.client.Minecraft;

public final class ContestTimersCategory {

    private ContestTimersCategory() {}

    public static void build(ConfigBuilder b, TeslaMapsConfig config) {
        b.info("Foraging: :15 / :35 / :55, Farming: hourly at :15");
        b.info("The countdown HUD is Events > Upcoming Events HUD");
        b.label("Alerts");
        b.toggle("Contest Started Alert",
                () -> config.contestAlertStart, v -> config.contestAlertStart = v).desc("Alert when a contest starts");
        b.toggle("  Foraging Contests",
                () -> config.contestShowForaging, v -> config.contestShowForaging = v);
        b.toggle("  Farming Contests",
                () -> config.contestShowFarming, v -> config.contestShowFarming = v);
        b.toggle("Contest Crop Warning",
                () -> config.contestCropWarn, v -> config.contestCropWarn = v).fresh()
                .desc("Warns before a Jacob's contest with your crops")
                .tags("jacob", "crops", "contest", "warn");
        b.slider("  Seconds Before", 10f, 600f,
                () -> (float) config.contestCropWarnSeconds, v -> config.contestCropWarnSeconds = Math.round(v), 0).fresh();
        b.searchList("  Only For Crops (none = all)",
                () -> java.util.List.of(com.teslamaps.features.JacobContests.CROPS),
                crop -> config.contestCropWarnFor.contains(crop),
                crop -> { if (!config.contestCropWarnFor.remove(crop)) config.contestCropWarnFor.add(crop); }).fresh();
        b.toggle("  Flash Taskbar When Unfocused",
                () -> config.contestCropWarnFlash, v -> config.contestCropWarnFlash = v).fresh();
        b.toggle("Alert If < 5 Minutes Left",
                () -> config.contestAlert5Min, v -> config.contestAlert5Min = v).desc("\"No Ticket!\" alert under 5 min before the end");
        b.toggle("Alert Chat Message",
                () -> config.contestAlertChat, v -> config.contestAlertChat = v).desc("Contest alerts also print in chat");
        b.toggle("Alert Title",
                () -> config.contestAlertTitle, v -> config.contestAlertTitle = v).desc("Contest alerts also show as a title");
        b.soundDropdown("Alert Sound",
                com.teslamaps.utils.SoundOptions.keys(),
                () -> config.contestAlertSound, v -> config.contestAlertSound = v);
        b.slider("Alert Volume", 0f, 4f,
                () -> config.contestAlertVolume, v -> config.contestAlertVolume = v, 2);
        b.info("The two timers only fire while the ticket score is missing");
        b.label("Discord");
        b.toggle("Discord Ticket Alert",
                () -> config.contestDiscordAlert, v -> config.contestDiscordAlert = v).fresh()
                .desc("Bot DMs you at 5 min left with no ticket, rings from 2 min")
                .tags("discord", "dm", "bot", "ticket", "call");
        b.info("Setup: /tmap discord token <bot token>, /tmap discord user <your user id>");
        b.buttonRow(new String[] { "Test DM", "Test Ring", "Stop" }, new Runnable[] {
                () -> com.teslamaps.features.DiscordAlert.message("TeslaMaps test DM"),
                () -> com.teslamaps.features.DiscordAlert.ring("TeslaMaps test ring"),
                com.teslamaps.features.DiscordAlert::stop });
        b.label("Party Chat");
        b.toggle("Announce Contest to Party",
                () -> config.contestAnnounceParty, v -> config.contestAnnounceParty = v).desc("Sends /pc Contest Started on each foraging contest");
        b.info("Sends /pc Contest Started on every contest start");
        b.toggle("Announce Ticket to Party",
                () -> config.contestTicketAnnounce, v -> config.contestTicketAnnounce = v).desc("Sends /pc Ticket Acquired! at the ticket score");
        b.slider("  Ticket Score", 50f, 1000f,
                () -> (float) config.contestTicketScore, v -> config.contestTicketScore = Math.round(v), 0);
        b.info("Sends /pc Ticket Acquired! at that score in Miria's Contest");
        b.toggle("Hide Foraging At Ticket Score",
                () -> config.contestHideAtTicket, v -> config.contestHideAtTicket = v).desc("Hides the foraging timer once you have the ticket");
        b.info("Hidden until the next contest, survives lobby swaps");
    }
}
