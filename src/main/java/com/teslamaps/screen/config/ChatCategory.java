package com.teslamaps.screen.config;

import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.render.gui.GuiSounds;
import com.teslamaps.render.gui.GuiStyle;
import com.teslamaps.screen.*;
import net.minecraft.client.Minecraft;

public final class ChatCategory {

    private ChatCategory() {}

    private static final String[] MORE = {"chatFilterBossAll", "chatFilterLobby", "chatFilterFriendJoin", "chatFilterWarpMore", "chatFilterBzAhMinis", "chatFilterSlayerSpam", "chatFilterUselessWarnings", "chatFilterUselessNotifications", "chatFilterFireSale", "chatFilterHoppity", "chatFilterChocolateFactory", "chatFilterSacrifice", "chatFilterNoPests", "chatFilterTeleportPads", "chatFilterRewardBundles", "chatFilterWinterGift", "chatFilterAnita", "chatFilterRareRewards", "chatFilterSoloClass", "chatFilterFairy", "chatFilterBlocksInWay", "chatFilterThornSpirits", "chatFilterPetLevelUp", "chatFilterClaimReminders", "chatFilterAbilityUsed", "chatFilterLoadout", "chatFilterDamageTaken", "chatFilterRareDrop", "chatFilterCharm", "chatFilterMort", "chatFilterKeyHint"};

    private static void groupAction(ConfigBuilder b, TeslaMapsConfig config, String group, String label) {
        b.dropdown(label, com.teslamaps.features.ChatFilter.GROUP_ACTIONS,
                () -> config.chatFilterGroupActions.getOrDefault(group, "Default"),
                v -> { if (v.equals("Default")) config.chatFilterGroupActions.remove(group); else config.chatFilterGroupActions.put(group, v); });
    }

    private static void toggleAll(TeslaMapsConfig config, String[] fields) {
        try {
            int on = 0;
            for (String f : fields) if (TeslaMapsConfig.class.getField(f).getBoolean(config)) on++;
            boolean nv = on <= fields.length / 2;
            if (nv) config.chatFilterEnabled = true;
            for (String f : fields) TeslaMapsConfig.class.getField(f).setBoolean(config, nv);
        } catch (ReflectiveOperationException ignored) {}
        TeslaMapsConfig.save();
    }

