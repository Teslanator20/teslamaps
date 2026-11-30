package com.teslamaps.safari;

import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.utils.LoudSound;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

// One Safari run at a time, rebuilt purely from chat. Loot share counts for the dex (the shard and
// the milestone progress are shared), but not as a personal catch.
public class SafariTracker {

    static final Pattern COLORS = Pattern.compile("(?i)§[0-9A-FK-OR]");

    static final Pattern CAUGHT = Pattern.compile(
            "^CAPTURE! You caught (?:a|an|the) (?:SPARKLING )?(.+?) and (?:gained|received) .+$");
    static final Pattern FOUND = Pattern.compile(
            "^CAPTURE! You found (?:the )?(.+?), and as a reward (?:he|she|they|it) gave you .+$");
    static final Pattern LOOT_SHARE = Pattern.compile(
            "^LOOT SHARE! You received .+ from (\\S+) (?:catching (?:a|an)|finding the) (?:SPARKLING )?(.+)!$");
    private static final Pattern SPARKLING = Pattern.compile("^SPARKLING! (\\S+) caught a SPARKLING (.+)!$");
    static final Pattern THREW = Pattern.compile("^You threw a Critter Capsule at the (.+)!$");
    static final Pattern ESCAPED = Pattern.compile("^The (.+) escaped your Critter Capsule!$");
    static final Pattern DODGED = Pattern.compile("^The (.+) dodged your critter capsule and started running away!$");
    static final Pattern HOTSPOT = Pattern.compile("^HOTSPOT! Your Hunting Hotspot is the (\\w+) Biome!$");
    static final Pattern FLOOR_DROP = Pattern.compile("^FLOOR DROP! You found (.+) on the ground!$");
    private static final Pattern HEAD_START = Pattern.compile("^HEAD START! You started with (?:a|an) (.+)!$");
    private static final Pattern GEM_PLACED = Pattern.compile("^You placed the (\\w+) Gem on its podium!$");
    private static final Pattern CAPTURED = Pattern.compile("Captured Mobs:?\\s*(\\d+)");

    private static final Set<String> caughtSelf = new HashSet<>();
    private static final Set<String> caughtAny = new HashSet<>();
    private static final Set<String> gotAway = new HashSet<>();
    private static final Map<SafariData.Biome, Integer> perBiome = new EnumMap<>(SafariData.Biome.class);
    private static final Map<String, Integer> partyCatches = new HashMap<>();
    private static final Map<String, Integer> attempts = new HashMap<>();
    private static final Map<String, Integer> failures = new HashMap<>();
    private static final Map<String, Integer> ownCatches = new HashMap<>();
    private static final Map<String, Integer> shards = new HashMap<>();
    private static Map<String, Integer> lastShards = Map.of();
    private static int moundsBroken = 0;
    private static int rockmites = 0;
    static final Pattern SHARD_AMOUNT = Pattern.compile("(\\d[\\d,]*)x\\s+\\S");
    private static final Map<String, Set<String>> catchers = new HashMap<>();
    private static Map<String, Integer> nearby = Map.of();
    private static int moundsInSight = 0;
    private static int scanTicks = 0;
    private static int panelTicks = 0;
    private static List<String> cachedLines = List.of();
    private static SafariPanel missingPanel = null;
    private static SafariPanel progressPanel = null;
    private static RunView lastRun = null;

    private static long runStart = 0;
    private static int capsules = 0;
    private static int escapes = 0;
    private static int floorDrops = 0;
    private static int bells = 0;
    private static int incense = 0;
    private static final Set<String> gems = new LinkedHashSet<>();
    private static SafariData.Biome hotspot = null;
    private static String headStart = null;
    private static boolean wumpaAwake = false;
    private static boolean wumpaSpawned = false;
    private static final net.minecraft.core.BlockPos WUMPA_REENTER = new net.minecraft.core.BlockPos(-95, 84, -65);

    /** Filled box on the hole back into the Wumpa arena while it is up. */
    public static void renderReenter(com.mojang.blaze3d.vertex.PoseStack pose, Vec3 cam) {
        if (!wumpaSpawned || !SafariData.inSafari()) return;
        com.teslamaps.render.ESPRenderer.drawFilledBox(pose, new AABB(WUMPA_REENTER), 0x8055FFFF, cam, true);
        com.teslamaps.features.waypoints.WaypointSet.drawLabel(pose, cam, "§fRe-enter",
                new Vec3(WUMPA_REENTER.getX() + 0.5, WUMPA_REENTER.getY() + 1.5, WUMPA_REENTER.getZ() + 0.5), 1.0f);
    }
    private static boolean gemsDone = false;

    // one alert per run per subject
    private static final Set<String> alerted = new HashSet<>();
    private static final Set<java.util.UUID> sparklingSeen = new HashSet<>();

    private static boolean wasInSafari = false;
    private static int boardZeroTicks = 0;

    // "not full" warning: one check per run, right after entry (run starts within ~1s)
    private static final int FULL_CHECK_DELAY = 20; // 1s
    private static int fullCheckTicks = 0;
    private static boolean fullChecked = false;
    private static boolean fullAlerted = false;
    private static long warnUntil = 0L;
    private static int warnCount = 0;

    /** Run-relative completion times, so the HUD and the announce agree on one number. */
    private static final Map<SafariData.Biome, Long> biomeDoneAt = new EnumMap<>(SafariData.Biome.class);
    /** Everything but the biome's rare critter - that one only spawns every few runs. */
    private static final Map<SafariData.Biome, Long> biomeAlmostAt = new EnumMap<>(SafariData.Biome.class);
    private static final Map<SafariData.Biome, String> RARE_EXCEPT = Map.of(
            SafariData.Biome.FOREST, "Macaw",
            SafariData.Biome.CAVERN, "Snoozle");
    private static long dexDoneAt = 0L;

    private static long lastHideyhoAnswer = 0L;
    private static ClickEvent pendingHideyho;
    private static long pendingHideyhoAt;
    private static final java.util.Random RANDOM = new java.util.Random();

    public static boolean isActive() {
        return runStart != 0 && SafariData.inSafari();
    }

    public static boolean hasCaught(SafariData.Critter c) {
        return caughtAny.contains(c.name());
    }

    private static boolean quotas() {
        return TeslaMapsConfig.get().safariQuotas;
    }

    /** Caught, and with quotas on every spawn of a quota critter taken. */
    private static boolean done(SafariData.Critter c) {
        if (!caughtAny.contains(c.name())) return false;
        if (!quotas()) return true;
        int q = SafariData.quota(c);
        return q <= 1 || partyCatches.getOrDefault(c.name(), 0) >= q;
    }

    private static int doneIn(SafariData.Biome b) {
        if (!quotas()) return perBiome.getOrDefault(b, 0);
        int n = 0;
        for (SafariData.Critter c : SafariData.ALL) if (c.biome() == b && done(c)) n++;
        return n;
    }

    private static int doneIn(RunView v, SafariData.Biome b) {
        if (!quotas()) return v.inBiome(b);
        int n = 0;
        for (SafariData.Critter c : SafariData.ALL) if (c.biome() == b && v.complete(c)) n++;
        return n;
    }

    // Runs are bounded by leaving, never by chat: the reward summary of the old run usually lands
    // AFTER the entry message of the new one, so it must not touch a run that is already going.
    private static int snoozleTicks = 0;

    public static void tick() {
        boolean in = SafariData.inSafari();
        if (wasInSafari && !in) {
            finishRun();
            clearRun();
        }
        if (in) {
            ensureRun();
            checkBoardReset();
            checkFull();
            RecatchSpots.tick();
            SafariWalls.tick(Minecraft.getInstance());
            if (++snoozleTicks >= 20) { snoozleTicks = 0; checkSnoozle(); }
        }
        checkSparkling(in);
        wasInSafari = in;
        panels(in);
    }

