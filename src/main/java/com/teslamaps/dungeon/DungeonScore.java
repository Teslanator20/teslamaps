package com.teslamaps.dungeon;

import com.teslamaps.TeslaMaps;
import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.utils.ScoreboardUtils;
import com.teslamaps.utils.TabListUtils;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class DungeonScore {
    private static final Pattern CLEARED_PATTERN = Pattern.compile("Cleared: (?<cleared>\\d+)%.*");
    private static final Pattern FLOOR_PATTERN = Pattern.compile(".*Cata.*ombs.*\\((?<floor>E|[FM]\\d+)\\)");
    private static final Pattern TIME_ELAPSED_PATTERN = Pattern.compile("Time Elapsed: (?:(\\d+)h)? ?(?:(\\d+)m)? ?(\\d+)s");

    private static final Pattern SECRETS_PATTERN = Pattern.compile("Secrets Found: (?<secper>\\d+\\.?\\d*)%");
    private static final Pattern PUZZLES_PATTERN = Pattern.compile("[^:\\[]+: \\[(?<state>[✔✖✦])](?: ?\\(\\w*\\))?");
    private static final Pattern PUZZLE_COUNT_PATTERN = Pattern.compile("Puzzles: \\((?<count>\\d+)\\)");
    private static final Pattern CRYPTS_PATTERN = Pattern.compile("Crypts: (?<crypts>\\d+)");
    private static final Pattern COMPLETED_ROOMS_PATTERN = Pattern.compile("Completed Rooms: (?<rooms>\\d+)");

    private static final Pattern DEATHS_PATTERN = Pattern.compile("\u2620 (?<whodied>\\S+) .*");
    // mod announces: Odin "Mimic Killed!", SkyHanni "Mimic dead!", ours "Mimic Dead!", Skytils marker
    public static final Pattern MIMIC_PATTERN =
            Pattern.compile("(?i).*\\bmimic (?:is )?(?:dead|died|killed|slain|done)[.!]?\\s*$|.*\\$SKYTILS-DUNGEON-SCORE-MIMIC\\$$");
    // matches other mods' party announces (Odin "Prince Killed!", Devonian "Prince dead!", ours "Prince Dead!")
    private static final Pattern PRINCE_PATTERN = Pattern.compile("(?i).*\\bprince (?:is )?(?:dead|died|killed|slain)[.!]?\\s*$");
    private static final String PRINCE_KILL_MESSAGE = "A Prince falls."; // "+1 Bonus Score" tail varies, match the prefix
    private static final Pattern BAT_PATTERN = Pattern.compile("(?i).*\\bbat (?:is )?(?:dead|died|killed|slain)[.!]?\\s*$");
    private static final String BAT_KILL_MESSAGE = "A Bat has been slain.";

    private static final Pattern MIMIC_FLOORS_PATTERN = Pattern.compile("[FM][67]");

    private static FloorRequirement floorRequirement = FloorRequirement.NONE;
    private static String currentFloor = "";
    private static boolean isCurrentFloorEntrance = false;
    private static boolean floorHasMimics = false;
    private static boolean princeKilled = false;
    private static boolean princeDeadMessageSent = false;
    private static final java.util.Set<String> batKillers = new java.util.HashSet<>();
    private static final Pattern PARTY_PATTERN = Pattern.compile("^Party > (?:\\[[^\\]]+] )*(\\w{1,16}): (.+)$");
    private static long bloodPassAt = 0L;
    private static int lastElapsedSec = -1;
    private static long lastElapsedSeenMs = 0L;
    private static boolean cryptReminderSent = false;
    private static long cryptReminderAt = 0L;
    public static final String CRYPT_TRIGGER_BLOOD = "Blood Door +30s";
    public static final String CRYPT_TRIGGER_RUN_START = "Run Start";
    private static boolean dungeonStarted = false;
    private static boolean bloodRoomCompleted = false;
    private static boolean sent270 = false;
    private static boolean sent300 = false;
    private static long reached300Ms = 0L, reached300Tick = 0L;
    private static long startingTime = 0L;
    private static int puzzleCount = 0;
    private static int deathCount = 0;
    private static int tabDeaths = -1;
    private static int score = 0;
    private static int lastSkill = 0, lastExplore = 0, lastTime = 0, lastBonus = 0;
    private static Boolean firstDeathHasSpirit = null;

    private static int tabCrypts = 0;
    private static int totalRoomsGuess = 0;
    private static int tabCompletedRooms = 0;
    private static int tabPuzzlesDone = 0;
    private static boolean blazeDoneChat = false;
    private static double tabSecretsPct = 0;

    private static boolean floorDetectionPending = false;
    private static long floorDetectionTime = 0L;

    private static long lastScoreCalcTime = 0L; // recompute the score at most every 500ms (called per render frame)

    public static void reset() {
        floorRequirement = FloorRequirement.NONE;
        currentFloor = "";
        isCurrentFloorEntrance = false;
        floorHasMimics = false;
        MimicDetector.resetKilled();
        princeKilled = false;
        princeDeadMessageSent = false;
        batKillers.clear();
        bloodPassAt = 0L;
        lastElapsedSec = -1;
        lastElapsedSeenMs = 0L;
        cryptReminderSent = false;
        cryptReminderAt = 0L;
        dungeonStarted = false;
        bloodRoomCompleted = false;
        sent270 = false;
        sent300 = false;
        reached300Ms = reached300Tick = 0L;
        startingTime = 0L;
        puzzleCount = 0;
        deathCount = 0;
        tabDeaths = -1;
        score = 0;
        lastSkill = lastExplore = lastTime = lastBonus = 0;
        firstDeathHasSpirit = null;
        tabCrypts = 0;
        totalRoomsGuess = 0;
        tabCompletedRooms = 0;
        tabPuzzlesDone = 0;
        blazeDoneChat = false;
        tabSecretsPct = 0;
        floorDetectionPending = false;
        floorDetectionTime = 0L;
        lastScoreCalcTime = 0L;
    }

    public static void onDungeonStart() {
        reset();
        dungeonStarted = true;
        startingTime = System.currentTimeMillis();

        floorDetectionPending = true;
        floorDetectionTime = System.currentTimeMillis() + 3000;
    }

    private static int debugCounter = 0;

    public static int calculateScore() {
        if (!dungeonStarted) return 0;

        // throttle: this is called every render frame but the inputs change a few times/sec at most
        long nowMs = System.currentTimeMillis();
        if (lastScoreCalcTime != 0L && nowMs - lastScoreCalcTime < 500) return score;
        lastScoreCalcTime = nowMs;
        if (bloodPassAt != 0L && nowMs >= bloodPassAt) {
            bloodPassAt = 0L;
            bloodRoomCompleted = true;
        }

        readTab();

        if (floorDetectionPending && System.currentTimeMillis() >= floorDetectionTime) {
            floorDetectionPending = false;
            setCurrentFloor();
            try {
                floorRequirement = FloorRequirement.valueOf(currentFloor);
            } catch (IllegalArgumentException e) {
                floorRequirement = FloorRequirement.F1;
            }
            floorHasMimics = MIMIC_FLOORS_PATTERN.matcher(currentFloor).matches();
            if (currentFloor.equals("E")) isCurrentFloorEntrance = true;
        }

        tabDeaths = TabListUtils.getDeaths();
        int timeScore = calculateTimeScore();
        int exploreScore = calculateExploreScore();
        int skillScore = calculateSkillScore();
        int bonusScore = calculateBonusScore();
        lastSkill = skillScore;
        lastExplore = exploreScore;
        lastTime = timeScore;
        lastBonus = bonusScore;

        if (isCurrentFloorEntrance) {
            score = Math.round(timeScore * 0.7f) +
                    Math.round(exploreScore * 0.7f) +
                    Math.round(skillScore * 0.7f) +
                    Math.round(bonusScore * 0.7f);
        } else {
            score = timeScore + exploreScore + skillScore + bonusScore;
        }

        debugCounter++;

        if (!sent270 && !sent300 && score >= 270 && score < 300) {
            sent270 = true;
            sendScoreMessage(270);
        }
        if (reached300Ms == 0L && score >= 300) {
            reached300Ms = nowMs;
            reached300Tick = com.teslamaps.utils.ServerTickTimer.now();
        }
        if (!sent300 && score >= 300) {
            sent300 = true;
            sendScoreMessage(300);
        }

        return score;
    }

    private static void sendScoreMessage(int milestone) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        long elapsed = (System.currentTimeMillis() - startingTime) / 1000;
        int minutes = (int) (elapsed / 60);
        int seconds = (int) (elapsed % 60);
        String timeStr = String.format("%02d:%02d", minutes, seconds);

        TeslaMapsConfig config = TeslaMapsConfig.get();
        String custom = milestone == 300 ? config.score300Text : config.score270Text;
        String text = custom == null || custom.isBlank()
                ? milestone + " Score reached @ " + timeStr
                : custom.replace("{time}", timeStr).replace("{score}", String.valueOf(milestone));

        mc.player.sendSystemMessage(
            Component.literal("[")
                .append(Component.literal("TeslaMaps").withStyle(style -> style.withColor(0x55FF55)))
                .append(Component.literal("] "))
                .append(Component.literal(text.replace('&', '§')).withStyle(style -> style.withColor(0xFFFFFF)))
        );

        boolean title = milestone == 300 ? config.score300Title : config.score270Title;
        if (title) {
            String t = milestone == 300 ? config.score300TitleText : config.score270TitleText;
            if (t == null || t.isBlank()) t = milestone + " Score!";
            mc.gui.hud.setTimes(0, 40, 10);
            mc.gui.hud.setTitle(Component.literal(t.replace("{time}", timeStr).replace('&', '§')));
            mc.gui.hud.setSubtitle(Component.empty());
            if (config.scoreTitleSound)
                mc.player.playSound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_PLING.value(), 1.0f, milestone == 300 ? 2.0f : 1.5f);
        }

        boolean announce = (milestone == 300 && config.announce300) || (milestone == 270 && config.announce270);
        if (announce && mc.getConnection() != null) {
            com.teslamaps.features.ChatQueue.command("pc " + com.teslamaps.utils.StringUtil.strip(text.replace('&', '§')));
        }
    }

    private static int calculateSkillScore() {
        int totalRooms = getTotalRooms();
        int completedRoomScore = Math.clamp((totalRooms != 0 ? (int) (80.0 * (getCompletedRooms() + getExtraCompletedRooms()) / totalRooms) : 0), 0, 80);
        return 20 + Math.clamp(completedRoomScore - getPuzzlePenalty() - getDeathScorePenalty(), 0, 80);
    }

    private static int calculateExploreScore() {
        int totalRooms = getTotalRooms();
        int completedRoomScore = Math.clamp(totalRooms != 0 ? (int) (60.0 * (getCompletedRooms() + getExtraCompletedRooms()) / totalRooms) : 0, 0, 60);
        int secretsScore = Math.clamp((int) (40 * Math.min(floorRequirement.percentage, getSecretsPercentage()) / floorRequirement.percentage), 0, 40);
        return completedRoomScore + secretsScore;
    }

    private static int calculateTimeScore() {
        int score = 100;
        int timeSpent = elapsedSeconds();
        if (timeSpent < floorRequirement.timeLimit) return score;

        double timePastRequirement = ((double) (timeSpent - floorRequirement.timeLimit) / floorRequirement.timeLimit) * 100;
        if (timePastRequirement < 20) return score - (int) timePastRequirement / 2;
        if (timePastRequirement < 40) return score - (int) (10 + (timePastRequirement - 20) / 4);
        if (timePastRequirement < 50) return score - (int) (15 + (timePastRequirement - 40) / 5);
        if (timePastRequirement < 60) return score - (int) (17 + (timePastRequirement - 50) / 6);
        return Math.clamp(score - (int) (18 + (2.0 / 3.0) + (timePastRequirement - 60) / 7), 0, 100);
    }

    // sidebar "Time Elapsed", ticking on from the last seen value while the line is gone; wall clock before that
    private static int elapsedSeconds() {
        long now = System.currentTimeMillis();
        for (String line : ScoreboardUtils.getScoreboardLines()) {
            Matcher m = TIME_ELAPSED_PATTERN.matcher(ScoreboardUtils.cleanLine(line));
            if (!m.find()) continue;
            int h = m.group(1) == null ? 0 : Integer.parseInt(m.group(1));
            int min = m.group(2) == null ? 0 : Integer.parseInt(m.group(2));
            lastElapsedSec = h * 3600 + min * 60 + Integer.parseInt(m.group(3));
            lastElapsedSeenMs = now;
            return lastElapsedSec;
        }
        if (lastElapsedSec >= 0) return lastElapsedSec + (int) ((now - lastElapsedSeenMs) / 1000);
        return (int) ((now - startingTime) / 1000);
    }

    private static int calculateBonusScore() {
        int paulScore = paulBonus();
        int cryptsScore = Math.clamp(getCrypts(), 0, 5);
        int mimicScore = MimicDetector.isMimicKilled() ? 2 : 0;
        if (getSecretsPercentage() >= 100 && floorHasMimics) mimicScore = 2;
        int princeScore = princeKilled ? 1 : 0;
        return paulScore + cryptsScore + mimicScore + princeScore + batBonus();
    }

    // odin's estimate, fresh each time
    private static int getTotalRooms() {
        double clearPct = getClearPercentage();
        if (clearPct <= 0 || getCompletedRooms() <= 0) return totalRoomsGuess > 0 ? totalRoomsGuess : 36;
        totalRoomsGuess = (int) Math.floor(getCompletedRooms() / clearPct + 0.4);
        return totalRoomsGuess;
    }

    private static int paulBonus() {
        TeslaMapsConfig c = TeslaMapsConfig.get();
        return c.assumePaulMayor || (c.paulAutoDetect && com.teslamaps.api.ElectionApi.ezpz()) ? 10 : 0;
    }

    // scan every tab line: Hypixel moves the rows around, fixed indices break
    private static void readTab() {
        int crypts = 0, rooms = 0, done = 0, count = -1;
        double secrets = 0;
        for (String raw : com.teslamaps.utils.TabListUtils.getTabListLines()) {
            String line = com.teslamaps.utils.StringUtil.stripTrim(raw);
            if (line.length() < 8) continue;
            Matcher m;
            if ((m = CRYPTS_PATTERN.matcher(line)).matches()) crypts = Integer.parseInt(m.group("crypts"));
            else if ((m = SECRETS_PATTERN.matcher(line)).matches()) secrets = Double.parseDouble(m.group("secper"));
            else if ((m = COMPLETED_ROOMS_PATTERN.matcher(line)).matches()) rooms = Integer.parseInt(m.group("rooms"));
            else if ((m = PUZZLE_COUNT_PATTERN.matcher(line)).matches()) count = Integer.parseInt(m.group("count"));
            else if ((m = PUZZLES_PATTERN.matcher(line)).matches()
                    && (m.group("state").equals("✔") || (blazeDoneChat && line.startsWith("Higher Or Lower")))) done++;
        }
        tabCrypts = crypts;
        tabCompletedRooms = rooms;
        tabSecretsPct = secrets;
        tabPuzzlesDone = done;
        if (count >= 0) puzzleCount = count;
    }

    private static int getCompletedRooms() {
        return tabCompletedRooms;
    }

    private static int getExtraCompletedRooms() {
        if (!bloodRoomCompleted) {
            return isCurrentFloorEntrance ? 1 : 2;
        }
        if (!DungeonManager.isInBossArea() && !isCurrentFloorEntrance) {
            return 1;
        }
        return 0;
    }

    private static double getClearPercentage() {
        for (String line : ScoreboardUtils.getScoreboardLines()) {
            String clean = ScoreboardUtils.cleanLine(line);
            Matcher matcher = CLEARED_PATTERN.matcher(clean);
            if (matcher.matches()) {
                return Double.parseDouble(matcher.group("cleared")) / 100.0;
            }
        }
        return 0;
    }

    // Hypixel's "Team Deaths: n" when the tab shows it, else the chat count
    private static int getDeathScorePenalty() {
        int deaths = tabDeaths >= 0 ? tabDeaths : deathCount;
        if (deaths == 0) return 0;
        boolean spirit = firstDeathHasSpirit != null ? firstDeathHasSpirit : !TeslaMapsConfig.get().scoreAssumeNoSpirit;
        return deaths * 2 - (spirit ? 1 : 0);
    }

    private static int getPuzzlePenalty() {
        return Math.max(0, puzzleCount - tabPuzzlesDone) * 10;
    }

    private static double getSecretsPercentage() {
        return tabSecretsPct;
    }

    private static int getCrypts() {
        return tabCrypts;
    }

    private static void setCurrentFloor() {
        for (String line : ScoreboardUtils.getScoreboardLines()) {
            String clean = ScoreboardUtils.cleanLine(line);
            Matcher matcher = FLOOR_PATTERN.matcher(clean);
            if (matcher.matches()) {
                currentFloor = matcher.group("floor");
                return;
            }
        }
        currentFloor = "F1";
    }

    public static void onChatMessage(String message) {
        if (!dungeonStarted) return;
        String clean = com.teslamaps.utils.StringUtil.stripTrim(message);

        if (clean.equals("Starting in 1 second.")) {
            startingTime = System.currentTimeMillis();
            return;
        }

        if (clean.startsWith("\u2620")) {
            Matcher matcher = DEATHS_PATTERN.matcher(clean);
            if (matcher.matches()) {
                deathCount++;
                if (deathCount == 1 && TeslaMapsConfig.get().spiritPetCheck) checkSpiritPet(matcher.group("whodied"));
            }
        }

        if (clean.equals("[BOSS] The Watcher: You have proven yourself. You may pass.")) {
            bloodPassAt = System.currentTimeMillis() + 5500;

            if (TeslaMapsConfig.get().watcherKillAlert) {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player != null) {
                    mc.gui.hud.setTimes(0, 30, 5);
                    mc.gui.hud.setTitle(Component.literal("§c§lBLOOD DONE"));
                    mc.player.playSound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_PLING.value(), 1.0f, 2.0f);
                }
            }
        }

        TeslaMapsConfig cfg = TeslaMapsConfig.get();
        if (!cryptReminderSent && cfg.cryptReminder) {
            boolean runStart = CRYPT_TRIGGER_RUN_START.equals(cfg.cryptReminderTrigger);
            if (!runStart && clean.equals("The BLOOD DOOR has been opened!")) {
                cryptReminderSent = true;
                cryptReminderAt = System.currentTimeMillis() + 30_000L;
            } else if (runStart && clean.equals("[NPC] Mort: Good luck.")) {
                cryptReminderSent = true;
                cryptReminderAt = System.currentTimeMillis() + Math.round(cfg.cryptReminderDelay * 60_000f);
            }
        }

        String batKiller = null;
        if (clean.startsWith(BAT_KILL_MESSAGE)) {
            batKiller = Minecraft.getInstance().getUser().getName();
        } else if (BAT_PATTERN.matcher(clean).matches()) {
            Matcher pm = PARTY_PATTERN.matcher(clean);
            batKiller = pm.matches() ? pm.group(1) : batKillers.isEmpty() ? "#chat" : null;
        }
        if (batKiller != null && addBatKiller(batKiller)) {
            lastScoreCalcTime = 0L;
            if (clean.startsWith(BAT_KILL_MESSAGE))
                com.teslamaps.features.Announce.send(cfg.batKilledChannel, "Bat Killed!");
        }

        if (PRINCE_PATTERN.matcher(clean).matches() || clean.startsWith(PRINCE_KILL_MESSAGE)) {
            princeKilled = true;
            if (!princeDeadMessageSent && clean.startsWith(PRINCE_KILL_MESSAGE)
                    && TeslaMapsConfig.get().princeDeadMessage) {
                princeDeadMessageSent = true;
                Minecraft mc = Minecraft.getInstance();
                if (mc.player != null && mc.getConnection() != null) {
                    com.teslamaps.features.ChatQueue.command("pc Prince Dead!");
                }
            }
        }
    }

    // Skyblocker: only a legendary Spirit pet on the first death makes it -1 instead of -2
    private static void checkSpiritPet(String name) {
        Minecraft mc = Minecraft.getInstance();
        String who = name.equals("You") ? mc.getUser().getName() : name;
        long run = startingTime;
        com.teslamaps.api.HypixelApi.nameToUuid(who)
                .thenCompose(uuid -> uuid == null ? java.util.concurrent.CompletableFuture.completedFuture(null)
                        : com.teslamaps.api.HypixelApi.getProfiles(uuid))
                .thenAccept(resp -> {
                    Boolean spirit = hasSpiritPet(resp);
                    if (spirit == null) return;
                    mc.execute(() -> {
                        if (startingTime != run) return;
                        firstDeathHasSpirit = spirit;
                        lastScoreCalcTime = 0L;
                        TeslaMaps.debug("[Score] first death {} spirit pet: {}", who, spirit);
                    });
                })
                .exceptionally(e -> null);
    }

    private static Boolean hasSpiritPet(com.google.gson.JsonObject resp) {
        if (resp == null || !resp.has("profiles")) return null;
        com.google.gson.JsonObject member = null;
        for (var e : resp.getAsJsonObject("profiles").entrySet()) {
            com.google.gson.JsonObject p = e.getValue().getAsJsonObject();
            if (!p.has("data")) continue;
            if (member == null || (p.has("current") && p.get("current").getAsBoolean())) member = p.getAsJsonObject("data");
        }
        if (member == null || !member.has("pets_data")) return null;
        try {
            for (var pet : member.getAsJsonObject("pets_data").getAsJsonArray("pets")) {
                com.google.gson.JsonObject o = pet.getAsJsonObject();
                if ("SPIRIT".equals(o.get("type").getAsString()) && "LEGENDARY".equals(o.get("tier").getAsString())) return true;
            }
        } catch (Exception e) {
            return null;
        }
        return false;
    }

    public static void markPrinceKilledManually() {
        if (princeKilled || !DungeonManager.isInDungeon() || DungeonManager.isInBossArea()) return;
        princeKilled = true;
        lastScoreCalcTime = 0L;
        if (!princeDeadMessageSent && TeslaMapsConfig.get().princeDeadMessage) {
            princeDeadMessageSent = true;
            com.teslamaps.features.Announce.party("Prince Dead!");
        }
    }

    public static void markBatKilledManually() {
        if (!DungeonManager.isInDungeon() || DungeonManager.isInBossArea()) return;
        if (!addBatKiller(Minecraft.getInstance().getUser().getName())) return;
        lastScoreCalcTime = 0L;
        com.teslamaps.features.Announce.send(TeslaMapsConfig.get().batKilledChannel, "Bat Killed!");
    }

    public static void markBlazeDone() {
        blazeDoneChat = true;
        lastScoreCalcTime = 0L;
    }

    /** Percent of secrets for S+ assuming 5 crypts, mimic on F6/F7 and Paul if on. */
    public static double sPlusSecretPercent(DungeonFloor floor) {
        FloorRequirement req;
        try {
            req = FloorRequirement.valueOf(floor.name());
        } catch (IllegalArgumentException e) {
            return 100.0;
        }
        int bonus = 5 + (floor.getLevel() >= 6 ? 2 : 0) + paulBonus();
        return Math.min(100.0, Math.max(0, 40 - bonus) / 40.0 * req.percentage);
    }

    public static void onMimicKilled() {
        MimicDetector.markKilledSilently();
    }

    public static void setPrinceKilledFromSync() {
        princeKilled = true;
        lastScoreCalcTime = 0L;
    }

    public static void setBatKilledFromSync() {
        if (batKillers.isEmpty()) batKillers.add("#sync");
        lastScoreCalcTime = 0L;
    }

    private static int scoreTick;

    public static void register() {
        // alerts must fire with every score display off
        com.teslamaps.registry.Feature.of("DungeonScore")
                .when(() -> dungeonStarted && DungeonManager.isInDungeon())
                .tick(() -> { if (++scoreTick % 10 == 0) calculateScore(); });
        com.teslamaps.registry.Feature.of("CryptReminder")
                .when(() -> cryptReminderAt > 0L)
                .tick(() -> {
                    if (System.currentTimeMillis() < cryptReminderAt) return;
                    cryptReminderAt = 0L;
                    fireCryptReminder();
                });
    }

    private static void fireCryptReminder() {
        TeslaMapsConfig cfg = TeslaMapsConfig.get();
        if (!cfg.cryptReminder || !DungeonManager.isInDungeon()) return;
        if (!cfg.cryptReminderClasses.allowsLocal()) return;
        readTab();
        int crypts = getCrypts();
        if (crypts >= 5) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        mc.player.sendSystemMessage(Component.literal(
                "§c§l Crypts: " + crypts + "/5 §r§7— need 5 for the full +5 bonus score!"));
        mc.player.playSound(com.teslamaps.utils.SoundOptions.resolve(cfg.cryptReminderSound), 1.0f, 1.0f);
        if (cfg.cryptReminderTitle) {
            mc.gui.hud.setTimes(0, 40, 10);
            mc.gui.hud.setTitle(Component.literal("§c" + crypts + "/5 Crypts"));
        }
        com.teslamaps.features.Announce.send(cfg.cryptReminderChannel, crypts + "/5 crypts, need more!");
    }

    public static long reached300Ms() { return reached300Ms; }
    public static long reached300Tick() { return reached300Tick; }

    public static int getScore() {
        return score;
    }

    public static boolean isStarted() { return dungeonStarted; }
    public static int getSkillScore() { return lastSkill; }
    public static int getExploreScore() { return lastExplore; }
    public static int getTimeScore() { return lastTime; }
    public static int getBonusScore() { return lastBonus; }
    public static int getCryptCount() { return tabCrypts; }
    public static double getSecretsPercent() { return tabSecretsPct; }
    public static int getDeathCount() { return tabDeaths >= 0 ? tabDeaths : deathCount; }
    public static int getMissingPuzzles() { return Math.max(0, puzzleCount - tabPuzzlesDone); }
    public static long getStartingTime() { return startingTime; }

    public static String rank(int s) {
        if (s >= 300) return "S+";
        if (s >= 270) return "S";
        if (s >= 230) return "A";
        if (s >= 160) return "B";
        if (s >= 100) return "C";
        return "D";
    }

    public static String rankColor(String r) {
        return switch (r) {
            case "S+" -> "§6";
            case "S" -> "§e";
            case "A" -> "§5";
            case "B" -> "§a";
            case "C" -> "§9";
            default -> "§c";
        };
    }

    public static boolean floorHasMimics() {
        return floorHasMimics;
    }

    public static boolean isMimicKilled() {
        return MimicDetector.isMimicKilled();
    }

    public static boolean isPrinceKilled() {
        return princeKilled;
    }

    public static boolean isBatKilled() {
        return !batKillers.isEmpty();
    }

    // a named killer replaces the anonymous sync/chat guess so one bat is not counted twice
    private static boolean addBatKiller(String name) {
        if (!name.startsWith("#") && (batKillers.remove("#sync") | batKillers.remove("#chat"))) {
            batKillers.add(name);
            return true;
        }
        return batKillers.add(name);
    }

    // +1 per player who killed a bat, at most 5 (Devonian)
    private static int batBonus() {
        return Math.min(batKillers.size(), 5);
    }

    public static double getNeededSecretsPercentFor300(int cryptsFound) {
        if (!dungeonStarted) return 100.0;

        boolean max = TeslaMapsConfig.get().scoreSecretsMaxBonus;
        int cryptsBonus = max ? 5 : Math.clamp(cryptsFound, 0, 5);
        int mimicBonus = MimicDetector.isMimicKilled() || (max && floorHasMimics) ? 2 : 0;
        int princeBonus = princeKilled || (max && com.teslamaps.render.MapRenderer.runHasPrinceRoom()) ? 1 : 0;
        int paulBonus = paulBonus();
        int totalBonus = cryptsBonus + mimicBonus + princeBonus + paulBonus + batBonus();

        // A death costs skill points, and secrets are the only lever left to make them
        // back up, so the penalty has to be added on top of the secrets budget.
        int secretsScoreNeeded = Math.max(0, 40 - totalBonus + getDeathScorePenalty());

        if (secretsScoreNeeded <= 0) return 0.0;

        double neededPercent = (secretsScoreNeeded / 40.0) * floorRequirement.percentage;

        return Math.min(100.0, neededPercent);
    }

    private static long scanCheckAt = 0L;
    private static boolean scanDone = false;
    private static Object scanLevel;

    /** legitcatmod calculateTotalSecrets: room scan once every room is known, else found / tab %. */
    public static int totalSecrets(int scanTotal, int found, double pct) {
        if (!TeslaMapsConfig.get().scoreSecretsTabTotal) return scanTotal;
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        if (mc.level != scanLevel) { scanLevel = mc.level; scanDone = false; scanCheckAt = 0L; }
        if (!scanDone && now - scanCheckAt > 1000 && mc.level != null && !com.teslamaps.features.LegitMode.isActive()) {
            scanCheckAt = now;
            scanDone = allRoomsKnown(mc);
        }
        if (scanDone || found <= 0 || pct <= 0) return scanTotal;
        return Math.max(scanTotal, (int) Math.floor(100.0 / pct * found + 0.5));
    }

    private static boolean allRoomsKnown(Minecraft mc) {
        for (int gx = 0; gx < com.teslamaps.scanner.ComponentGrid.GRID_SIZE; gx++) {
            for (int gz = 0; gz < com.teslamaps.scanner.ComponentGrid.GRID_SIZE; gz++) {
                int[] c = com.teslamaps.scanner.ComponentGrid.gridToWorld(gx, gz);
                if (!com.teslamaps.scanner.CoreHasher.isPositionLoaded(mc.level, c[0], c[1])) return false;
            }
        }
        if (DungeonManager.getGrid().getAllRooms().isEmpty()) return false;
        for (com.teslamaps.map.DungeonRoom room : DungeonManager.getGrid().getAllRooms()) if (!room.isIdentified()) return false;
        return true;
    }

    enum FloorRequirement {
        E(30, 1200),
        F1(30, 600),
        F2(40, 600),
        F3(50, 600),
        F4(60, 720),
        F5(70, 600),
        F6(85, 720),
        F7(100, 840),
        M1(100, 480),
        M2(100, 480),
        M3(100, 480),
        M4(100, 480),
        M5(100, 480),
        M6(100, 600),
        M7(100, 840),
        NONE(0, 0);

        final int percentage;
        final int timeLimit;

        FloorRequirement(int percentage, int timeLimit) {
            this.percentage = percentage;
            this.timeLimit = timeLimit;
        }
    }
}
