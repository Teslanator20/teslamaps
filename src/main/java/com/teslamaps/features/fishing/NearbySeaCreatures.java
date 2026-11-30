package com.teslamaps.features.fishing;

// Ported from SkyHanni's SeaCreatureFeatures (alertOtherCatches) + MobHealthDisplay, echo counter from GanKura
import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.features.RareSeaCreature;
import com.teslamaps.registry.Feature;
import com.teslamaps.utils.EntityCache;
import com.teslamaps.utils.LoudSound;
import com.teslamaps.utils.SeaCreatureList;
import com.teslamaps.utils.SoundOptions;
import com.teslamaps.utils.StringUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Sea creature nametags near you: a title for other players' rare ones, names + own flag for the Health List HUD. */
public final class NearbySeaCreatures {

    private static final class Tracked {
        final String name;
        final SeaCreatureList.Info info;
        final boolean own;

        Tracked(String name, SeaCreatureList.Info info, boolean own) {
            this.name = name;
            this.info = info;
            this.own = own;
        }
    }

    private static final Pattern HEALTH = Pattern.compile("([\\d.,]+[kKmMbB]?)/([\\d.,]+[kKmMbB]?)[❤\\uE010]");
    private static final long ECHO_MS = 5_000;
    private static final long DEDUPE_MS = 6 * 60_000;

    private static final Map<Integer, Tracked> tracked = new LinkedHashMap<>();
    private static final Set<Integer> ignored = new HashSet<>();
    private static final Map<Integer, Long> alerted = new HashMap<>();
    private static final Map<String, Integer> echo = new HashMap<>();
    private static long echoAt;
    private static long doubleHookAt;
    private static List<String> names = List.of();
    private static int namesSize = -1;
    private static java.lang.ref.WeakReference<net.minecraft.world.level.Level> lastLevel = new java.lang.ref.WeakReference<>(null);
    private static int ticks;

    private NearbySeaCreatures() {}

    private static TeslaMapsConfig cfg() { return TeslaMapsConfig.get(); }

    private static boolean alertOn() { return cfg().rareCatchAlert && cfg().rareCatchAlertOthers; }

    /** Health List HUD (Mob Visuals) wants sea creature names and own/other. */
    private static boolean healthListOn() {
        TeslaMapsConfig c = cfg();
        return c.mobVisuals && c.mobHealthHud && c.mobHealthHudSeaCreatures;
    }

    public static void register() {
        Feature.of("NearbySeaCreatures").section("Fishing")
                .when(() -> alertOn() || healthListOn())
                .tick(NearbySeaCreatures::tick)
                .serverChat(NearbySeaCreatures::onChat);
    }

    /** Sea creature name of that nametag stand, null if it is none. */
    public static String seaCreature(int standId) {
        Tracked t = tracked.get(standId);
        return t == null ? null : t.name;
    }

    /** Caught by you (matched against your catch messages). */
    public static boolean own(int standId) {
        Tracked t = tracked.get(standId);
        return t != null && t.own;
    }

    /** Counts As Rare / the per-creature alert pick. */
    public static boolean countsRare(String name) {
        return cfg().seaCreatureAlert.getOrDefault(name, RareSeaCreature.ruleRare(name));
    }

    private static void onChat(String raw) {
        String t = StringUtil.stripTrim(raw);
        long now = System.currentTimeMillis();
        if (t.startsWith("It's a Double Hook!") || t.equals("Double Hook!")) {
            doubleHookAt = now;
            return;
        }
        String name = SeaCreatureList.nameFor(t);
        if (name == null) return;
        if (now - echoAt > ECHO_MS) echo.clear();
        echo.merge(name, now - doubleHookAt < 2_000 ? 2 : 1, Integer::sum);
        echoAt = now;
        doubleHookAt = 0;
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != lastLevel.get()) {
            lastLevel = new java.lang.ref.WeakReference<>(mc.level);
            tracked.clear();
            ignored.clear();
            alerted.clear();
            echo.clear();
        }
        if (++ticks % 4 != 0) return;
        if (!SeaCreatureList.ready()) return;
        if (namesSize != SeaCreatureList.size()) {
            namesSize = SeaCreatureList.size();
            List<String> n = new ArrayList<>(SeaCreatureList.names());
            n.sort((a, b) -> b.length() - a.length());
            names = n;
        }
        long now = System.currentTimeMillis();
        alerted.values().removeIf(at -> now - at > DEDUPE_MS);

        for (ArmorStand s : EntityCache.namedArmorStands()) {
            int id = s.getId();
            if (s.tickCount < 5 || tracked.containsKey(id) || ignored.contains(id) || s.getCustomName() == null) continue;
            String plain = StringUtil.stripTrim(s.getCustomName().getString());
            if (plain.indexOf('❤') < 0 && plain.indexOf('') < 0) continue;
            String name = match(plain);
            if (name == null) {
                ignored.add(id);
                continue;
            }
            SeaCreatureList.Info info = SeaCreatureList.info(name);
            boolean own = consumeEcho(name, now);
            Tracked t = new Tracked(name, info, own);
            tracked.put(id, t);
            if (!own && info != null && alertOn() && !alerted.containsKey(id) && !hydraSecondHalf(name, plain)) {
                alerted.put(id, now);
                if (countsRare(name)) alert(mc, info);
            }
        }

        for (Iterator<Map.Entry<Integer, Tracked>> it = tracked.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Tracked> e = it.next();
            Entity ent = mc.level.getEntity(e.getKey());
            if (ent == null || ent.isRemoved() || ent.getCustomName() == null) it.remove();
        }
    }

    private static String match(String plain) {
        for (String n : names) if (plain.contains(n)) return n;
        return null;
    }

    private static boolean consumeEcho(String name, long now) {
        if (now - echoAt > ECHO_MS) return false;
        Integer left = echo.get(name);
        if (left == null || left <= 0) return false;
        if (left == 1) echo.remove(name);
        else echo.put(name, left - 1);
        return true;
    }

    // SkyHanni skips the Hydra that splits off at half HP
    private static boolean hydraSecondHalf(String name, String plain) {
        if (!name.equals("Water Hydra")) return false;
        Matcher m = HEALTH.matcher(plain);
        if (!m.find()) return false;
        double cur = parse(m.group(1)), max = parse(m.group(2));
        return max > 0 && Math.abs(cur - max / 2) <= max * 0.01;
    }

    private static void alert(Minecraft mc, SeaCreatureList.Info info) {
        if (mc.player == null) return;
        TeslaMapsConfig c = cfg();
        String title = c.rareCatchName ? info.color() + "§l" + info.name() + " NEARBY!" : info.color() + "§lRARE SEA CREATURE!";
        mc.gui.hud.setTimes(0, 30, 5);
        mc.gui.hud.setTitle(Component.literal(title));
        mc.gui.hud.setSubtitle(Component.literal(""));
        if (c.rareCatchVolume > 0f) LoudSound.play(SoundOptions.resolve(c.rareCatchSound), c.rareCatchVolume, 1.4f);
    }

    private static double parse(String s) {
        try {
            s = s.replace(",", "");
            if (s.isEmpty()) return 0;
            double mult = 1;
            char last = Character.toLowerCase(s.charAt(s.length() - 1));
            if (last == 'k') mult = 1e3;
            else if (last == 'm') mult = 1e6;
            else if (last == 'b') mult = 1e9;
            if (mult != 1) s = s.substring(0, s.length() - 1);
            return Double.parseDouble(s) * mult;
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