    public static void build(ConfigBuilder b, TeslaMapsConfig config) {
        b.label("Chat QoL");
        b.toggle("Infinite Chat History", () -> config.infiniteChat, v -> config.infiniteChat = v).desc("Chat keeps more than the vanilla 100 lines");
        b.slider("  History Cap (lines)", 1024f, 32768f,
                () -> (float) config.chatHistoryLimit, v -> config.chatHistoryLimit = v.intValue());
        b.toggle("Keep History Across Restarts", () -> config.chatHistoryPersist, v -> config.chatHistoryPersist = v).desc("Chat survives closing the game");
        b.info("Saves the chat on quit and restores it on the next launch");
        b.toggle("Chat Tabs (All/Guild/DM/Party)", () -> config.chatTabs, v -> config.chatTabs = v).desc("Tabs for All, Guild, DM and Party chat");
        b.info("Typing in a tab sends to that channel. Everything stays stored");
        String[] tabPositions = {"Above Chat", "Under Chat", "Right of Chat"};
        b.dropdown("  Tab Position",
                tabPositions,
                () -> tabPositions[Math.max(0, Math.min(2, config.chatTabPosition))],
                v -> {
                    for (int i = 0; i < tabPositions.length; i++) {
                        if (tabPositions[i].equals(v)) config.chatTabPosition = i;
                    }
                });
        com.teslamaps.features.chattabs.ChatTabs.channels(); // defines the order
        b.lineOrder("  Shown Tabs (drag to sort)", com.teslamaps.features.chattabs.ChatTabs.ORDER_ID).fresh()
                .desc("Drag to reorder, click to hide, applies on next chat open");
        b.toggle("Stack Duplicate Messages", () -> config.chatStacking, v -> config.chatStacking = v).desc("Repeated messages merge into one line with a count");
        b.slider("  Stack Window (min)", 1f, 30f,
                () -> (float) config.chatStackWindowMinutes, v -> config.chatStackWindowMinutes = Math.round(v));
        b.toggle("  Stack Divider Blocks (---/===/▬▬▬)", () -> config.chatStackBlocks, v -> config.chatStackBlocks = v);
        b.toggle("  Colors Must Match", () -> config.chatStackCompareColors, v -> config.chatStackCompareColors = v);
        b.toggle("  Ignore Numbers (Smart Collapse)", () -> config.chatStackNormalizeNumbers, v -> config.chatStackNormalizeNumbers = v).fresh()
                .desc("Lines that only differ in numbers stack too");
        b.toggle("Keep Scroll Position On Reopen", () -> config.chatKeepScroll, v -> config.chatKeepScroll = v).fresh()
                .desc("Reopening chat keeps your scroll position");
        b.toggle("Compact Channel Lines", () -> config.chatCompactChannels, v -> config.chatCompactChannels = v).fresh()
                .desc("Guild > [MVP+] Name [Member]: hi becomes G > Name: hi");
        b.toggle("  Party (P >)", () -> config.chatCompactParty, v -> config.chatCompactParty = v).fresh();
        b.toggle("  Guild / Officer (G > / O >)", () -> config.chatCompactGuild, v -> config.chatCompactGuild = v).fresh();
        b.toggle("  Public Chat", () -> config.chatCompactPublic, v -> config.chatCompactPublic = v).fresh();
        b.toggle("  Hide Hypixel Rank", () -> config.chatCompactHideRank, v -> config.chatCompactHideRank = v).fresh();
        b.toggle("  Hide Guild Rank", () -> config.chatCompactHideGuildRank, v -> config.chatCompactHideGuildRank = v).fresh();
        b.toggle("  Public: Hide SkyBlock Level", () -> config.chatCompactHideLevel, v -> config.chatCompactHideLevel = v).fresh();
        b.toggle("  Public: Hide Emblem", () -> config.chatCompactHideEmblem, v -> config.chatCompactHideEmblem = v).fresh();
        b.toggle("Remove Discord Link Warning", () -> config.chatStripDiscordWarning, v -> config.chatStripDiscordWarning = v).fresh()
                .desc("Cuts Hypixel's Discord link warning from messages");
        b.toggle("Right-Click Copy Chat", () -> config.chatCopyEnabled, v -> config.chatCopyEnabled = v).desc("Right-click a chat line to copy it");
        b.toggle("Chat Timestamps", () -> config.chatTimestamps, v -> config.chatTimestamps = v).fresh()
                .desc("[HH:mm] before every new chat line");
        b.dropdown("  Timestamp Format", com.teslamaps.features.ChatTimestamps.FORMATS,
                () -> config.chatTimestampFormat, v -> config.chatTimestampFormat = v).fresh();
        b.color("  Timestamp Color", () -> config.chatTimestampColor, v -> config.chatTimestampColor = v).fresh();
        b.keybind("Chat Peek Key (hold)", () -> config.chatPeekKey, v -> config.chatPeekKey = v).fresh()
                .desc("Hold to show the full chat without opening it");
        b.toggle("Current Chat Channel", () -> config.currentChatDisplay, v -> config.currentChatDisplay = v).fresh()
                .desc("Shows your active chat channel while chat is open");
        b.toggle("Chat Log Files", () -> config.chatLog, v -> config.chatLog = v).fresh()
                .desc("Saves chat to logs/teslamaps-chat, one file per day");
        b.slider("  Delete Logs After (days)", 1f, 60f,
                () -> (float) config.chatLogDays, v -> config.chatLogDays = Math.round(v)).fresh();
        b.toggle("  Filter Status & Reason", () -> config.chatLogFilterStatus, v -> config.chatLogFilterStatus = v).fresh()
                .desc("Tags log lines BLOCKED / MODIFIED / ALLOWED / OUTGOING");
        b.button("  Open Chat Log Folder", com.teslamaps.features.ChatLog::openFolder).fresh();
        b.toggle("Pet Rarity In Drop Lines", () -> config.rareDropPetRarity, v -> config.rareDropPetRarity = v).fresh()
                .desc("Pet rarity shown before the name in drop lines");
        b.toggle("Real Name For Enchanted Book Drops", () -> config.rareDropBookName, v -> config.rareDropBookName = v).fresh()
                .desc("Enchanted Book drops show the real enchant");
        b.slider("Hotkey Delay After Chat (ms)", 0f, 1000f,
                () -> (float) config.hotkeyChatDelay, v -> config.hotkeyChatDelay = Math.round(v)).desc("Wait after chat closes before hotkeys fire");
        b.toggle("  Hotkey Conditions", () -> config.hotkeyConditions, v -> config.hotkeyConditions = v).fresh()
                .desc("Per-hotkey conditions: item, GUI, sneaking, island");
        b.toggle("    Advanced Hotkey Rules", () -> config.hotkeyAdvanced, v -> config.hotkeyAdvanced = v).fresh()
                .desc("Per hotkey: NOT, key sequence, cooldown, delay");
        b.toggle("  Key Combos (hold 2 keys)", () -> config.hotkeyCombos, v -> config.hotkeyCombos = v).fresh()
                .desc("Hold a second key for a hotkey, e.g. G + H");
        b.toggle("  Hotkey Placeholders", () -> config.hotkeyPlaceholders, v -> config.hotkeyPlaceholders = v).fresh()
                .desc("{x} {island} {health} etc. work in hotkey texts");
        b.toggle("Gradient [TeslaMaps] Prefix", () -> config.chromaPrefix, v -> config.chromaPrefix = v).desc("Gradient colours on the [TeslaMaps] chat tag");
        b.toggle("  Clickable Prefix", () -> config.clickablePrefix, v -> config.clickablePrefix = v).fresh()
                .desc("Clicking the [TeslaMaps] tag of a mod message opens this config screen").tags("prefix", "click");
        b.color("Prefix Gradient Color A", () -> config.prefixFadeColorA, v -> config.prefixFadeColorA = v);
        b.color("Prefix Gradient Color B", () -> config.prefixFadeColorB, v -> config.prefixFadeColorB = v);
        b.dropdown("  Prefix Text", com.teslamaps.features.ChromaPrefix.STYLES,
                () -> config.chatPrefixStyle, v -> config.chatPrefixStyle = v).fresh()
                .desc("Long = [TeslaMaps], Short = [TM], Custom = your own text below").tags("prefix", "tag", "short");
        b.button("  Edit Custom Prefix", () -> Minecraft.getInstance().gui.setScreen(new com.teslamaps.screen.TextFieldsScreen(
                Minecraft.getInstance().gui.screen(), "Chat Prefix", "& or § for colors, e.g. &b[TM]",
                java.util.List.of(new com.teslamaps.screen.TextFieldsScreen.Field("Prefix",
                        () -> config.chatPrefixCustom, v -> config.chatPrefixCustom = v))))).fresh();
        b.label("Filter");
        b.toggle("Chat Filter", () -> config.chatFilterEnabled, v -> config.chatFilterEnabled = v).desc("Master switch for the chat filters below");
        b.dropdown("Filter Action", com.teslamaps.features.ChatFilter.ACTIONS,
                () -> config.chatFilterAction, v -> config.chatFilterAction = v).desc("What happens to a filtered line");
        b.info("Grey dims the line, Compact shortens it (full text on hover), Redirect moves it out of chat");
        String[] acts = com.teslamaps.features.ChatFilter.ACTIONS;
        Runnable[] setAll = new Runnable[acts.length];
        for (int i = 0; i < acts.length; i++) {
            String a = acts[i];
            setAll[i] = () -> { config.chatFilterAction = a; config.chatFilterGroupActions.clear(); TeslaMapsConfig.save(); };
        }
        b.buttonRow(new String[]{"All: Hide", "All: Grey", "All: Compact", "All: Compact+Grey", "All: Redirect"}, setAll);
        b.dropdown("  Redirect To", com.teslamaps.features.ChatSpamHud.TARGETS,
                () -> config.chatRedirectTarget, v -> config.chatRedirectTarget = v);
        b.slider("  Redirect Toast Seconds", 1f, 15f, () -> config.chatRedirectSeconds, v -> config.chatRedirectSeconds = v, 1);
        b.info("Redirect moves the line out of chat into a movable toast list (/tmap gui)");
        b.toggle("Never Hide Clickable Lines", () -> config.chatFilterKeepClickable, v -> config.chatFilterKeepClickable = v).desc("Lines with a click action are never filtered");
        b.toggle("  Mute Party Spam Pings", () -> config.mutePartySpam, v -> config.mutePartySpam = v).fresh()
                .desc("No party ping for lines like Bonzo Procced, /tmap partyspam");
        b.toggle("Compact Combat Lines", () -> config.chatCompactCombat, v -> { config.chatCompactCombat = v; if (v) config.chatFilterEnabled = true; }).fresh()
                .desc("Cooldown, mana and ability spam as one short line");
        b.toggle("  Damage & Heal Lines", () -> config.chatCompactDamage, v -> config.chatCompactDamage = v).fresh()
                .desc("Damage taken becomes -1.2k (source), healing +500❤");
        b.toggle("  Grey Other Players' Deaths", () -> config.chatCompactDeaths, v -> config.chatCompactDeaths = v).fresh()
                .desc("Your own death stays as it is");
        b.toggle("Compact Drop & Economy Lines", () -> config.chatCompactDrops, v -> { config.chatCompactDrops = v; if (v) config.chatFilterEnabled = true; }).fresh()
                .desc("XP, loot share, rewards, pets, fire sales as short lines");
        b.toggle("  Grey NPC Dialog", () -> config.chatCompactNpcGrey, v -> config.chatCompactNpcGrey = v).fresh();
        b.toggle("Compact Mining Lines", () -> config.chatCompactMining, v -> { config.chatCompactMining = v; if (v) config.chatFilterEnabled = true; }).fresh()
                .desc("Breaking Power and treasure chest lines hidden");
        b.dropdown("  Hollows Chest Rewards", com.teslamaps.features.mining.MiningChestSummary.MODES,
                () -> config.miningChestSummary, v -> config.miningChestSummary = v).fresh()
                .desc("Chest reward block as one line, grey or hidden")
                .tags("crystal hollows", "treasure", "chest", "loot");
        b.toggle("Compact Melody Party Messages", () -> config.melodyCompact, v -> { config.melodyCompact = v; if (v) config.chatFilterEnabled = true; }).fresh()
                .desc("In dungeons only the newest melody progress line per player stays");
        b.toggle("  Mute All Melody Messages", () -> config.melodyCompactMute, v -> config.melodyCompactMute = v).fresh();
        b.toggle("Compact Hoppity Finds", () -> config.hoppityCompact, v -> { config.hoppityCompact = v; if (v) config.chatFilterEnabled = true; }).fresh()
                .desc("Egg, rabbit and NEW/DUPLICATE lines as one line, originals on hover");
        b.toggle("  Show Rarity", () -> config.hoppityCompactRarity, v -> config.hoppityCompactRarity = v).fresh();
        b.toggle("  Show Duplicate Number", () -> config.hoppityCompactDupeNumber, v -> config.hoppityCompactDupeNumber = v).fresh()
                .desc("Needs Hoppity's Collection opened once");
        b.toggle("  Pink Chocolate During Time Tower", () -> config.hoppityCompactTimeTower, v -> config.hoppityCompactTimeTower = v).fresh();
        b.toggle("  Hitman Summary", () -> config.hoppityCompactHitman, v -> config.hoppityCompactHitman = v).fresh()
                .desc("Claim All at the Rabbit Hitman: one summary line above the threshold");
        b.slider("    Summary Above (finds)", 1f, 30f, () -> (float) config.hoppityCompactHitmanThreshold,
                v -> config.hoppityCompactHitmanThreshold = Math.round(v)).fresh();
        b.button("Toggle All Filters", () -> {
            int enabled = 0, total = 20;
            if (config.chatFilterEmpty) enabled++;
            if (config.chatFilterBonePlating) enabled++;
            if (config.chatFilterBlessings) enabled++;
            if (config.chatFilterEssence) enabled++;
            if (config.chatFilterKeys) enabled++;
            if (config.chatFilterDoors) enabled++;
            if (config.chatFilterWish) enabled++;
            if (config.chatFilterPickups) enabled++;
            if (config.chatFilterUltReady) enabled++;
            if (config.chatFilterAoeDamage) enabled++;
            if (config.chatFilterGuildXp) enabled++;
            if (config.chatFilterKillCombo) enabled++;
            if (config.chatFilterStash) enabled++;
            if (config.chatFilterServerMsgs) enabled++;
            if (config.chatFilterProfileInfo) enabled++;
            if (config.chatFilterPerkBuffs) enabled++;
            if (config.chatFilterSacks) enabled++;
            if (config.chatFilterGfs) enabled++;
            if (config.chatFilterWatchdog) enabled++;
            if (config.chatFilterMilestone) enabled++;
            boolean nv = enabled <= total / 2; // mostly off -> turn all on, else all off
            if (nv) config.chatFilterEnabled = true; // make sure the master switch is on when enabling all
            config.chatFilterBlessings = nv;
            config.chatFilterEssence = nv; config.chatFilterKeys = nv; config.chatFilterDoors = nv;
            config.chatFilterWish = nv; config.chatFilterPickups = nv;
            config.chatFilterUltReady = nv; config.chatFilterAoeDamage = nv; config.chatFilterGuildXp = nv;
            config.chatFilterKillCombo = nv; config.chatFilterStash = nv; config.chatFilterServerMsgs = nv;
            config.chatFilterProfileInfo = nv; config.chatFilterPerkBuffs = nv;
            config.chatFilterSacks = nv; config.chatFilterGfs = nv; config.chatFilterWatchdog = nv; config.chatFilterEmpty = nv; config.chatFilterBonePlating = nv;
            config.chatFilterMilestone = nv;
            TeslaMapsConfig.save();
        }).desc("Switches the main hide filters all on or all off");
        groupAction(b, config, com.teslamaps.features.ChatFilter.G_DUNGEON, "Dungeon Filter Action");
        b.toggle("Hide Empty Lines", () -> config.chatFilterEmpty, v -> config.chatFilterEmpty = v).desc("Hides blank chat lines");
        b.toggle("Hide Separator Lines (-----)", () -> config.chatFilterSeparators, v -> config.chatFilterSeparators = v).fresh()
                .desc("Hides Hypixel's divider lines around messages")
                .tags("divider", "separator", "line");
        b.toggle("Hide Blessing Messages", () -> config.chatFilterBlessings, v -> config.chatFilterBlessings = v).desc("Hides blessing pickup lines");
        b.toggle("Hide Essence Messages", () -> config.chatFilterEssence, v -> config.chatFilterEssence = v).desc("Hides essence pickup lines");
        b.toggle("Hide Key Pickups", () -> config.chatFilterKeys, v -> config.chatFilterKeys = v).desc("Hides wither and blood key pickup lines");
        b.toggle("Hide Door Opens", () -> config.chatFilterDoors, v -> config.chatFilterDoors = v).desc("Hides door opened lines");
        b.toggle("Hide Wish Heal Messages", () -> config.chatFilterWish, v -> config.chatFilterWish = v).desc("Hides Wish heal lines");
        b.toggle("Hide All \"picked up\"", () -> config.chatFilterPickups, v -> config.chatFilterPickups = v).desc("Hides every \"picked up\" line");
        b.toggle("Hide Dungeon Start Lines", () -> config.chatFilterDungeonPrepare, v -> config.chatFilterDungeonPrepare = v)
                .desc("Dungeons: countdown, ready up, potion, class stat lines");
        b.toggle("Hide Dungeon Ability Lines", () -> config.chatFilterDungeonAbility, v -> config.chatFilterDungeonAbility = v)
                .desc("Dungeons: heal, tether, orb and mana lines");
        b.toggle("Hide Puzzle Lines", () -> config.chatFilterDungeonPuzzle, v -> config.chatFilterDungeonPuzzle = v)
                .desc("Only in dungeons: PUZZLE SOLVED and Oruo lines");
        b.toggle("Hide Run End Lines", () -> config.chatFilterDungeonEnd, v -> config.chatFilterDungeonEnd = v)
                .desc("Only in dungeons: essence unlocked and Team Bonus XP lines");
        b.label("Combat / Misc");
        groupAction(b, config, com.teslamaps.features.ChatFilter.G_COMBAT, "  Combat Filter Action");
        b.toggle("Hide Ult Ready (DROP to activate)", () -> config.chatFilterUltReady, v -> config.chatFilterUltReady = v).desc("Hides the ultimate ready line");
        b.toggle("Hide AOE Damage Messages", () -> config.chatFilterAoeDamage, v -> config.chatFilterAoeDamage = v).desc("Hides AOE damage lines");
        b.toggle("Hide Guild XP (GEXP)", () -> config.chatFilterGuildXp, v -> config.chatFilterGuildXp = v).desc("Hides guild experience lines");
        b.toggle("Hide Kill Combo Lines", () -> config.chatFilterKillCombo, v -> config.chatFilterKillCombo = v).desc("Hides kill combo lines");
        b.toggle("Hide Ability Cooldown Message", () -> config.chatFilterAbilityCooldown, v -> config.chatFilterAbilityCooldown = v).fresh()
                .desc("\"This ability is on cooldown for Ns.\"").tags("cooldown", "hyperion", "ability");
        b.label("Spam / Info");
        groupAction(b, config, com.teslamaps.features.ChatFilter.G_SPAM, "  Spam Filter Action");
        b.dropdown("Stash Messages", new String[]{"Show", "Hide", "Compact"},
                () -> config.stashCompact ? "Compact" : config.chatFilterStash ? "Hide" : "Show",
                v -> { config.chatFilterStash = v.equals("Hide"); config.stashCompact = v.equals("Compact"); })
                .desc("Compact: one clickable line instead of the block").tags("stash", "compact");
        b.toggle("  Hide Repeated Counts", () -> config.stashHideDuplicates, v -> config.stashHideDuplicates = v);
        b.toggle("    Repeat Once Per World", () -> config.stashDuplicatesPerWorld, v -> config.stashDuplicatesPerWorld = v);
        b.toggle("  Hide \"Added To Stash\"", () -> config.stashHideAdded, v -> config.stashHideAdded = v);
        b.slider("  Hide Warnings Up To", 0f, 10000f, () -> (float) config.stashMinCount, v -> config.stashMinCount = Math.round(v));
        b.toggle("  Click Opens /viewstash", () -> config.stashUseViewStash, v -> config.stashUseViewStash = v);
        b.toggle("Hide Server Messages", () -> config.chatFilterServerMsgs, v -> config.chatFilterServerMsgs = v).desc("Hides Sending to server, Warping and Queuing lines");
        b.toggle("Hide Profile Info", () -> config.chatFilterProfileInfo, v -> config.chatFilterProfileInfo = v).desc("Hides the profile name and ID lines");
        b.toggle("Hide HOTF/HOTM Perks", () -> config.chatFilterPerkBuffs, v -> config.chatFilterPerkBuffs = v).desc("Hides buff changed lines of HOTF/HOTM perks");
        b.toggle("  Keep Sky Mall/Lottery On Its Island", () -> config.chatFilterPerkBuffsElsewhere, v -> config.chatFilterPerkBuffsElsewhere = v);
        b.toggle("  One Line Instead (☀ Sky Mall · buff)", () -> config.chatFilterPerkBuffsCompact, v -> config.chatFilterPerkBuffsCompact = v).fresh()
                .desc("Sky Mall, Lottery, Beekeeper buff as one short line");
        b.toggle("Hide Bone Plating", () -> config.chatFilterBonePlating, v -> config.chatFilterBonePlating = v).desc("Hides the bone plating damage lines");
        b.toggle("Hide Sacks", () -> config.chatFilterSacks, v -> config.chatFilterSacks = v)
                .desc("Hides the [Sacks] +N items lines");
        b.toggle("Hide GFS (Sacks to inventory)", () -> config.chatFilterGfs, v -> config.chatFilterGfs = v).desc("Hides the sacks-to-inventory lines");
        b.toggle("Hide Watchdog Announcements", () -> config.chatFilterWatchdog, v -> config.chatFilterWatchdog = v).desc("Hides Watchdog ban announcements");
        b.toggle("Hide Milestones", () -> config.chatFilterMilestone, v -> config.chatFilterMilestone = v).desc("Hides milestone so-far lines");
        b.dropdown("Autopet Messages", com.teslamaps.features.ChatFilter.AUTOPET_MODES,
                () -> config.chatAutopetMode, v -> config.chatAutopetMode = v).fresh()
                .desc("Hide the Autopet line or move it to action bar or toast");
        b.slider("  Autopet Toast Seconds", 1f, 10f, () -> config.chatAutopetToastSeconds, v -> config.chatAutopetToastSeconds = v, 1).fresh();
        b.label("Own Filters");
        b.dropdown("Own Filter Action", com.teslamaps.features.ChatFilter.ACTIONS,
                () -> config.chatUserFilterAction, v -> config.chatUserFilterAction = v).desc("What happens to lines matching your own filters");
        b.keybind("Filter Hovered Line Key", () -> config.chatFilterLineKey, v -> config.chatFilterLineKey = v).desc("Hides the chat line under the mouse");
        b.info("Press it over a line in open chat to hide that exact line");
        b.info("/tmap chatfilter <contains|equals|startswith|endswith|regex> <text>");
        b.info("/tmap chatfilter notify [regex] <text> = highlight + ping instead of hiding").fresh();
        b.color("  Notify Color", () -> config.chatNotifyColor, v -> config.chatNotifyColor = v).fresh();
        b.soundDropdown("  Notify Sound", com.teslamaps.utils.SoundOptions.keys(),
                () -> config.chatNotifySound, v -> config.chatNotifySound = v).fresh();
        b.slider("  Notify Volume", 0f, 4f, () -> config.chatNotifyVolume, v -> config.chatNotifyVolume = v, 2).fresh();
        b.toggle("  Notify: Ignore Own Messages", () -> config.chatNotifyIgnoreOwn, v -> config.chatNotifyIgnoreOwn = v).fresh();
        b.toggle("Own Filter Alerts", () -> config.chatUserAlerts, v -> config.chatUserAlerts = v).fresh()
                .desc("Own filters can fire a title, sound or flash");
        b.info("/tmap chatfilter title|sound|flash|show|system <n> ...").fresh();
        b.toggle("Highlight Own Name", () -> config.chatHighlightOwnName, v -> config.chatHighlightOwnName = v).fresh()
                .desc("Your name gets its own colour in chat");
        b.color("  Own Name Color", () -> config.chatOwnNameColor, v -> config.chatOwnNameColor = v).fresh();
        b.button("List Own Filters In Chat", () -> {
            var mc = Minecraft.getInstance();
            if (mc.player == null) return;
            mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§b[TeslaMaps] §f" + config.chatUserFilters.size() + " own chat filters"));
            for (int i = 0; i < config.chatUserFilters.size(); i++) {
                var f = config.chatUserFilters.get(i);
                mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§7" + (i + 1) + ". §e" + f.mode + (com.teslamaps.features.ChatNotify.isNotify(f) ? " §6[notify]" : "") + " §f" + f.text + com.teslamaps.features.ChatAlerts.describe(f)));
            }
        }).desc("Prints your own filters in chat");
        b.label("More Filters");
        b.button("Toggle All More Filters", () -> toggleAll(config, MORE)).desc("Switches all More Filters on or off");
        b.button("Clean Chat: Every Filter On", () -> {
            config.chatFilterEnabled = true;
            for (com.teslamaps.features.ChatFilter.Rule r : com.teslamaps.features.ChatFilter.RULES) {
                try {
                    TeslaMapsConfig.class.getField(r.id()).setBoolean(config, true);
                } catch (ReflectiveOperationException ignored) {}
            }
            TeslaMapsConfig.save();
        }).desc("Switches on every hide filter at once");
        groupAction(b, config, com.teslamaps.features.ChatFilter.G_MORE, "  More Filter Action");
        b.toggle("Hide All [BOSS] Lines", () -> config.chatFilterBossAll, v -> config.chatFilterBossAll = v)
                .desc("Hides every [BOSS] line and the M7 crystal lines");
        b.toggle("Hide Lobby Messages", () -> config.chatFilterLobby, v -> config.chatFilterLobby = v).desc("Hides lobby join and Mystery Box lines");
        b.dropdown("Friend/Guild Join & Leave", new String[]{"Show", "Hide", "Compact"},
                () -> config.chatFilterFriendJoin ? "Hide" : config.compactJoinLeave ? "Compact" : "Show",
                v -> { config.chatFilterFriendJoin = v.equals("Hide"); config.compactJoinLeave = v.equals("Compact"); })
                .desc("Compact: \"F >> Name\" / \"F << Name\" instead of full lines")
                .tags("friend", "guild", "join", "compact");
        b.toggle("Hide More Warp/Visit Messages", () -> config.chatFilterWarpMore, v -> config.chatFilterWarpMore = v).desc("Hides warp and visit progress lines");
        b.toggle("Hide Bazaar/AH Progress Lines", () -> config.chatFilterBzAhMinis, v -> config.chatFilterBzAhMinis = v).desc("Hides bazaar and auction progress lines");
        b.dropdown("Slayer Quest Chat", new String[]{"Show", "Hide", "Compact"},
                () -> config.compactSlayerChat ? "Compact" : config.chatFilterSlayerSpam ? "Hide" : "Show",
                v -> { config.chatFilterSlayerSpam = v.equals("Hide"); config.compactSlayerChat = v.equals("Compact"); })
                .desc("Hide or compact the quest start / complete lines")
                .tags("slayer", "quest", "compact");
        b.toggle("Hide Hellion Shield Lines", () -> config.chatFilterHellion, v -> config.chatFilterHellion = v).fresh()
                .desc("Hides Hellion Shield and attunement hint lines");
        b.toggle("Hide Useless Warnings", () -> config.chatFilterUselessWarnings, v -> config.chatFilterUselessWarnings = v).desc("Hides too-fast, in-combat and salvage warnings");
        b.toggle("Hide Useless Notifications", () -> config.chatFilterUselessNotifications, v -> config.chatFilterUselessNotifications = v).desc("Hides tip, Mining Speed Boost and 0-coin interest lines");
        b.toggle("Hide Fire Sales", () -> config.chatFilterFireSale, v -> config.chatFilterFireSale = v).desc("Hides fire sale announcements");
        b.toggle("Hide Hoppity Egg Spawns", () -> config.chatFilterHoppity, v -> config.chatFilterHoppity = v).desc("Hides Hoppity's Hunt egg spawn lines");
        b.toggle("Hide Chocolate Factory Upgrades", () -> config.chatFilterChocolateFactory, v -> config.chatFilterChocolateFactory = v).desc("Hides chocolate factory upgrade lines");
        b.toggle("Hide Others' Sacrifices", () -> config.chatFilterSacrifice, v -> config.chatFilterSacrifice = v).desc("Hides other players' dragon sacrifice lines");
        b.toggle("Hide \"No Pests\" Line", () -> config.chatFilterNoPests, v -> config.chatFilterNoPests = v).desc("Hides the \"not any Pests\" line");
        b.toggle("Hide Teleport Pad Messages", () -> config.chatFilterTeleportPads, v -> config.chatFilterTeleportPads = v).desc("Hides teleport pad warp lines");
        b.toggle("Hide Reward Reminders", () -> config.chatFilterRewardBundles, v -> config.chatFilterRewardBundles = v).desc("Hides unclaimed reward reminders");
        b.toggle("Hide Gift Rewards", () -> config.chatFilterWinterGift, v -> config.chatFilterWinterGift = v)
                .desc("Gift reward lines. Gift error lines: Events > Hide Gift Error Messages");
        b.toggle("Hide Anita Fortune (outside Garden)", () -> config.chatFilterAnita, v -> config.chatFilterAnita = v).desc("Hides Anita fortune lines outside the Garden");
        b.toggle("Hide Dungeon Rare Rewards (others)", () -> config.chatFilterRareRewards, v -> config.chatFilterRareRewards = v).desc("Hides other players' RARE REWARD chest lines");
        b.toggle("Hide Solo Class Messages", () -> config.chatFilterSoloClass, v -> config.chatFilterSoloClass = v).desc("Dungeons: hides solo class stat lines");
        b.toggle("Hide Fairy Messages", () -> config.chatFilterFairy, v -> config.chatFilterFairy = v).desc("Dungeons: hides the fairy's kill lines");
        b.toggle("Hide \"Blocks in the way\"", () -> config.chatFilterBlocksInWay, v -> config.chatFilterBlocksInWay = v).fresh()
                .desc("Hides blocks-in-the-way and other can't-do lines");
        b.toggle("Hide F4 Spirit Lines", () -> config.chatFilterThornSpirits, v -> config.chatFilterThornSpirits = v).fresh()
                .desc("Hides Spirit Bear, Spirit Bow and [CROWD] lines");
        b.toggle("Hide Pet Level Ups", () -> config.chatFilterPetLevelUp, v -> config.chatFilterPetLevelUp = v).fresh()
                .desc("Hides pet level-up lines, the pet HUD shows them");
        b.toggle("Hide Claim Reminders", () -> config.chatFilterClaimReminders, v -> config.chatFilterClaimReminders = v).fresh()
                .desc("Hides event reward and accessory claim reminders");
        b.toggle("Hide Ability Used / Available", () -> config.chatFilterAbilityUsed, v -> config.chatFilterAbilityUsed = v).fresh()
                .desc("Hides ability used / now available lines");
        b.toggle("Hide Loadout Equipped", () -> config.chatFilterLoadout, v -> config.chatFilterLoadout = v).fresh()
                .desc("\"You equipped Loadout N!\"");
        b.toggle("Hide Damage Taken", () -> config.chatFilterDamageTaken, v -> config.chatFilterDamageTaken = v).fresh()
                .desc("Hides \"hit you for N damage\" style lines");
        b.toggle("Hide Rare Drops", () -> config.chatFilterRareDrop, v -> config.chatFilterRareDrop = v).fresh()
                .desc("\"RARE DROP!\" and \"VERY RARE DROP!\" lines. Crazy rare and better stay");
        b.toggle("Hide Charm Shards", () -> config.chatFilterCharm, v -> config.chatFilterCharm = v).fresh()
                .desc("\"CHARM! You charmed the X and received N X Shards!\"");
        b.toggle("Hide Mort", () -> config.chatFilterMort, v -> config.chatFilterMort = v).fresh()
                .desc("Every \"[NPC] Mort:\" line at the dungeon start");
        b.toggle("Hide Key / Door Messages", () -> config.chatFilterKeyHint, v -> config.chatFilterKeyHint = v).fresh()
                .desc("Hides wither door, key and blood door hint lines");
        b.label("Command Suggestions");
        b.toggle("Suggest /warp and /call Targets", () -> config.commandSuggestions, v -> config.commandSuggestions = v).desc("Tab-completes /warp and /call targets");
        b.toggle("  Suggest Players (/msg, /visit, ...)", () -> config.commandSuggestionsPlayers, v -> config.commandSuggestionsPlayers = v);
        b.toggle("    Only Best Friends", () -> config.tabCompleteBestFriends, v -> config.tabCompleteBestFriends = v).fresh()
                .desc("Only best friends, run /f list once to learn them");
        b.toggle("    /trade: Only Island Players", () -> config.tabCompleteTradeIsland, v -> config.tabCompleteTradeIsland = v).fresh();
        b.toggle("  Suggest /show Slots", () -> config.tabCompleteShowSlots, v -> config.tabCompleteShowSlots = v).fresh()
                .desc("/show, /showitem, /showoff suggest item, helmet, ..., pet");
        b.toggle("  More Command Suggestions", () -> config.commandSuggestionsExtra, v -> config.commandSuggestionsExtra = v).fresh()
                .desc("/joininstance, /joindungeon, /viewstash, /ahs, /bz and more")
                .tags("tab", "autocomplete", "joininstance", "bazaar", "warp");
        b.info("Run /g list and /f list once to fill the name list");
        b.info("Player suggestions need a rejoin, and can clash with Hypixel's own commands");
        b.info("Hypixel sends no suggestions for these two");
    }
}
