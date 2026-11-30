package com.teslamaps.screen.config;

import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.render.gui.GuiSounds;
import com.teslamaps.render.gui.GuiStyle;
import com.teslamaps.screen.*;
import net.minecraft.client.Minecraft;

public final class PartyCategory {

    private PartyCategory() {}

    public static void build(ConfigBuilder b, TeslaMapsConfig config) {
        b.label("Party Chat & Alerts");
        b.toggle("Party Chat Commands (!8ball etc)", () -> config.chatCommands, v -> config.chatCommands = v)
                .desc("Party members can trigger !commands in chat");
        b.toggle("  Commands: Guild Chat", () -> config.chatCommandsGuild, v -> config.chatCommandsGuild = v);
        b.toggle("  Commands: Private Messages", () -> config.chatCommandsDm, v -> config.chatCommandsDm = v);
        b.toggle("  Commands: Co-op Chat", () -> config.chatCommandsCoop, v -> config.chatCommandsCoop = v);
        b.info("Guild/DM/Co-op answer only the harmless ones (8ball cf dice coords ping fps time)");
        b.toggle("  Commands: Whitelist Only", () -> config.chatCommandsWhitelistOnly, v -> config.chatCommandsWhitelistOnly = v);
        b.info("!pt !kick !promote !demote !allinv only from you + /tmap pcmd <name>");
        for (String k : com.teslamaps.features.ChatCommands.KEYS) {
            b.toggle("  !" + k, () -> com.teslamaps.features.ChatCommands.enabled(k), v -> {
                config.chatCommandsDisabled.remove(k);
                if (!v) config.chatCommandsDisabled.add(k);
            });
        }
        for (String k : com.teslamaps.features.ChatCommands.EXTRA_KEYS) {
            b.toggle("  !" + k, () -> com.teslamaps.features.ChatCommands.extraEnabled(k), v -> {
                config.chatCommandsExtraEnabled.remove(k);
                if (v) config.chatCommandsExtraEnabled.add(k);
            }).fresh().desc(switch (k) {
                case "tps" -> "Answers with the server TPS";
                case "location" -> "Answers with the island and the scoreboard location";
                case "holding" -> "Answers with the held item's name";
                case "boop" -> "!boop <name> runs /boop <name>";
                case "runs" -> "Answers with the Kuudra runs of this session";
                case "reinvite" -> "Invites the sender again after 5 s (leader only)";
                case "kickoffline" -> "Runs /party kickoffline (leader only)";
                default -> "A DM saying !invite gives a clickable invite line + ping";
            });
        }
        b.toggle("    !invite: Auto Confirm", () -> config.chatCommandsInviteAutoConfirm, v -> config.chatCommandsInviteAutoConfirm = v).fresh()
                .desc("Invites at once instead of the clickable line");
        b.toggle("  Downtime Reasons", () -> config.chatCommandsDtReasons, v -> config.chatCommandsDtReasons = v).fresh()
                .desc("!dt <reason> announces the downtime at the end of a run");
        b.toggle("Show PBs on Party Finder Join", () -> config.pbOnJoin, v -> config.pbOnJoin = v)
                .desc("Joiner's dungeon PBs in chat on party finder join");
        b.toggle("  Full Stats Card (hover details)", () -> config.pbOnJoinCard, v -> config.pbOnJoinCard = v);
        b.toggle("  Class + Gear Hover (one-liner)", () -> config.pbOnJoinExtra, v -> config.pbOnJoinExtra = v).fresh()
                .desc("Adds class, level and a [Gear] hover to the line");
        b.toggle("  Clickable [Kick] [PV] Buttons", () -> config.pbOnJoinButtons, v -> config.pbOnJoinButtons = v).fresh()
                .desc("[✖] kick and [PV] buttons on the join line");
        b.toggle("  Chat Names Open /pv", () -> config.chatNamesOpenPv, v -> config.chatNamesOpenPv = v).fresh()
                .desc("Clicking a name in chat opens our profile viewer");
        b.toggle("  Kuudra Joins: Kuudra Stats", () -> config.pbOnJoinKuudra, v -> config.pbOnJoinKuudra = v).fresh()
                .desc("Kuudra joins show T5 runs, MP and gear. /kuudra <name>");
        b.toggle("    Kuudra: Kick Line", () -> config.kuudraPfKickLine, v -> config.kuudraPfKickLine = v).fresh();
        b.toggle("    Kuudra: Join Sound", () -> config.kuudraPfSound, v -> config.kuudraPfSound = v).fresh();
        b.toggle("    Kuudra: Auto Kick", () -> config.kuudraPfAutoKick, v -> config.kuudraPfAutoKick = v).fresh()
                .desc("Kicks joiners below the requirements below").cheat();
        b.toggle("      Tell Party Why", () -> config.kuudraPfInform, v -> config.kuudraPfInform = v).fresh();
        b.toggle("      Kick If API Off", () -> config.kuudraPfApiOffKick, v -> config.kuudraPfApiOffKick = v).fresh();
        b.slider("      Min Magical Power", 0f, 2000f, () -> (float) config.kuudraPfMinMp, v -> config.kuudraPfMinMp = Math.round(v / 50f) * 50, 0).fresh();
        b.slider("      Min T5 Runs", 0f, 5000f, () -> (float) config.kuudraPfMinT5, v -> config.kuudraPfMinT5 = Math.round(v / 10f) * 10, 0).fresh();
        b.toggle("      Require Golden Dragon", () -> config.kuudraPfReqGdrag, v -> config.kuudraPfReqGdrag = v).fresh();
        b.toggle("      Require Kuudra's Heart", () -> config.kuudraPfReqHeart, v -> config.kuudraPfReqHeart = v).fresh();
        b.toggle("      Require Habanero V Tux", () -> config.kuudraPfReqTux, v -> config.kuudraPfReqTux = v).fresh();
        b.toggle("      Kick Cache (rejoin = kick)", () -> config.kuudraPfKickCache, v -> config.kuudraPfKickCache = v).fresh();
        b.button("      Clear Kick Cache", com.teslamaps.features.KuudraPartyFinder::clearKickCache).fresh();
        b.toggle("  Auto .runs Reply", () -> config.kuudraRunsReply, v -> config.kuudraRunsReply = v).fresh()
                .desc("Answers .runs in party chat or DMs with their T5 runs");
        b.info("/cata <name> shows the card for anyone");
        b.toggle("  Party Check Commands", () -> config.partyCheckCommands, v -> config.partyCheckCommands = v).fresh()
                .desc("/pcheck party PBs, /gxp guild EXP, /ginfo guild data");
        b.info("Key: /tmap apikey <key> (developer.hypixel.net)");
        b.toggle("Party Duplicate Alert", () -> config.partyDuplicateAlert, v -> config.partyDuplicateAlert = v)
                .desc("Warns when two party members share a dungeon class");
        b.toggle("  Play Sound", () -> config.partyDuplicateSound, v -> config.partyDuplicateSound = v);
        b.toggle("  Announce to Party", () -> config.partyDuplicateMessage, v -> config.partyDuplicateMessage = v);
        b.toggle("  Check Before Start + Title", () -> config.partyDuplicatePreStart, v -> config.partyDuplicatePreStart = v);
        b.label("Auto Requeue");
        b.toggle("Auto Requeue (dungeon end)", () -> config.autoRequeue, v -> config.autoRequeue = v)
                .desc("Queues the next dungeon run when one ends");
        b.toggle("  Also After Kuudra", () -> config.requeueKuudra, v -> config.requeueKuudra = v).fresh()
                .desc("Requeues after Kuudra too; !dt cancels it");
        b.slider("  Kuudra: Pause If Run Under (s, 0 = off)", 0f, 180f,
                () -> (float) config.requeueKuudraFastStop, v -> config.requeueKuudraFastStop = Math.round(v)).fresh();
        b.toggle("Requeue on Party \"r\"", () -> config.requeueOnPartyR, v -> config.requeueOnPartyR = v)
                .desc("A party member typing r requeues");
        b.slider("Requeue Delay (s)", 0f, 30f,
                () -> (float) config.requeueDelaySeconds, v -> config.requeueDelaySeconds = Math.round(v))
                .desc("Wait before requeuing");
        b.slider("Minimum Party Size", 1f, 5f, () -> (float) config.requeueMinParty, v -> config.requeueMinParty = Math.round(v)).fresh()
                .desc("Only requeue with at least this many players (1 = off)");
    }
}
