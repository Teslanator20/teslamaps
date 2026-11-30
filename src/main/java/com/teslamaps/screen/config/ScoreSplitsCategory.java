package com.teslamaps.screen.config;

import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.render.gui.GuiSounds;
import com.teslamaps.render.gui.GuiStyle;
import com.teslamaps.screen.*;
import net.minecraft.client.Minecraft;

public final class ScoreSplitsCategory {

    private ScoreSplitsCategory() {}

    public static void build(ConfigBuilder b, TeslaMapsConfig config) {
        b.label("Score Announce");
        b.toggle("Announce 300 (/pc)", () -> config.announce300, v -> config.announce300 = v)
                .desc("Party message when the run hits 300 score");
        b.toggle("Announce 270 (/pc)", () -> config.announce270, v -> config.announce270 = v)
                .desc("Party message when the run hits 270 score");
        b.toggle("  270 Score Title", () -> config.score270Title, v -> config.score270Title = v).fresh();
        b.toggle("  300 Score Title", () -> config.score300Title, v -> config.score300Title = v).fresh();
        b.toggle("    Title Sound", () -> config.scoreTitleSound, v -> config.scoreTitleSound = v).fresh();
        b.button("  Edit Score Texts", () -> Minecraft.getInstance().gui.setScreen(new TextFieldsScreen(
                Minecraft.getInstance().gui.screen(), "Score Texts", "& = color, {time} = run time, empty message = default",
                java.util.List.of(
                        new TextFieldsScreen.Field("270 Title", () -> config.score270TitleText, v -> config.score270TitleText = v),
                        new TextFieldsScreen.Field("270 Message", () -> config.score270Text, v -> config.score270Text = v),
                        new TextFieldsScreen.Field("300 Title", () -> config.score300TitleText, v -> config.score300TitleText = v),
                        new TextFieldsScreen.Field("300 Message", () -> config.score300Text, v -> config.score300Text = v))))).fresh()
                .desc("Title and message text for 270 and 300");
        b.toggle("Mimic Dead Message", () -> config.mimicDeadMessage, v -> config.mimicDeadMessage = v)
                .desc("Party message when the Mimic is killed");
        b.toggle("Prince Dead Message", () -> config.princeDeadMessage, v -> config.princeDeadMessage = v)
                .desc("Party message when a Prince is killed");
        b.buttonRow(new String[]{"Mimic Killed", "Prince Killed", "Bat Killed"}, new Runnable[]{
                com.teslamaps.dungeon.MimicDetector::markKilledManually,
                com.teslamaps.dungeon.DungeonScore::markPrinceKilledManually,
                com.teslamaps.dungeon.DungeonScore::markBatKilledManually});
        b.info("Sets the bonus by hand and sends the message if it was missed");
        b.toggle("Crypt Reminder (<5 at boss)", () -> config.cryptReminder, v -> config.cryptReminder = v)
                .desc("Warns if fewer than 5 crypts are broken");
        b.soundDropdown("  Crypt Reminder Sound",
                com.teslamaps.utils.SoundOptions.keys(), () -> config.cryptReminderSound, v -> config.cryptReminderSound = v);
        b.classFilter("  Crypt Reminder: Only as Class", config.cryptReminderClasses);
        b.dropdown("  Crypt Reminder Trigger", new String[]{com.teslamaps.dungeon.DungeonScore.CRYPT_TRIGGER_BLOOD,
                com.teslamaps.dungeon.DungeonScore.CRYPT_TRIGGER_RUN_START},
                () -> config.cryptReminderTrigger, v -> config.cryptReminderTrigger = v);
        b.slider("  Delay After Run Start (min)", 1f, 5f,
                () -> config.cryptReminderDelay, v -> config.cryptReminderDelay = v, 1);
        b.toggle("  Crypt Reminder Title", () -> config.cryptReminderTitle, v -> config.cryptReminderTitle = v);
        b.channel("  Crypt Reminder Announce", () -> config.cryptReminderChannel, v -> config.cryptReminderChannel = v);
        b.label("Dungeon Splits");
        b.toggle("Splits HUD", () -> config.splitsEnabled, v -> config.splitsEnabled = v)
                .desc("Run split times on screen, e.g. blood and boss");
        b.toggle("  Show PBs (per split)", () -> config.splitsShowPb, v -> config.splitsShowPb = v);
        b.toggle("  Show Delta To PB", () -> config.splitsShowDelta, v -> config.splitsShowDelta = v);
        b.toggle("  Send All Splits on End", () -> config.splitsSendAllOnEnd, v -> config.splitsSendAllOnEnd = v);
        b.toggle("  Custom Splits (per floor)", () -> config.customSplits, v -> config.customSplits = v).fresh()
                .desc("Own split points per floor, set by a chat message");
        b.button("    Edit Custom Splits", () -> Minecraft.getInstance().gui.setScreen(
                new CustomSplitsScreen(Minecraft.getInstance().gui.screen()))).fresh();
        b.toggle("  Show Tick Time", () -> config.splitsTickTime, v -> config.splitsTickTime = v).fresh()
                .desc("Server-tick time behind every split, lag independent");
        b.toggle("  Boss Entry Split", () -> config.splitsBossEntry, v -> config.splitsBossEntry = v).fresh()
                .desc("Extra row: run start until the boss, with PB");
        b.toggle("  Wither Door Count", () -> config.splitsWitherDoors, v -> config.splitsWitherDoors = v).fresh()
                .desc("Top row: wither doors on this run's map");
        b.toggle("  300 Score Split", () -> config.splits300Score, v -> config.splits300Score = v).fresh()
                .desc("Extra row: run start until 300 score, counts live and freezes at 300");
        b.toggle("  Current Split HUD", () -> config.splitsCurrentHud, v -> config.splitsCurrentHud = v).fresh()
                .desc("Only the running split in ticks, move it in /tmap gui");
        b.toggle("  Terminal Splits (P3 Sections)", () -> config.terminalSplits, v -> config.terminalSplits = v).fresh()
                .desc("Section and P3 time on every terminal/device line");
        b.toggle("    Use Server Ticks", () -> config.terminalSplitsServerTicks, v -> config.terminalSplitsServerTicks = v).fresh();
        b.label("Alerts & Stats");
        b.toggle("Room Cleared Alert", () -> config.roomClearedAlert, v -> config.roomClearedAlert = v).fresh()
                .desc("Title + pling when the room you stand in gets its checkmark");
        b.toggle("  Only Blood Rush Rooms", () -> config.roomClearedOnlyBloodRush, v -> config.roomClearedOnlyBloodRush = v).fresh()
                .desc("Only rooms with a wither or blood door");
        b.toggle("  No Blood Room Alert", () -> config.roomClearedNoBlood, v -> config.roomClearedNoBlood = v).fresh();
        b.toggle("  Odin Texts", () -> config.roomClearedOdinStyle, v -> config.roomClearedOdinStyle = v).fresh()
                .desc("Odin's wording: Room Cleared! white, Room Complete! green");
        b.toggle("Secrets Done Alert", () -> config.roomSecretsDoneAlert, v -> config.roomSecretsDoneAlert = v).fresh()
                .desc("Title when your room goes from white to green check");
        b.slider("Room Alert Time", 0.5f, 3.0f, () -> config.roomAlertTime, v -> config.roomAlertTime = v, 1).fresh()
                .desc("Seconds the room alert titles stay up");
        b.toggle("Auto Extra Stats", () -> config.autoExtraStats, v -> config.autoExtraStats = v)
                .desc("Runs /showextrastats when the run ends");
        b.info("Runs /showextrastats at the end of a run");
        b.toggle("Compact End-of-Run Summary", () -> config.extraStatsCompact, v -> config.extraStatsCompact = v).fresh()
                .desc("Replaces Hypixel's end block with ~6 short lines");
        b.dropdown("  Team Stats", new String[]{"Off", "Personal", "Team", "Both"},
                () -> config.extraStatsTeam, v -> config.extraStatsTeam = v).fresh();
        b.toggle("  Show Teammates", () -> config.extraStatsTeammates, v -> config.extraStatsTeammates = v).fresh();
        b.toggle("Server Lag Line", () -> config.serverLagTimer, v -> config.serverLagTimer = v).fresh()
                .desc("End of run: how long the server lagged");
    }
}