    /** Everything the HUDs and the run screen read, copied so a finished run can still be shown. */
    public record RunView(long elapsedMs, boolean live, Set<String> caughtAny, Set<String> caughtSelf,
                          Set<String> gotAway, Map<SafariData.Biome, Integer> perBiome,
                          Map<String, Integer> partyCatches, Map<String, Integer> attempts,
                          Map<String, Set<String>> catchers, int capsules, int escapes, int floorDrops,
                          SafariData.Biome hotspot, String self, Map<String, Integer> failures) {

        public int dex() { return caughtAny.size(); }
        public int own() { return caughtSelf.size(); }
        public int inBiome(SafariData.Biome b) { return perBiome.getOrDefault(b, 0); }
        public int catches(SafariData.Critter c) { return partyCatches.getOrDefault(c.name(), 0); }
        public int attempts(SafariData.Critter c) { return attempts.getOrDefault(c.name(), 0); }
        public int failures(SafariData.Critter c) { return failures.getOrDefault(c.name(), 0); }

        /** Done with it: caught, and for a quota critter every spawn taken. */
        public boolean complete(SafariData.Critter c) {
            if (!caughtAny.contains(c.name())) return false;
            int q = SafariData.quota(c);
            return q <= 1 || catches(c) >= q;
        }

        /** Unique critters per player and biome, busiest first is up to the caller. */
        public Map<String, Map<SafariData.Biome, Integer>> perPlayer() {
            Map<String, Map<SafariData.Biome, Integer>> out = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            for (Map.Entry<String, Set<String>> e : catchers.entrySet()) {
                SafariData.Critter c = SafariData.byName(e.getKey());
                if (c == null) continue;
                for (String who : e.getValue()) {
                    out.computeIfAbsent(who, k -> new EnumMap<>(SafariData.Biome.class)).merge(c.biome(), 1, Integer::sum);
                }
            }
            return out;
        }
    }

    private static String selfName() {
        return Minecraft.getInstance().getUser().getName();
    }

    private static RunView currentView() {
        Map<String, Set<String>> who = new HashMap<>();
        for (Map.Entry<String, Set<String>> e : catchers.entrySet()) who.put(e.getKey(), new LinkedHashSet<>(e.getValue()));
        return new RunView(elapsed(), true, new HashSet<>(caughtAny), new HashSet<>(caughtSelf), new HashSet<>(gotAway),
                new EnumMap<>(perBiome), new HashMap<>(partyCatches), new HashMap<>(attempts), who,
                capsules, escapes, floorDrops, hotspot, selfName(), new HashMap<>(failures));
    }

    /** The live run, else the last one since launch, else null. */
    public static RunView view() {
        if (isActive()) return currentView();
        return lastRun;
    }

    private static void panels(boolean in) {
        TeslaMapsConfig c = TeslaMapsConfig.get();
        Minecraft mc = Minecraft.getInstance();
        if (in && c.safariMissingPanel && c.safariMissingNear && ++scanTicks >= 5) {
            scanTicks = 0;
            nearby = scanNearby(mc);
            moundsInSight = SafariData.currentBiome() == SafariData.Biome.CAVERN ? SafariESP.visibleMounds(mc) : 0;
        } else if (!in || !c.safariMissingNear) {
            nearby = Map.of();
            moundsInSight = 0;
        }
        if (++panelTicks < 10) return;
        panelTicks = 0;
        checklistGrid = null;
        cachedLines = !c.safariHud || c.safariHudPanel ? List.of()
                : isActive() ? buildLines() : showsHere(c, false) ? viewLines(view()) : List.of();
        progressPanel = c.safariHud && c.safariHudPanel && showsHere(c, true) ? progressPanel(view()) : null;
        SafariData.Biome here = in ? SafariData.currentBiome() : null;
        missingPanel = c.safariMissingPanel && here != null ? missingPanel(here, runStart != 0 ? currentView() : null) : null;
    }

    public static final String[] SHOW_WHERE = {"Auto", "Only In Safari", "Safari + Entrance", "Everywhere"};

    // critterMod's CritterConfig.Scope; Auto = panel at Safari + entrance, line HUD only during a run
    private static boolean showsHere(TeslaMapsConfig c, boolean panel) {
        return switch (c.safariShowWhere == null ? "Auto" : c.safariShowWhere) {
            case "Only In Safari" -> SafariData.inSafari();
            case "Safari + Entrance" -> nearSafari();
            case "Everywhere" -> true;
            default -> panel ? nearSafari() : isActive();
        };
    }

    /** Line HUD outside a run: "ready" before the first one, else the last run. */
    private static List<String> viewLines(RunView v) {
        List<String> out = new ArrayList<>();
        int total = SafariData.ALL.size();
        if (v == null) {
            out.add("§bCritter Safari §7(ready)");
            out.add("§7Dex: §a0§7/§f" + total);
            return out;
        }
        out.add("§bCritter Safari §7(last run) §f" + SafariHistory.time(v.elapsedMs()));
        out.add("§7Dex: §a" + v.dex() + "§7/§f" + total + " §8(§7own §f" + v.own() + "§8)");
        StringBuilder biomes = new StringBuilder();
        for (SafariData.Biome b : SafariData.Biome.values()) {
            int have = doneIn(v, b);
            int max = SafariData.countIn(b);
            if (biomes.length() > 0) biomes.append(" §8| ");
            biomes.append(b.color).append(b.label).append(" ").append(have >= max ? "§a" : "§f").append(have).append("§7/").append(max);
        }
        out.add(biomes.toString());
        return out;
    }

    /** The Safari or its entrance, where the "ready" / "last run" view is worth showing. */
    private static boolean nearSafari() {
        return com.teslamaps.utils.SkyblockUtils.getArea().toLowerCase().contains("safari");
    }

    private static final String SPARKLING_PREFIX = "Sparkling ";

    // critterMod's CritterEntities + CritterSpotter: a label entity named exactly like the
    // critter, the mob under it within 3 blocks, counted only with a free line of sight
    private static Map<String, Integer> scanNearby(Minecraft mc) {
        if (mc.level == null) return Map.of();
        List<net.minecraft.world.entity.Entity> labels = new ArrayList<>();
        List<SafariData.Critter> species = new ArrayList<>();
        List<net.minecraft.world.entity.Entity> mobs = new ArrayList<>();
        for (net.minecraft.world.entity.Entity e : com.teslamaps.utils.EntityCache.all()) {
            SafariData.Critter named = null;
            if (e.hasCustomName()) {
                String n = com.teslamaps.utils.StringUtil.strip(e.getCustomName().getString()).trim();
                named = SafariData.byName(n);
                if (named == null && n.length() > SPARKLING_PREFIX.length()
                        && n.regionMatches(true, 0, SPARKLING_PREFIX, 0, SPARKLING_PREFIX.length())) {
                    named = SafariData.byName(n.substring(SPARKLING_PREFIX.length()));
                }
            }
            if (named != null) {
                labels.add(e);
                species.add(named);
            } else if (mobLike(e)) {
                mobs.add(e);
            }
        }
        Map<String, Integer> out = new HashMap<>();
        for (int i = 0; i < labels.size(); i++) {
            net.minecraft.world.entity.Entity label = labels.get(i);
            net.minecraft.world.entity.Entity body = label;
            double best = 9.0;
            for (net.minecraft.world.entity.Entity m : mobs) {
                double d = m.position().distanceToSqr(label.position());
                if (d < best) { best = d; body = m; }
            }
            if (SafariSight.hasLineTo(body)) out.merge(species.get(i).name(), 1, Integer::sum);
        }
        return out;
    }

    private static boolean mobLike(net.minecraft.world.entity.Entity e) {
        var t = e.getType();
        return t != net.minecraft.world.entity.EntityTypes.ARMOR_STAND
                && t != net.minecraft.world.entity.EntityTypes.INTERACTION
                && t != net.minecraft.world.entity.EntityTypes.ITEM_DISPLAY
                && t != net.minecraft.world.entity.EntityTypes.BLOCK_DISPLAY
                && t != net.minecraft.world.entity.EntityTypes.TEXT_DISPLAY
                && t != net.minecraft.world.entity.EntityTypes.PLAYER
                && t != net.minecraft.world.entity.EntityTypes.ITEM;
    }

    private static final int DONE = 0xFF55FF55;
    private static final int DIM = 0xFF888888;
    private static final int WALL = 0xFFFFAA00;
    private static final int HEADER = 0xFFFFAA00;
    private static final int LABEL = 0xFFBBBBBB;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int OWN = 0xFF55FFFF;

    private static int near(SafariData.Critter c) {
        return nearby.getOrDefault(c.name(), 0);
    }

    // critterMod's SessionManager.updateUnavailable: every Snoozle wall broken and none seen
    private static boolean unavailable(RunView v, SafariData.Critter c) {
        if (!c.name().equals("Snoozle") || v == null || v.catches(c) > 0 || near(c) > 0) return false;
        int[] w = SafariWalls.state(Minecraft.getInstance(), "Snoozle");
        return w != null && w[0] == 0 && w[1] == 0;
    }

