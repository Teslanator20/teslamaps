package com.teslamaps.features.croesus;

import com.teslamaps.TeslaMaps;
import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.dungeon.DungeonManager;
import com.teslamaps.features.tracker.Tracker;
import com.teslamaps.registry.Feature;
import com.teslamaps.registry.HudEditElement;
import com.teslamaps.utils.ItemPrice;
import com.teslamaps.utils.SkyblockUtils;
import com.teslamaps.utils.StringUtil;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;

public final class ArchfiendHelmetTracker {

    static final String DOUBLED = "archfiend_doubled", DELETED = "archfiend_deleted";

    private static final Pattern ROLL = Pattern.compile("^(JACKPOT! You just DOUBLED|WOMP WOMP! You just DELETED) an? (.+)!$");
    private static final Pattern BOOK = Pattern.compile("^Enchanted Book \\((.+) ([IVX]+)\\)$");
    private static final Pattern LOG_CHAT = Pattern.compile("\\[CHAT] (.*)$");
    private static final String[] ROMAN = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    private static Tracker tracker;
    private static HudEditElement hud;
    private static long lastRoll;

    private ArchfiendHelmetTracker() {}

    private static TeslaMapsConfig cfg() { return TeslaMapsConfig.get(); }

    public static void register() {
        tracker = Tracker.create("archfiend_helmet", "§d§lArchfiend Helmet")
                .priceSource(() -> cfg().croesusPriceSource)
                .idleSeconds(() -> 900)
                .fixedValue(DOUBLED, 0).name(DOUBLED, "§aDoubled")
                .fixedValue(DELETED, 0).name(DELETED, "§cDeleted");
        tracker.view(Tracker.View.TOTAL);
        hud = HudEditElement.of("archfiendTracker", "Archfiend Helmet Tracker")
                .enabled(() -> cfg().archfiendTracker)
                .size(() -> Math.max(90, tracker.size(Minecraft.getInstance().font)[0]),
                        () -> Math.max(30, tracker.size(Minecraft.getInstance().font)[1]))
                .preview((g, mc, x, y, s) -> tracker.draw(g, mc, x, y, s));
        Feature.of("ArchfiendHelmetTracker").when(() -> cfg().archfiendTracker)
                .tick(ArchfiendHelmetTracker::tick)
                .serverChat(ArchfiendHelmetTracker::onChat)
                .hud("archfiendtracker", ArchfiendHelmetTracker::render)
                .config("Croesus", b -> {
                    TeslaMapsConfig c = cfg();
                    b.toggle("Archfiend Helmet Tracker", () -> c.archfiendTracker, v -> c.archfiendTracker = v)
                            .desc("High Class Archfiend Helmet: items it DOUBLED minus items it DELETED, at current prices")
                            .tags("archfiend", "helmet", "jackpot", "womp", "profit", "tracker");
                    b.toggle("  Show Outside Dungeons", () -> c.archfiendTrackerEverywhere, v -> c.archfiendTrackerEverywhere = v);
                    b.button("  Rebuild Total From Logs", ArchfiendHelmetTracker::importLogs)
                            .desc("Resets the tracker and re-reads every JACKPOT / WOMP WOMP line in logs/");
                    b.trackerButtons(tracker);
                });
    }

    private static void tick() {
        tracker.tick();
        // first start: fill the all-time total from the old logs once
        if (!cfg().archfiendLogsImported && PriceManager.isLoaded() && Minecraft.getInstance().player != null) {
            cfg().archfiendLogsImported = true;
            TeslaMapsConfig.save();
            importLogs();
        }
    }

    private static void onChat(String raw) {
        String key = roll(StringUtil.stripTrim(raw), tracker);
        if (key != null) lastRoll = System.currentTimeMillis();
    }

    private static String roll(String msg, Tracker t) {
        Matcher m = ROLL.matcher(msg);
        if (!m.matches()) return null;
        boolean doubled = m.group(1).startsWith("JACKPOT");
        String key = idFor(m.group(2));
        t.add(key, doubled ? 1 : -1);
        t.add(doubled ? DOUBLED : DELETED, 1);
        return key;
    }

    static String idFor(String name) {
        Matcher b = BOOK.matcher(name);
        if (b.matches()) {
            String ench = b.group(1).toUpperCase().replace(' ', '_').replace("'", "");
            int lvl = 1;
            for (int i = 0; i < ROMAN.length; i++) if (ROMAN[i].equals(b.group(2))) lvl = i + 1;
            String plain = "ENCHANTMENT_" + ench + "_" + lvl;
            String ult = "ENCHANTMENT_ULTIMATE_" + ench + "_" + lvl;
            if (PriceManager.hasBazaar(plain) || !PriceManager.hasBazaar(ult)) return plain;
            return ult;
        }
        String id = PriceManager.idForName(name);
        return id != null ? id : name.toUpperCase().replace(' ', '_');
    }

    private static void importLogs() {
        Path dir = Minecraft.getInstance().gameDirectory.toPath().resolve("logs");
        PriceManager.ensureFresh();
        Thread t = new Thread(() -> {
            List<String> rolls = new ArrayList<>();
            try (Stream<Path> files = Files.list(dir)) {
                for (Path p : files.sorted().toList()) {
                    String f = p.getFileName().toString();
                    if (!f.endsWith(".log") && !f.endsWith(".log.gz")) continue;
                    try (InputStream in = f.endsWith(".gz") ? new GZIPInputStream(Files.newInputStream(p)) : Files.newInputStream(p);
                         BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = r.readLine()) != null) {
                            if (!line.contains("You just D")) continue;
                            Matcher m = LOG_CHAT.matcher(line);
                            if (m.find()) rolls.add(StringUtil.stripTrim(m.group(1)));
                        }
                    } catch (Exception e) {
                        TeslaMaps.LOGGER.warn("[Archfiend] could not read {}: {}", f, e.toString());
                    }
                }
            } catch (Exception e) {
                TeslaMaps.LOGGER.warn("[Archfiend] log import failed: {}", e.toString());
            }
            Minecraft.getInstance().execute(() -> {
                tracker.resetTotal();
                tracker.resetSession();
                int n = 0;
                for (String s : rolls) if (roll(s, tracker) != null) n++;
                tracker.save();
                var p = Minecraft.getInstance().player;
                if (p != null && n > 0) p.sendSystemMessage(Component.literal("§d[Archfiend] §7Imported §f" + n
                        + "§7 rolls: " + ItemPrice.signed(tracker.profit(Tracker.View.TOTAL))));
            });
        }, "teslamaps-archfiend-import");
        t.setDaemon(true);
        t.start();
    }

    private static void render(GuiGraphicsExtractor g, DeltaTracker d) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.hud.isHidden()) return;
        if (!cfg().archfiendTrackerEverywhere && System.currentTimeMillis() - lastRoll > 60_000
                && !DungeonManager.isInDungeon() && !SkyblockUtils.getArea().contains("Dungeon Hub")) return;
        tracker.draw(g, mc, hud.x(), hud.y(), hud.scale());
    }
}