    // Ported from critterMod's MissingHud.buildPanel
    private static SafariPanel missingPanel(SafariData.Biome biome, RunView v) {
        List<SafariData.Critter> roster = SafariData.in(biome);
        List<SafariData.Critter> missing = new ArrayList<>();
        List<SafariData.Critter> gone = new ArrayList<>();
        List<SafariData.Critter> alsoHere = new ArrayList<>();
        for (SafariData.Critter c : roster) {
            if (unavailable(v, c)) gone.add(c);
            else if (v == null || !v.complete(c)) missing.add(c);
            else if (near(c) > 0) alsoHere.add(c);
        }

        SafariPanel panel = new SafariPanel();
        int color = SafariData.argb(biome);
        if (missing.isEmpty() && alsoHere.isEmpty()) {
            panel.title(biome.label + " Biome", color);
            panel.line("all " + roster.size() + " caught", DONE);
        } else if (missing.isEmpty()) {
            panel.title(biome.label + " Biome — all caught", DONE);
        } else {
            panel.title(biome.label + " Biome — " + missing.size() + " left", color);
            for (SafariData.Critter c : missing) {
                int n = near(c);
                int q = SafariData.quota(c);
                int tried = v == null ? 0 : v.attempts(c);
                String note;
                if (n > 0) note = n + " near";
                else if (q > 1) note = (v == null ? 0 : v.catches(c)) + "/" + q;
                else if (tried > 0 && TeslaMapsConfig.get().safariAttemptCounts) note = tried + " tried, " + v.failures(c) + " esc";
                else note = tried > 0 ? tried + " tried" : "";
                panel.pair(c.name(), note, 0xFF000000 | c.rarity().color, DIM);
            }
        }
        if (!gone.isEmpty()) {
            panel.blank();
            for (SafariData.Critter c : gone) panel.pair(c.name(), "none this run", DIM, DIM);
        }
        if (!alsoHere.isEmpty()) {
            panel.blank();
            panel.line("also here", DIM);
            for (SafariData.Critter c : alsoHere) panel.pair(c.name(), near(c) + " near", DONE, DIM);
        }
        if (biome == SafariData.Biome.CAVERN) walls(panel, v, "Snoozle");
        if (biome == SafariData.Biome.ICY) walls(panel, v, "Troodon");
        if (biome == SafariData.Biome.CAVERN && moundsInSight > 0) {
            panel.blank();
            panel.pair("Mounds to break", String.valueOf(moundsInSight), WALL, DIM);
        }
        if (biome == SafariData.Biome.CAVERN && moundsBroken > 0 && TeslaMapsConfig.get().safariMoundCounter) {
            if (moundsInSight <= 0) panel.blank();
            panel.pair("Mounds broken", moundsBroken + " → " + rockmites + " Rockmite", WALL, DIM);
        }
        return panel;
    }

    private static void walls(SafariPanel panel, RunView v, String critter) {
        SafariData.Critter c = SafariData.byName(critter);
        if (c == null || (v != null && v.complete(c))) return;
        int[] w = SafariWalls.state(Minecraft.getInstance(), critter);
        if (w == null) return;
        panel.blank();
        if (w[0] == 0 && w[1] == 0) {
            panel.line(critter + " walls all broken", DONE);
            return;
        }
        panel.pair(critter + " walls to break", w[0] + (w[1] > 0 ? " (+" + w[1] + "?)" : ""), WALL, DIM);
    }

    // Ported from critterMod's CritterHud.buildPanel
    private static SafariPanel progressPanel(RunView v) {
        TeslaMapsConfig c = TeslaMapsConfig.get();
        boolean waiting = v == null;
        int total = SafariData.ALL.size();
        SafariPanel panel = new SafariPanel();
        panel.title(waiting ? "Critter Safari (ready)"
                : v.live() ? "Critter Safari  " + SafariHistory.time(v.elapsedMs())
                : "Critter Safari (last run)", HEADER);
        int dex = waiting ? 0 : v.dex();
        panel.bar("Party", dex, total, LABEL, dex >= total ? DONE : WHITE);
        panel.bar("You", waiting ? 0 : v.own(), total, LABEL, OWN);
        if (c.safariShowHotspot && !waiting && v.hotspot() != null) {
            panel.pair("Hotspot", v.hotspot().label, LABEL, SafariData.argb(v.hotspot()));
        }
        panel.blank();
        for (SafariData.Biome b : SafariData.Biome.values()) {
            int max = SafariData.countIn(b);
            int have = waiting ? 0 : doneIn(v, b);
            boolean done = have >= max;
            panel.bar(done ? b.label + " *" : b.label, have, max, SafariData.argb(b), done ? DONE : SafariData.argb(b));
        }
        if (!waiting) {
            panel.blank();
            panel.pair("Capsules", v.capsules() + " (" + v.escapes() + " esc)", LABEL, WHITE);
            if (v.floorDrops() > 0) panel.pair("Floor Drops", String.valueOf(v.floorDrops()), LABEL, WHITE);
            if (SafariShardValue.on()) {
                double[] sv = SafariShardValue.value(v.live() ? shards : lastShards);
                panel.pair("Value", com.teslamaps.utils.StringUtil.strip(SafariShardValue.format(sv)
                        + SafariShardValue.perHour(SafariShardValue.main(sv), v.elapsedMs())), LABEL, 0xFFFFAA00);
            }
            if (c.safariShowPb) {
                int pb = SafariHistory.bestDex();
                if (pb > 0) panel.pair("PB", pb + "/" + total, LABEL, dex > pb ? HEADER : WHITE);
            }
            Map<String, Map<SafariData.Biome, Integer>> players = v.perPlayer();
            if (players.size() > 1) {
                panel.blank();
                for (Map.Entry<String, Map<SafariData.Biome, Integer>> e : players.entrySet()) {
                    panel.pair(e.getKey(), describe(e.getValue()), e.getKey().equals(v.self()) ? DONE : OWN, DIM);
                }
            }
        }
        return panel;
    }

    private static String describe(Map<SafariData.Biome, Integer> counts) {
        List<Map.Entry<SafariData.Biome, Integer>> list = new ArrayList<>(counts.entrySet());
        list.sort((a, b) -> b.getValue() - a.getValue());
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<SafariData.Biome, Integer> e : list) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(e.getKey().label).append(' ').append(e.getValue());
        }
        return sb.length() == 0 ? "-" : sb.toString();
    }

    public static void register() {
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
            if (!(screen instanceof net.minecraft.client.gui.screens.ChatScreen)) return;
            net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.allowMouseClick(screen).register((s, e) ->
                    e.button() != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT || !answerPendingHideyho());
        });
        net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((d, ctx) -> d.register(
                net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal("tmap")
                        .then(net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal("safari")
                                .then(net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal("players").executes(c -> {
                                    for (String l : playersLines(view())) c.getSource().sendFeedback(Component.literal(l));
                                    return 1;
                                }))
                                .then(net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal("prices").executes(c -> {
                                    for (String l : SafariShardValue.priceLines()) c.getSource().sendFeedback(Component.literal(l));
                                    return 1;
                                })))));
        var missing = com.teslamaps.registry.HudEditElement.of("safariMissing", "Safari Missing")
                .ctx(com.teslamaps.registry.HudEditElement.HudCtx.SAFARI).section("Critter Safari")
                .enabled(() -> TeslaMapsConfig.get().safariTracker && TeslaMapsConfig.get().safariMissingPanel)
                .scaledSize(s -> (int) (missingPreview().width(Minecraft.getInstance().font) * s),
                        s -> (int) (missingPreview().height() * s))
                .scaleRange(0.5f, 5.0f)
                .preview((g, mc, x, y, s) -> missingPreview().draw(g, mc.font, x, y, s));
        com.teslamaps.registry.Feature.of("SafariMissing").section("Critter Safari")
                .when(() -> TeslaMapsConfig.get().safariTracker && TeslaMapsConfig.get().safariMissingPanel)
                .hud("safarimissing", (g, d) -> {
                    SafariPanel p = missingPanel;
                    if (p == null || com.teslamaps.utils.HudVisibility.suppressed()) return;
                    p.draw(g, Minecraft.getInstance().font, missing.x(), missing.y(), missing.scale());
                });
    }

    private static SafariPanel previewPanel;
    private static long previewAt;

    private static SafariPanel missingPreview() {
        if (missingPanel != null) return missingPanel;
        long now = System.currentTimeMillis();
        if (previewPanel != null && now - previewAt < 1000) return previewPanel;
        SafariData.Biome b = SafariData.currentBiome();
        previewAt = now;
        return previewPanel = missingPanel(b != null ? b : SafariData.Biome.ICY, null);
    }

    /** Warn once per run when the instance holds fewer than 4 players, announce once when it fills. */
    private static void checkFull() {
        if (!TeslaMapsConfig.get().safariWarnNotFull) return;
        if (fullChecked && fullAlerted) return;
        if (++fullCheckTicks < FULL_CHECK_DELAY) return;

        int players = countPlayers();
        if (warnUntil != 0 && System.currentTimeMillis() < warnUntil && players >= 4) warnUntil = 0;

        if (!fullChecked) {
            fullChecked = true;
            if (players > 0 && players < 4) {
                warnCount = players;
                warnUntil = System.currentTimeMillis() + 5_000;
                Minecraft mc = Minecraft.getInstance();
                if (mc.player != null) {
                    mc.player.sendSystemMessage(Component.literal(
                            "§a[TeslaMaps] §c§lPARTY NOT FULL §7- only §f" + players + "§7/4 players in the Safari"));
                }
                TeslaMapsConfig c = TeslaMapsConfig.get();
                if (c.safariAlertVolume > 0) {
                    LoudSound.play(SoundEvents.NOTE_BLOCK_PLING.value(), c.safariAlertVolume, 0.6f);
                    com.teslamaps.utils.TickScheduler.schedule(6, () ->
                            LoudSound.play(SoundEvents.NOTE_BLOCK_PLING.value(), c.safariAlertVolume, 0.6f));
                }
            }
        }

        // poll a second at a time until the instance is full
        fullCheckTicks = FULL_CHECK_DELAY - 20;
        if (players >= 4 && !fullAlerted) {
            fullAlerted = true;
            alert("party-full", "§a§l4/4 Players Joined!");
        }
    }

    private static int countPlayers() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return -1;
        int n = 0;
        for (var p : mc.level.players()) {
            if (p.getUUID().version() == 4) n++; // skip NPCs / fake players
        }
        return n;
    }

    /**
     * On a laggy server the area never flips between two runs, so the old run keeps running. The
     * scoreboard counter going back to 0 while we still hold catches is the second run boundary.
     */
    private static void checkBoardReset() {
        if (caughtSelf.isEmpty()) { boardZeroTicks = 0; return; }
        int captured = boardCaptured();
        if (captured != 0) { boardZeroTicks = 0; return; }
        if (++boardZeroTicks < 40) return;   // the board flickers on a laggy join, want a steady 0
        boardZeroTicks = 0;
        finishRun();
        clearRun();
        runStart = System.currentTimeMillis();
    }

    /** -1 when the line is absent, so a missing scoreboard never counts as a reset. */
    private static int boardCaptured() {
        for (String line : com.teslamaps.utils.ScoreboardUtils.getScoreboardLines()) {
            Matcher m = CAPTURED.matcher(com.teslamaps.utils.ScoreboardUtils.cleanLine(line));
            if (m.find()) return Integer.parseInt(m.group(1));
        }
        return -1;
    }

    /** The tab list area lags a second behind the teleport, so the first messages start the run. */
    private static void ensureRun() {
        if (runStart != 0) return;
        clearRun();
        runStart = System.currentTimeMillis();
    }

    /** Anything shorter than a minute is a misfire, not a run. */
    private static void finishRun() {
        if (runStart == 0) return;
        if (!caughtAny.isEmpty()) {
            lastShards = new HashMap<>(shards);
            RunView v = currentView();
            lastRun = new RunView(v.elapsedMs(), false, v.caughtAny(), v.caughtSelf(), v.gotAway(), v.perBiome(),
                    v.partyCatches(), v.attempts(), v.catchers(), v.capsules(), v.escapes(), v.floorDrops(),
                    v.hotspot(), v.self(), v.failures());
        }
        long duration = System.currentTimeMillis() - runStart;
        if (duration < 60_000 || caughtAny.isEmpty()) return;

        SafariHistory.Run run = new SafariHistory.Run();
        run.startedAt = runStart;
        run.durationMs = duration;
        run.dex = caughtAny.size();
        run.own = caughtSelf.size();
        run.capsules = capsules;
        run.escapes = escapes;
        run.floorDrops = floorDrops;
        run.hotspot = hotspot == null ? null : hotspot.label;
        run.catches = new HashMap<>(partyCatches);
        run.attempts = new HashMap<>(attempts);
        run.failures = new HashMap<>(failures);
        run.ownCatches = new HashMap<>(ownCatches);
        run.shards = new HashMap<>(shards);
        if (SafariShardValue.on()) run.shardValue = SafariShardValue.main(SafariShardValue.value(shards));
        run.moundsBroken = moundsBroken;
        run.rockmites = rockmites;

        int oldBest = SafariHistory.bestDex();
        SafariHistory.add(run);

        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            String line = "§a[TeslaMaps] §7Run saved: §f" + SafariHistory.time(duration)
                    + " §7dex §f" + run.dex + "§7/" + SafariData.ALL.size() + " §7own §f" + run.own;
            if (run.dex > oldBest) line += " §6§lNEW PB!";
            mc.player.sendSystemMessage(Component.literal(line));
            if (TeslaMapsConfig.get().safariPlayersOnEnd && lastRun != null && lastRun.perPlayer().size() > 1) {
                for (String l : playersLines(lastRun)) mc.player.sendSystemMessage(Component.literal(l));
            }
        }
    }

    // Ported from critterMod's CritterCommand.players
    /** Per player: unique critters per biome, then the species, green = you have it too, aqua = only them. */
    public static List<String> playersLines(RunView v) {
        if (v == null) return List.of("§7No Safari run yet");
        Map<String, Map<SafariData.Biome, Integer>> per = v.perPlayer();
        if (per.isEmpty()) return List.of("§7Nobody has caught anything yet");
        Map<String, List<String>> species = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Map.Entry<String, Set<String>> e : v.catchers().entrySet()) {
            for (String who : e.getValue()) species.computeIfAbsent(who, k -> new ArrayList<>()).add(e.getKey());
        }
        List<String> out = new ArrayList<>();
        out.add("§6§lSafari per player");
        for (Map.Entry<String, Map<SafariData.Biome, Integer>> e : per.entrySet()) {
            boolean self = e.getKey().equals(v.self());
            out.add((self ? "§a" : "§f") + e.getKey() + " §7" + describe(e.getValue()));
            List<String> list = species.getOrDefault(e.getKey(), List.of());
            if (list.isEmpty()) continue;
            StringBuilder sb = new StringBuilder("  ");
            for (int i = 0; i < list.size(); i++) {
                String c = list.get(i);
                if (i > 0) sb.append("§7, ");
                sb.append(v.caughtSelf().contains(c) ? "§a" : "§b").append(c);
            }
            out.add(sb.toString());
        }
        return out;
    }

    private static void clearRun() {
        RecatchSpots.reset();
        SafariBanners.reset();
        SafariWalls.reset();
        caughtSelf.clear();
        caughtAny.clear();
        gotAway.clear();
        perBiome.clear();
        partyCatches.clear();
        attempts.clear();
        failures.clear();
        ownCatches.clear();
        shards.clear();
        moundsBroken = 0;
        rockmites = 0;
        catchers.clear();
        nearby = Map.of();
        moundsInSight = 0;
        missingPanel = null;
        gems.clear();
        alerted.clear();
        sparkleAlertAt.clear();
        sparkleSpots.clear();
        sparklingSeen.clear();
        capsules = 0;
        escapes = 0;
        floorDrops = 0;
        bells = 0;
        incense = 0;
        biomeDoneAt.clear();
        biomeAlmostAt.clear();
        dexDoneAt = 0L;
        snoozleGone = false;
        hotspot = null;
        headStart = null;
        wumpaAwake = false;
        wumpaSpawned = false;
        gemsDone = false;
        boardZeroTicks = 0;
        fullCheckTicks = 0;
        fullChecked = false;
        fullAlerted = false;
        warnUntil = 0;
        runStart = 0;
    }

    public static void onChatMessage(String raw) {
        if (!TeslaMapsConfig.get().safariTracker) return;
        String msg = COLORS.matcher(raw).replaceAll("").trim();
        SafariBanners.onChat(msg);
        if (msg.startsWith("CAPTURE!") || msg.startsWith("LOOT SHARE!") || msg.startsWith("SPARKLING!")) {
            captureChatAt = System.currentTimeMillis();
        }

        Matcher m;
        if ((m = CAUGHT.matcher(msg)).matches() || (m = FOUND.matcher(msg)).matches()) {
            record(m.group(1), true, selfName(), true);
            SafariData.Critter c = SafariData.byName(m.group(1));
            if (c != null) {
                ownCatches.merge(c.name(), 1, Integer::sum);
                shards.merge(c.name(), shardAmount(msg), Integer::sum);
            }
            return;
        }
        if ((m = LOOT_SHARE.matcher(msg)).matches()) {
            record(m.group(2), false, m.group(1), true);
            SafariData.Critter c = SafariData.byName(m.group(2));
            if (c != null) shards.merge(c.name(), shardAmount(msg), Integer::sum);
            return;
        }
        if (msg.startsWith("The mound falls apart, but nothing is inside")) {
            ensureRun();
            moundsBroken++;
            return;
        }
        if (msg.startsWith("The mound fell apart, revealing")) {
            ensureRun();
            moundsBroken++;
            rockmites++;
            return;
        }
        if ((m = SPARKLING.matcher(msg)).matches()) {
            record(m.group(2), false, m.group(1), false);
            alert("sparkling-chat-" + m.group(2), "§d§lSPARKLING §f" + m.group(2) + " §7caught by " + m.group(1));
            return;
        }
        if ((m = THREW.matcher(msg)).matches()) {
            ensureRun();
            capsules++;
            SafariData.Critter thrown = SafariData.byName(m.group(1));
            if (thrown != null) attempts.merge(thrown.name(), 1, Integer::sum);
            RecatchSpots.onThrow(thrown);
            return;
        }
        if ((m = ESCAPED.matcher(msg)).matches() || (m = DODGED.matcher(msg)).matches()) {
            ensureRun();
            escapes++;
            SafariData.Critter c = SafariData.byName(m.group(1));
            RecatchSpots.onEscape(c);
            if (c != null) failures.merge(c.name(), 1, Integer::sum);
            if (c != null && !caughtAny.contains(c.name())) gotAway.add(c.name());
            return;
        }
        // floor drops also exist in Torrhus and Galatea, so this one must not start a run
        if (FLOOR_DROP.matcher(msg).matches()) {
            if (runStart != 0) floorDrops++;
            return;
        }
        if ((m = HOTSPOT.matcher(msg)).matches()) {
            ensureRun();
            for (SafariData.Biome b : SafariData.Biome.values()) {
                if (b.label.equalsIgnoreCase(m.group(1))) hotspot = b;
            }
            return;
        }
        if ((m = HEAD_START.matcher(msg)).matches()) {
            ensureRun();
            headStart = m.group(1);
            if (headStart.equals("Soothing Incense")) incense++;
            return;
        }
        if (msg.startsWith("You used the Soothing Incense to light the candle!")) {
            incense++;
            if (incense >= 4 && !SafariBanners.handles("Doomspiral")) alert("doomspiral", "§5§lDOOMSPIRAL §7ritual complete - stay still");
            return;
        }
        if (msg.equals("Your ritual summoned a Doomspiral into this world. Stay still.")) {
            incense = 0;
            return;
        }
        if ((m = GEM_PLACED.matcher(msg)).matches()) {
            gems.add(m.group(1));
            if (gems.size() >= 3) gemsDone = true;
            if (gems.size() >= 3 && !SafariBanners.handles("Gemzie")) alert("gemzie", "§5§lGEMZIE §7all three gems placed");
            return;
        }
        if (msg.startsWith("A rumbling sound can be heard, and the door at the back of the chamber opens")) {
            gemsDone = true;
            // no ping and no caps for this one, the server already announces the door itself
            alerted.add("gemzie");
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) mc.player.sendSystemMessage(Component.literal("§7Gems done"));
            return;
        }
        if (msg.equals("You rang the bell!")) { bells++; return; }
        if (msg.startsWith("You hear the sound of massive footsteps")) {
            if (!SafariBanners.handles("Wumpa")) alert("wumpa-spawn", "§6§lWUMPA §7has spawned in the Icy Biome");
            wumpaSpawned = true;
            TeslaMapsConfig cfg = TeslaMapsConfig.get();
            if (cfg.safariWumpaTitle) {
                Minecraft mc = Minecraft.getInstance();
                mc.gui.hud.setTimes(5, 50, 10);
                mc.gui.hud.setSubtitle(Component.literal("§eIcy Biome"));
                mc.gui.hud.setTitle(Component.literal("§b§lWUMPA SPAWNED!"));
            }
            return;
        }
        if (msg.startsWith("The cave opens up again")) {
            wumpaSpawned = false;
            return;
        }
        if (msg.equals("The Wumpa has awoken.")) {
            wumpaAwake = true;
            if (!SafariBanners.handles("Wumpa")) alert("wumpa-awake", "§6§lWUMPA §cawake");
        }
    }

    static int shardAmount(String line) {
        Matcher m = SHARD_AMOUNT.matcher(line);
        if (!m.find()) return 1;
        try { return Integer.parseInt(m.group(1).replace(",", "")); } catch (NumberFormatException e) { return 1; }
    }

    private static void record(String name, boolean self, String catcher, boolean count) {
        SafariData.Critter c = SafariData.byName(name);
        if (c == null) return;
        ensureRun();

        if (count) {
            partyCatches.merge(c.name(), 1, Integer::sum);
            SafariBanners.onCatch(c.name());
            ShywormTracker.onCatch(c.name());
        }
        if (catcher != null) catchers.computeIfAbsent(c.name(), k -> new LinkedHashSet<>()).add(catcher);

        if (self) caughtSelf.add(c.name());
        RecatchSpots.onCaught(c);
        gotAway.remove(c.name());
        boolean first = caughtAny.add(c.name());
        if (first) {
            perBiome.merge(c.biome(), 1, Integer::sum);
            if (c.rarity() == SafariData.Rarity.LEGENDARY) {
                alert("legendary-" + c.name(), "§6§l" + c.name().toUpperCase() + " §7caught");
            }
        }
        if (count && TeslaMapsConfig.get().safariLegendCapsules
                && (c.name().equals("Wumpa") || c.name().equals("Doomspiral")) && alerted.add("capsules-" + c.name())) {
            int n = attempts.getOrDefault(c.name(), 0);
            String color = c.name().equals("Wumpa") ? "§b§l" : "§5§l";
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) mc.player.sendSystemMessage(Component.literal(color + c.name()
                    + " §fcaptured! Used §e" + n + " §f" + (n == 1 ? "Critter Capsule" : "Critter Capsules") + "."));
        }
        if (c.name().equals("Wumpa")) wumpaSpawned = false;
        if (first || (quotas() && SafariData.quota(c) > 1)) checkDone(c.biome());
        if (first) {
            if (wumpaMissing() == 0) alert("wumpa-ready", "§6§lWUMPA §7ready - 8/8 Icy critters caught");
        }
    }

    private static boolean snoozleGone = false;

    // critterMod's SessionManager.updateUnavailable feeding the done checks
    private static void checkSnoozle() {
        if (snoozleGone || !TeslaMapsConfig.get().safariSnoozleNone || runStart == 0) return;
        if (caughtAny.contains("Snoozle") || nearby.getOrDefault("Snoozle", 0) > 0) return;
        int[] w = SafariWalls.state(Minecraft.getInstance(), "Snoozle");
        if (w == null || w[0] != 0 || w[1] != 0) return;
        snoozleGone = true;
        checkDone(SafariData.Biome.CAVERN);
    }

    private static boolean snoozleNone() {
        return snoozleGone && TeslaMapsConfig.get().safariSnoozleNone && !caughtAny.contains("Snoozle");
    }

    private static void checkDone(SafariData.Biome biome) {
        TeslaMapsConfig cfg = TeslaMapsConfig.get();
        boolean none = biome == SafariData.Biome.CAVERN && snoozleNone();
        String noneNote = none ? " (no Snoozle this run)" : "";
        int caught = perBiome.getOrDefault(biome, 0);
        int have = doneIn(biome) + (none ? 1 : 0);
        int total = SafariData.countIn(biome);
        if (have >= total && biomeDoneAt.putIfAbsent(biome, elapsed()) == null
                && cfg.safariAnnounceBiomeDone) {
            String at = SafariHistory.time(biomeDoneAt.get(biome));
            alert("biome-" + biome, biome.color + "§l" + biome.label.toUpperCase()
                    + " §7done after §f" + at);
            share(biome.label + " done after " + at + noneNote);
        }
        // these two only spawn some runs, so their biome usually ends one short
        String except = RARE_EXCEPT.get(biome);
        if (except != null && caught == total - 1 && !caughtAny.contains(except)
                && biomeAlmostAt.putIfAbsent(biome, elapsed()) == null
                && cfg.safariAnnounceBiomeDone) {
            String at = SafariHistory.time(biomeAlmostAt.get(biome));
            alert("biome-almost-" + biome, biome.color + "§l" + biome.label.toUpperCase()
                    + " §7done except §f" + except + " §7after §f" + at);
            share(biome.label + " done except " + except + " after " + at);
        }
        boolean dexNone = snoozleNone();
        if (caughtAny.size() + (dexNone ? 1 : 0) >= SafariData.ALL.size() && dexDoneAt == 0) {
            dexDoneAt = elapsed();
            String at = SafariHistory.time(dexDoneAt);
            if (cfg.safariAnnounceUniqueDone) {
                alert("dex-complete", "§6§lFULL DEX §7done after §f" + at
                        + " §7- all " + SafariData.ALL.size() + " uniques");
                share("Full dex done after " + at + (dexNone ? " (no Snoozle this run)" : ""));
            }
        }
        if (cfg.safariAnnounceAllButMacaw && dexDoneAt == 0 && !caughtAny.contains("Macaw")
                && caughtAny.size() + (dexNone ? 1 : 0) == SafariData.ALL.size() - 1
                && !alerted.contains("all-but-macaw")) {
            String at = SafariHistory.time(elapsed());
            alert("all-but-macaw", "§6§lEVERYTHING EXCEPT MACAW §7done after §f" + at);
            share("Everything except Macaw done after " + at + (dexNone ? " (no Snoozle this run)" : ""));
        }
    }

    private static final java.util.concurrent.ConcurrentLinkedQueue<Vec3> sparklePackets =
            new java.util.concurrent.ConcurrentLinkedQueue<>();
    private static int sparkleScanTicks = 0;
    private record SparkleSpot(Vec3 at, SafariData.Biome biome, long seen) {}
    private static final List<SparkleSpot> sparkleSpots = new ArrayList<>();
    private static long captureChatAt = 0L;
    private static final Map<SafariData.Biome, Long> sparkleAlertAt = new EnumMap<>(SafariData.Biome.class);

    /** Sparkling critters spawn WAX_ON particles. Only queue the position. */
    public static void onParticlePacket(ClientboundLevelParticlesPacket packet) {
        if (!Minecraft.getInstance().isSameThread()) return;
        if (!TeslaMapsConfig.get().safariSparklingAlert) return;
        if (packet.particle().getType() != ParticleTypes.WAX_ON.getType()) return;
        if (sparklePackets.size() >= 64) return;
        sparklePackets.add(new Vec3(packet.x(), packet.y(), packet.z()));
    }

    private static void checkSparkling(boolean in) {
        TeslaMapsConfig cfg = TeslaMapsConfig.get();
        Minecraft mc = Minecraft.getInstance();
        if (!in || !cfg.safariSparklingAlert || mc.level == null) {
            sparklePackets.clear();
            return;
        }
        Vec3 at;
        long now = System.currentTimeMillis();
        sparkleSpots.removeIf(sp -> now - sp.seen() > 1000L);
        while ((at = sparklePackets.poll()) != null) {
            boolean labeled = false;
            for (ArmorStand as : mc.level.getEntitiesOfClass(ArmorStand.class, AABB.ofSize(at, 1.0, 1.0, 1.0), a -> true)) {
                if (as.getCustomName() == null) continue;
                String name = COLORS.matcher(as.getCustomName().getString()).replaceAll("");
                SafariData.Critter c = null;
                for (SafariData.Critter candidate : SafariData.ALL) {
                    if (name.contains(candidate.name())) { c = candidate; break; }
                }
                if (c == null) continue;
                labeled = true;
                if (sparkling(mc, cfg, as, c)) break;
            }
            if (!labeled) unknownSparkle(cfg, at, now);
        }
        // critterMod's SparklingWatch: the label itself says Sparkling
        if (++sparkleScanTicks < 10) return;
        sparkleScanTicks = 0;
        for (net.minecraft.world.entity.Entity e : com.teslamaps.utils.EntityCache.all()) {
            if (!e.hasCustomName() || sparklingSeen.contains(e.getUUID())) continue;
            String n = com.teslamaps.utils.StringUtil.strip(e.getCustomName().getString()).trim();
            if (n.length() <= SPARKLING_PREFIX.length()
                    || !n.regionMatches(true, 0, SPARKLING_PREFIX, 0, SPARKLING_PREFIX.length())) continue;
            SafariData.Critter c = SafariData.byName(n.substring(SPARKLING_PREFIX.length()));
            if (c != null) sparkling(mc, cfg, e, c);
        }
    }

    // Ported from Sparkling Mutuals' SparklingParticleLocations: sparkles alone, no entity loaded
    private static void unknownSparkle(TeslaMapsConfig cfg, Vec3 at, long now) {
        if (!cfg.safariSparklingParticles || com.teslamaps.features.LegitMode.blocksCheats()) return;
        if (at.y < 0.0 || at.y > 160.0 || now - captureChatAt < 1500L) return;
        net.minecraft.core.BlockPos bp = net.minecraft.core.BlockPos.containing(at);
        SafariData.Biome biome = SafariData.biomeAt(bp);
        if (biome == null) return;
        for (int i = 0; i < sparkleSpots.size(); i++) {
            SparkleSpot sp = sparkleSpots.get(i);
            if (sp.biome() == biome && sp.at().distanceToSqr(at) <= 9.0) {
                sparkleSpots.set(i, new SparkleSpot(at, biome, now));
                return;
            }
        }
        if (sparkleSpots.size() >= 128) return;
        sparkleSpots.add(new SparkleSpot(at, biome, now));
        Long last = sparkleAlertAt.get(biome);
        if (last != null && now - last < 30_000L) return;
        sparkleAlertAt.put(biome, now);
        String where = biome.label + " " + bp.getX() + " " + bp.getY() + " " + bp.getZ();
        testAlert("§d§lSPARKLING §7(sparkles) §7at §f" + where);
        if (cfg.safariSparklingScreen) {
            SafariBanners.fullScreen("SPARKLING!", "Unknown critter", where, TeslaMapsConfig.parseColor(cfg.colorSafariSparkling));
        }
        com.teslamaps.features.Announce.send(cfg.safariSparklingChannel, "SPARKLING at " + where);
    }

    private static boolean sparkling(Minecraft mc, TeslaMapsConfig cfg, net.minecraft.world.entity.Entity label, SafariData.Critter c) {
        if (sparklingSeen.contains(label.getUUID())) return false;
        // unseen ones stay unmarked, so they still fire once you come round the corner
        if (cfg.safariSparklingVisible && !SafariSight.hasLineTo(label)) return false;
        sparklingSeen.add(label.getUUID());

        net.minecraft.core.BlockPos bp = label.blockPosition();
        SafariData.Biome biome = SafariData.biomeAt(bp);
        String pos = bp.getX() + " " + bp.getY() + " " + bp.getZ();
        String where = biome == null ? pos : biome.label + " " + pos;
        alert("sparkling-" + label.getUUID(), "§d§lSPARKLING §f" + c.name() + " §7at §f" + where);
        if (cfg.safariSparklingScreen) {
            SafariBanners.fullScreen("SPARKLING!", c.name(), where, TeslaMapsConfig.parseColor(cfg.colorSafariSparkling));
        }
        com.teslamaps.features.Announce.send(cfg.safariSparklingChannel, "SPARKLING " + c.name() + " at " + where);
        return true;
    }

    private static long elapsed() {
        return runStart == 0 ? 0 : System.currentTimeMillis() - runStart;
    }

    public static Map<SafariData.Biome, Long> biomeTimes() { return biomeDoneAt; }

    /** One party-chat line listing what the run still needs, grouped per biome. */
    public static String missingLine() {
        if (runStart == 0) return "No Safari run active";

        List<String> parts = new ArrayList<>();
        int total = 0;
        for (SafariData.Biome b : SafariData.Biome.values()) {
            List<String> names = new ArrayList<>();
            for (SafariData.Critter c : SafariData.ALL) {
                if (c.biome() != b || done(c)) continue;
                int q = SafariData.quota(c);
                names.add(quotas() && q > 1 ? c.name() + " (" + partyCatches.getOrDefault(c.name(), 0) + "/" + q + ")" : c.name());
            }
            boolean none = b == SafariData.Biome.CAVERN && snoozleNone() && names.remove("Snoozle");
            total += names.size();
            if (none) names.add("Snoozle (none)");
            if (names.isEmpty()) continue;
            parts.add(b.label + ": " + String.join(", ", names));
        }
        if (total == 0) return "Full dex - nothing missing (" + SafariHistory.time(elapsed()) + ")"
                + (snoozleNone() ? " - Snoozle: none this run" : "");

        String line = "Missing " + total + "/" + SafariData.ALL.size() + " - " + String.join(" | ", parts);
        return line.length() <= 240 ? line : line.substring(0, 237) + "...";
    }

    // Ported from critterMod's MissingReport
    /** One line per biome that still needs something, with quota counts and "(none)". */
    public static List<String> missingLines(boolean color) {
        if (runStart == 0) return List.of(color ? "§7No Safari run active" : "No Safari run active");
        RunView v = currentView();
        List<String> out = new ArrayList<>();
        for (SafariData.Biome b : SafariData.Biome.values()) {
            StringBuilder line = null;
            for (SafariData.Critter c : SafariData.in(b)) {
                boolean gone = unavailable(v, c);
                if (!gone && v.complete(c)) continue;
                if (line == null) line = new StringBuilder(color ? "§e" : "").append(b.label).append(" missing:");
                else line.append(color ? "§7," : ",");
                line.append(color ? " §f" : " ").append(c.name());
                int q = SafariData.quota(c);
                if (gone) line.append(color ? " §8(none)" : " (none)");
                else if (q > 1) line.append(color ? " §7(" : " (").append(v.catches(c)).append('/').append(q).append(')');
            }
            if (line != null) out.add(line.toString());
        }
        if (out.isEmpty()) out.add((color ? "§a" : "") + "All " + SafariData.ALL.size() + " critters caught! ("
                + SafariHistory.time(elapsed()) + ")");
        return out;
    }

    /** What the live run still needs in one biome, plain text; null without a run. */
    public static List<String> missingIn(SafariData.Biome b) {
        if (runStart == 0) return null;
        RunView v = currentView();
        List<String> out = new ArrayList<>();
        for (SafariData.Critter c : SafariData.in(b)) {
            boolean gone = unavailable(v, c);
            if (!gone && v.complete(c)) continue;
            int q = SafariData.quota(c);
            out.add(gone ? c.name() + " (none)" : q > 1 ? c.name() + " (" + v.catches(c) + "/" + q + ")" : c.name());
        }
        return out;
    }

    public static void copyMissing() {
        Minecraft.getInstance().keyboardHandler.setClipboard(String.join("\n", missingLines(false)));
    }

    public static void shareMissing() {
        String ch = TeslaMapsConfig.get().safariMissingChannel;
        for (String l : missingLines(false)) com.teslamaps.features.Announce.send(ch, l);
    }

    public static long dexTime() { return dexDoneAt; }

    private static void share(String line) {
        com.teslamaps.features.Announce.send(TeslaMapsConfig.get().safariShareTimeChannel, line);
    }

    private static void alert(String key, String text) {
        if (!alerted.add(key)) return;
        testAlert(text);
    }

    /** Same chat line + sound as a real alert, no dedupe. */
    public static void testAlert(String text) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        mc.player.sendSystemMessage(Component.literal("§a[TeslaMaps] " + text));
        TeslaMapsConfig c = TeslaMapsConfig.get();
        if (c.safariAlertVolume > 0) {
            LoudSound.play(SoundEvents.NOTE_BLOCK_PLING.value(), c.safariAlertVolume, 1.4f);
        }
    }

    /**
     * Hideyho asks a yes/no question, this clicks the yes for you. It runs the command the server
     * put on the component, so nothing is guessed or typed.
     */
    public static void onChatComponent(Component message) {
        TeslaMapsConfig cfg = TeslaMapsConfig.get();
        boolean auto = cfg.safariAutoHideyho && !com.teslamaps.features.LegitMode.blocksCheats();
        if (!auto && !cfg.safariHideyhoClickAnywhere) return;
        if (!message.getString().contains("Select an option:")) return;
        if (!SafariData.inSafari()) {
            com.teslamaps.TeslaMaps.LOGGER.info("[Hideyho] prompt outside safari, area '{}'", com.teslamaps.utils.SkyblockUtils.getArea());
            return;
        }

        // the buttons can sit nested, so walk the whole tree
        java.util.Optional<ClickEvent> found = message.visit((style, text) -> {
            String plain = COLORS.matcher(text).replaceAll("").trim();
            ClickEvent ev = style.getClickEvent();
            if (plain.equals("[Sure]") && (ev instanceof ClickEvent.RunCommand || ev instanceof ClickEvent.Custom)) {
                return java.util.Optional.of(ev);
            }
            return java.util.Optional.empty();
        }, net.minecraft.network.chat.Style.EMPTY);
        if (found.isEmpty()) {
            com.teslamaps.TeslaMaps.LOGGER.info("[Hideyho] prompt without [Sure] button: {}", message);
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        ClickEvent ev = found.get();

        TeslaMapsConfig c = TeslaMapsConfig.get();
        long now = System.currentTimeMillis();
        if (!auto) {
            boolean fresh = pendingHideyho == null || now - pendingHideyhoAt > 5000;
            pendingHideyho = ev;
            pendingHideyhoAt = now;
            if (fresh && mc.player != null) {
                mc.player.sendSystemMessage(Component.literal("§a[TeslaMaps] §7Click anywhere with chat open to answer §a[Sure]"));
            }
            return;
        }
        // Hypixel repeats the prompt, and answering every copy is a command-spam block.
        if (now - lastHideyhoAnswer < c.safariAutoHideyhoMinMs) return;
        lastHideyhoAnswer = now;

        int jitter = Math.max(0, c.safariAutoHideyhoJitterMs);
        int delay = Math.max(0, c.safariAutoHideyhoMinMs) + (jitter == 0 ? 0 : RANDOM.nextInt(jitter + 1));
        com.teslamaps.utils.TickScheduler.schedule(Math.max(1, delay / 50), () -> {
            sendHideyho(ev);
        });
    }

    private static boolean answerPendingHideyho() {
        ClickEvent ev = pendingHideyho;
        if (ev == null) return false;
        pendingHideyho = null;
        if (System.currentTimeMillis() - pendingHideyhoAt > 60_000 || !TeslaMapsConfig.get().safariHideyhoClickAnywhere) return false;
        sendHideyho(ev);
        return true;
    }

    private static void sendHideyho(ClickEvent ev) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null) return;
        if (ev instanceof ClickEvent.Custom custom) {
            mc.getConnection().send(new net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket(custom.id(), custom.payload()));
        } else if (ev instanceof ClickEvent.RunCommand run) {
            String cmd = run.command();
            mc.getConnection().sendCommand(cmd.startsWith("/") ? cmd.substring(1) : cmd);
        }
    }

    private static int wumpaMissing() {
        int missing = 0;
        for (SafariData.Critter c : SafariData.wumpaRequirements()) {
            if (!caughtAny.contains(c.name())) missing++;
        }
        return missing;
    }

    /** Built every half second in the tick; the editor preview builds its own. */
    public static List<String> lines() {
        return cachedLines.isEmpty() ? buildLines() : cachedLines;
    }

    public static final com.teslamaps.utils.LineOrder.Def LINES = com.teslamaps.utils.LineOrder.define("safari",
            new String[]{"title", "dex", "biomes", "stats", "value", "pb", "hotspot", "headstart", "incense", "gems", "bells", "wumpa", "checklist"},
            new String[]{"Title + Timer", "Dex", "Biomes", "Capsules / Escapes / Drops", "Shard Value", "PB", "Hotspot", "Head Start",
                    "Incense", "Gems", "Bells", "Wumpa", "Biome Checklist"});

    private static List<String> buildLines() {
        com.teslamaps.utils.LineOrder.Lines out = com.teslamaps.utils.LineOrder.lines("safari");
        TeslaMapsConfig c = TeslaMapsConfig.get();

        long secs = runStart == 0 ? 0 : (System.currentTimeMillis() - runStart) / 1000;
        out.key("title").add(String.format("§bCritter Safari §8| §f%d:%02d", secs / 60, secs % 60));
        out.key("dex").add("§7Dex: §a" + caughtAny.size() + "§7/§f" + SafariData.ALL.size()
                + " §8(§7own §f" + caughtSelf.size() + "§8)");

        StringBuilder biomes = new StringBuilder();
        for (SafariData.Biome b : SafariData.Biome.values()) {
            int have = doneIn(b);
            int total = SafariData.countIn(b);
            if (biomes.length() > 0) biomes.append(" §8| ");
            biomes.append(b.color).append(b.label).append(" ")
                  .append(have >= total ? "§a" : "§f").append(have).append("§7/").append(total);
        }
        out.key("biomes").add(biomes.toString());

        out.key("stats").add("§7Capsules: §f" + capsules + " §8| §7Escapes: §c" + escapes + " §8| §7Drops: §e" + floorDrops);
        if (SafariShardValue.on()) {
            double[] v = SafariShardValue.value(shards);
            out.key("value").add("§7Value: " + SafariShardValue.format(v)
                    + SafariShardValue.perHour(SafariShardValue.main(v), elapsed()));
        }

        if (c.safariShowPb) {
            int pb = SafariHistory.bestDex();
            if (pb > 0) {
                String ahead = caughtAny.size() > pb ? " §6§lPB!" : "";
                out.key("pb").add("§7PB: §f" + pb + "§7/" + SafariData.ALL.size() + ahead);
            }
        }

        if (c.safariShowHotspot && hotspot != null) out.key("hotspot").add("§7Hotspot: " + hotspot.color + hotspot.label);
        if (c.safariShowHeadStart && headStart != null) out.key("headstart").add("§7Head Start: §f" + headStart);
        if (incense > 0 && incense < 4) out.key("incense").add("§7Incense: §f" + incense + "§7/4");
        if (!gemsDone && !gems.isEmpty()) out.key("gems").add("§7Gems: §f" + gems.size() + "§7/3");
        if (bells > 0) out.key("bells").add("§7Bells: §f" + bells + "§7/7");

        int wumpa = 8 - wumpaMissing();
        if (wumpa < 8) out.key("wumpa").add("§7Wumpa: §f" + wumpa + "§7/8");
        else if (!caughtAny.contains("Wumpa")) out.key("wumpa").add("§6Wumpa: §aready" + (wumpaAwake ? " §c(awake)" : ""));

        checklistGrid = null;
        if (c.safariChecklist && "All".equalsIgnoreCase(c.safariChecklistBiome)) {
            int have = 0;
            for (SafariData.Biome b : SafariData.Biome.values()) have += doneIn(b);
            int total = SafariData.ALL.size();
            out.key("checklist").add("§7Captured Critters: " + (have >= total ? "§a" : "§f") + have + "§7/" + total);
            checklistGrid = buildGrid(c.safariChecklistIcons);
        } else if (c.safariChecklist) {
            SafariData.Biome shown = checklistBiome();
            if (shown != null) {
                out.key("checklist").add(shown.color + "§l" + shown.label + " Biome");
                for (SafariData.Critter cr : SafariData.ALL) {
                    if (cr.biome() != shown) continue;
                    out.add(checklistLine(cr, c.safariChecklistIcons));
                }
            }
        }
        return out.build();
    }

    private record Grid(String[][] cols, int[] xs, int width, int rows) {}

    private static Grid checklistGrid = null;

    /** "All": one column per biome under the other lines. */
    private static Grid buildGrid(boolean icons) {
        net.minecraft.client.gui.Font font = Minecraft.getInstance().font;
        SafariData.Biome[] biomes = SafariData.Biome.values();
        String[][] cols = new String[biomes.length][];
        int[] xs = new int[biomes.length];
        int x = 0, rows = 0;
        for (int i = 0; i < biomes.length; i++) {
            SafariData.Biome b = biomes[i];
            List<String> col = new ArrayList<>();
            col.add(b.color + "§l" + b.label);
            for (SafariData.Critter cr : SafariData.ALL) {
                if (cr.biome() == b) col.add(checklistLine(cr, icons).stripLeading());
            }
            cols[i] = col.toArray(new String[0]);
            rows = Math.max(rows, cols[i].length);
            xs[i] = x;
            int w = 0;
            for (String line : cols[i]) w = Math.max(w, font.width(plain(line)));
            x += w + 8;
        }
        return new Grid(cols, xs, Math.max(0, x - 8), rows);
    }

    /** "Auto" follows the biome you are standing in, otherwise the picked one. */
    private static SafariData.Biome checklistBiome() {
        String pick = TeslaMapsConfig.get().safariChecklistBiome;
        if (pick != null && !pick.equalsIgnoreCase("Auto")) {
            for (SafariData.Biome b : SafariData.Biome.values()) {
                if (b.label.equalsIgnoreCase(pick)) return b;
            }
        }
        SafariData.Biome here = SafariData.currentBiome();
        return here != null ? here : hotspot;
    }

    // Private markers for the checklist icons. They never reach the screen - draw() consumes them.
    private static final char MARK_CHECK = '\u0001';
    private static final char MARK_CROSS = '\u0002';
    private static final char MARK_DOT = '\u0003';

    private static boolean isMarker(char c) {
        return c == MARK_CHECK || c == MARK_CROSS || c == MARK_DOT;
    }

    /** Same line without its icon marker, for anything that treats it as plain text. */
    public static String plain(String line) {
        return !line.isEmpty() && isMarker(line.charAt(0)) ? line.substring(1) : line;
    }

    private static String checklistLine(SafariData.Critter cr, boolean icons) {
        boolean caught = done(cr);
        boolean away = gotAway.contains(cr.name());

        String color = caught ? "§a" : away ? "§c" : "§7";
        String tries = "";
        if (!caught && TeslaMapsConfig.get().safariAttemptCounts) {
            int t = attempts.getOrDefault(cr.name(), 0);
            if (t > 0) tries = " §8" + t + "t " + failures.getOrDefault(cr.name(), 0) + "e";
        }
        int q = SafariData.quota(cr);
        String name = (quotas() && q > 1 ? cr.name() + " §8" + partyCatches.getOrDefault(cr.name(), 0) + "/" + q : cr.name()) + tries;
        if (!icons) return "  " + color + name;

        // marker is stripped in draw() and replaced by a drawn icon; the spaces reserve its slot
        char marker = caught ? MARK_CHECK : away ? MARK_CROSS : MARK_DOT;
        return marker + "   " + color + name;
    }

    public static void render(GuiGraphicsExtractor context, DeltaTracker delta) {
        TeslaMapsConfig c = TeslaMapsConfig.get();
        if (!c.safariTracker) return;

        Minecraft mc = Minecraft.getInstance();
        if (com.teslamaps.utils.HudVisibility.suppressed()) return;

        if (warnUntil != 0 && System.currentTimeMillis() < warnUntil && SafariData.inSafari()) {
            drawWarn(context, mc);
        }

        if (!c.safariHud) return;
        if (c.safariHudPanel) {
            SafariPanel p = progressPanel;
            if (p != null) p.draw(context, mc.font, c.safariHudX, c.safariHudY, c.safariHudScale);
            return;
        }
        if (!isActive()) {
            if (!cachedLines.isEmpty()) draw(context, mc, c.safariHudX, c.safariHudY, c.safariHudScale, cachedLines);
            return;
        }
        draw(context, mc, c.safariHudX, c.safariHudY, c.safariHudScale, lines());
    }

    private static void drawWarn(GuiGraphicsExtractor context, Minecraft mc) {
        String top = "§c§lPARTY NOT FULL";
        String sub = "§fonly " + warnCount + "/4 players";
        var pose = context.pose();
        pose.pushMatrix();
        pose.translate(context.guiWidth() / 2f, context.guiHeight() / 3f);
        pose.scale(2.5f, 2.5f);
        context.text(mc.font, top, -mc.font.width(top) / 2, 0, 0xFFFFFFFF);
        pose.popMatrix();
        pose.pushMatrix();
        pose.translate(context.guiWidth() / 2f, context.guiHeight() / 3f + 26);
        pose.scale(1.5f, 1.5f);
        context.text(mc.font, sub, -mc.font.width(sub) / 2, 0, 0xFFFFFFFF);
        pose.popMatrix();
    }

    public static void draw(GuiGraphicsExtractor context, Minecraft mc, int x, int y, float scale) {
        if (TeslaMapsConfig.get().safariHudPanel) {
            panelPreview().draw(context, mc.font, x, y, scale);
            return;
        }
        draw(context, mc, x, y, scale, lines());
    }

    private static SafariPanel panelPreview() {
        return progressPanel != null ? progressPanel : progressPanel(view());
    }

    public static void draw(GuiGraphicsExtractor context, Minecraft mc, int x, int y, float scale, List<String> lines) {
        var pose = context.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(scale, scale);
        int ly = 0;
        for (String line : lines) {
            drawLine(context, mc, line, 0, ly);
            ly += mc.font.lineHeight + 1;
        }
        Grid grid = checklistGrid;
        if (grid != null) {
            for (int i = 0; i < grid.cols().length; i++) {
                int gy = ly;
                for (String line : grid.cols()[i]) {
                    drawLine(context, mc, line, grid.xs()[i], gy);
                    gy += mc.font.lineHeight + 1;
                }
            }
        }
        pose.popMatrix();
    }

    private static void drawLine(GuiGraphicsExtractor context, Minecraft mc, String line, int x, int ly) {
        if (!line.isEmpty() && isMarker(line.charAt(0))) {
            char marker = line.charAt(0);
            if (marker == MARK_CHECK) {
                com.teslamaps.render.gui.TeslaGui.checkIcon(context, x + 1, ly, 8, 0xFF55DD55);
            } else if (marker == MARK_CROSS) {
                com.teslamaps.render.gui.TeslaGui.crossIcon(context, x + 1, ly, 7, 0xFFDD5555);
            } else {
                context.fill(x + 3, ly + 3, x + 6, ly + 6, 0xFF6A6A6A);
            }
            context.text(mc.font, line.substring(1), x, ly, 0xFFFFFFFF);
        } else {
            context.text(mc.font, line, x, ly, 0xFFFFFFFF);
        }
    }

    public static int[] previewSize(net.minecraft.client.gui.Font font) {
        if (TeslaMapsConfig.get().safariHudPanel) {
            SafariPanel p = panelPreview();
            return new int[] { p.width(font), p.height() };
        }
        List<String> lines = lines();
        int w = 0;
        for (String line : lines) {
            if (!line.isEmpty() && isMarker(line.charAt(0))) line = line.substring(1);
            w = Math.max(w, font.width(line));
        }
        int h = lines.size() * (font.lineHeight + 1);
        Grid grid = checklistGrid;
        if (grid != null) {
            w = Math.max(w, grid.width());
            h += grid.rows() * (font.lineHeight + 1);
        }
        return new int[] { w, h };
    }
}
