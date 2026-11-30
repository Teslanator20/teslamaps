package com.teslamaps.features;

import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.dungeon.DungeonManager;
import com.teslamaps.esp.DoorRoute;
import com.teslamaps.map.DungeonRoom;
import com.teslamaps.map.RoomType;
import com.teslamaps.registry.Feature;
import com.teslamaps.render.MapTexture;
import com.teslamaps.utils.StringUtil;
import com.teslamaps.utils.ServerTickTimer;
import com.teslamaps.render.EspStyle;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/** F4/M4: map shows only the blood rush until blood opens, then everything but traps and puzzles. */
public class M4MapMode {

    // grid cells of the rush rooms; cells, not room objects, so a rescan cannot drop them
    private static final Set<Integer> route = new java.util.HashSet<>();
    private static boolean bloodOpen = false;
    private static int ticks = 0;
    private static int lastState = 0;
    private static final List<AABB> doors = new ArrayList<>();
    private static final Pattern COMBO = Pattern.compile("^\\+(\\d+) Kill Combo");
    private static final String THORN = "[BOSS] Thorn: Welcome Adventurers! I am Thorn, the Spirit! And host of the Vegan Trials!";
    private static final int RUN_SECONDS = 330;
    private static int combo = 0;
    private static long bossTick = -1;
    private static boolean focusNow = false, hyperNow = false;
    private static long explosiveUsed = 0, explosiveReady = 0, explosiveCd = 22_000;
    private static final long GYRO_CD = 30_000;
    private static long gyroAt = 0, gyroSeen = 0;
    private static final Pattern ON_COOLDOWN = Pattern.compile("^This ability is on cooldown for (\\d+)s\\.$");
    /** Line prefixes the skill tracker swaps for a small item icon. */
    public static final char ICON_GYRO = '', ICON_TNT = '';

    private static TeslaMapsConfig cfg() { return TeslaMapsConfig.get(); }

    public static void register() {
        Feature.of("M4MapMode").section("Map").when(() -> cfg().m4MapMode)
                .tick(M4MapMode::tick)
                .serverChat(M4MapMode::onChat)
                .config("Map", b -> {
                    b.label("M4 Mode");
                    b.toggle("M4 Mode", () -> cfg().m4MapMode, v -> {
                                cfg().m4MapMode = v;
                                MapTexture.invalidate();
                            })
                            .desc("F4 / M4 only: map shows just the blood rush rooms")
                            .tags("m4", "f4", "thorn", "blood rush", "hide rooms");
                    b.toggle("  Door ESP (rooms worth doing)", () -> cfg().m4DoorEsp, v -> cfg().m4DoorEsp = v).legit()
                            .desc("After blood opens: marks doors that lead to rooms worth doing");
                    b.color("    Door Color", () -> cfg().m4DoorEspColor, v -> cfg().m4DoorEspColor = v);
                    b.slider("    Max Distance", 10f, 100f, () -> (float) cfg().m4DoorEspRange, v -> cfg().m4DoorEspRange = Math.round(v), 0);
                    b.toggle("  Focus Mode", () -> cfg().m4FocusMode, v -> cfg().m4FocusMode = v)
                            .desc("F4 / M4: hides damage numbers and every particle");
                    b.toggle("  Hyper Focus Mode", () -> cfg().m4HyperFocus, v -> cfg().m4HyperFocus = v)
                            .desc("Focus Mode, plus in the boss every entity but arrows is hidden");
                });
        Feature.of("M4DoorEsp").section("Map").legit().when(() -> cfg().m4MapMode && cfg().m4DoorEsp && active())
                .world(M4MapMode::renderDoors);
    }

    private static void onChat(String raw) {
        String s = StringUtil.strip(raw).trim();
        if (s.equals("The BLOOD DOOR has been opened!")) bloodOpen = true;
        else if (s.equals("Starting in 1 second.")) { combo = 0; bossTick = -1; }
        else if (s.equals(THORN)) bossTick = ServerTickTimer.now();
        else if (s.startsWith("Your Kill Combo has expired!")) combo = 0;
        else if (ON_COOLDOWN.matcher(s).matches() && holdingGyro()) {
            Matcher m = ON_COOLDOWN.matcher(s);
            if (m.matches()) gyroAt = System.currentTimeMillis() - GYRO_CD + Long.parseLong(m.group(1)) * 1000;
        }
        else if (s.equals("Used Explosive Shot!")) { explosiveUsed = System.currentTimeMillis(); explosiveReady = 0; }
        else if (s.equals("Explosive Shot is now available!")) {
            explosiveReady = System.currentTimeMillis();
            long cd = explosiveReady - explosiveUsed;
            if (explosiveUsed > 0 && cd > 3_000 && cd < 120_000) explosiveCd = cd;
        }
        else {
            Matcher m = COMBO.matcher(s);
            if (m.find()) combo = Integer.parseInt(m.group(1));
        }
    }

    /** "Combo: 40", "50+" from 50 on; null without a combo. */
    public static String comboLine() {
        if (!cfg().m4MapMode || combo <= 0) return null;
        return "§7Combo: §e" + (combo >= 50 ? "50+" : String.valueOf(combo));
    }

    /** Seconds left of the 330s after boss entry, null outside that window. */
    public static String nextRunLine() {
        if (!cfg().m4MapMode || bossTick < 0) return null;
        long left = RUN_SECONDS - (ServerTickTimer.now() - bossTick) / 20;
        if (left < -60) return null;
        if (left <= 0) return "§7Next Run: §a§lGO";
        return "§7Next Run: " + (left <= 10 ? "§c" : left <= 60 ? "§e" : "§f") + left + "s";
    }

    /** Action bar, main thread: "-1,200 Mana (Gravity Storm)" marks a cast. */
    public static void onActionBar(String raw) {
        if (!cfg().m4MapMode || !raw.contains("(Gravity Storm)")) return;
        if (!StringUtil.strip(raw).contains(" Mana (Gravity Storm)")) return;
        long now = System.currentTimeMillis();
        if (now - gyroSeen > 2500) gyroAt = now;
        gyroSeen = now;
    }

    private static boolean holdingGyro() {
        var p = net.minecraft.client.Minecraft.getInstance().player;
        return p != null && "GYROKINETIC_WAND".equals(com.teslamaps.utils.ItemUtil.skyblockId(p.getMainHandItem()));
    }

    public static String gyroLine() {
        if (!cfg().m4MapMode) return null;
        long left = AbilityCooldowns.leftMs("GYROKINETIC_WAND");
        if (gyroAt > 0) left = Math.max(left, gyroAt + GYRO_CD - System.currentTimeMillis());
        if (left < 0 && gyroAt == 0) return null;
        return ICON_GYRO + (left <= 0 ? "§a✔" : "§c" + (left + 999) / 1000 + "s");
    }

    public static String explosiveLine() {
        if (!cfg().m4MapMode || explosiveUsed == 0) return null;
        long left = explosiveReady > 0 ? 0 : explosiveUsed + explosiveCd - System.currentTimeMillis();
        return ICON_TNT + (left <= 0 ? "§a✔" : "§c" + (left + 999) / 1000 + "s");
    }

    private static boolean wanted(DungeonRoom r) {
        if (r.getType() == RoomType.TRAP) return false;
        if (r.getType() == RoomType.PUZZLE) return "Three Weirdos".equalsIgnoreCase(r.getName());
        return r.getType() != RoomType.UNKNOWN;
    }

    private static boolean done(DungeonRoom r) {
        return r.getCheckmarkState() == com.teslamaps.map.CheckmarkState.WHITE
                || r.getCheckmarkState() == com.teslamaps.map.CheckmarkState.GREEN;
    }

    // no room left but blood: the doors lead there (boss portal)
    private static boolean anyLeft = true;
    private static DungeonRoom doorRoom = null;

    private static boolean passable(DoorRoute.Door d, net.minecraft.client.multiplayer.ClientLevel level) {
        if (d.type() != com.teslamaps.map.DoorType.WITHER && d.type() != com.teslamaps.map.DoorType.BLOOD) return true;
        return level.getBlockState(net.minecraft.core.BlockPos.containing(d.x(), 69, d.z())).isAir();
    }

    /** Something still worth doing behind this room, walking only through rooms you would enter. */
    private static boolean useful(DungeonRoom room, java.util.Map<DungeonRoom, java.util.List<DoorRoute.Door>> adj,
                                  Set<DungeonRoom> seen, net.minecraft.client.multiplayer.ClientLevel level) {
        if (!wanted(room)) return false;
        // fairy: never a goal, but a way through
        if (room.getType() != RoomType.FAIRY) {
            if (room.getType() == RoomType.BLOOD && (!done(room) || !anyLeft)) return true;
            if (!done(room) && room.getType() != RoomType.ENTRANCE) return true;
        }
        for (DoorRoute.Door d : adj.getOrDefault(room, java.util.List.of())) {
            DungeonRoom next = d.a() == room ? d.b() : d.a();
            if (!passable(d, level) || !seen.add(next)) continue;
            if (useful(next, adj, seen, level)) return true;
        }
        return false;
    }

    // after blood: every door of the room you stand in with something still to do behind it
    private static void buildDoors() {
        doors.clear();
        if (!cfg().m4DoorEsp || !active() || !bloodOpen) return;
        DungeonRoom current = DungeonManager.getCurrentRoom();
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (current == null || mc.level == null) return;
        java.util.List<DoorRoute.Door> all = DoorRoute.allDoors();
        java.util.Map<DungeonRoom, java.util.List<DoorRoute.Door>> adj = new IdentityHashMap<>();
        for (DoorRoute.Door d : all) {
            adj.computeIfAbsent(d.a(), k -> new java.util.ArrayList<>()).add(d);
            adj.computeIfAbsent(d.b(), k -> new java.util.ArrayList<>()).add(d);
        }
        // only rooms you can actually walk to count; one behind a closed wither door would block the blood way forever
        anyLeft = false;
        Set<DungeonRoom> reach = Collections.newSetFromMap(new IdentityHashMap<>());
        java.util.ArrayDeque<DungeonRoom> queue = new java.util.ArrayDeque<>();
        reach.add(current);
        queue.add(current);
        while (!queue.isEmpty() && !anyLeft) {
            DungeonRoom r = queue.poll();
            for (DoorRoute.Door d : adj.getOrDefault(r, java.util.List.of())) {
                DungeonRoom n = d.a() == r ? d.b() : d.a();
                if (!passable(d, mc.level) || !wanted(n) || !reach.add(n)) continue;
                RoomType t = n.getType();
                if (t != RoomType.BLOOD && t != RoomType.ENTRANCE && t != RoomType.FAIRY && !done(n)) { anyLeft = true; break; }
                queue.add(n);
            }
        }
        if (!anyLeft) {
            RoomType t = current.getType();
            anyLeft = t != RoomType.BLOOD && t != RoomType.ENTRANCE && t != RoomType.FAIRY && wanted(current) && !done(current);
        }
        for (DoorRoute.Door d : adj.getOrDefault(current, java.util.List.of())) {
            if (!passable(d, mc.level)) continue;
            DungeonRoom other = d.a() == current ? d.b() : d.a();
            Set<DungeonRoom> seen = Collections.newSetFromMap(new IdentityHashMap<>());
            seen.add(current);
            seen.add(other);
            if (!useful(other, adj, seen, mc.level)) continue;
            doors.add(DoorRoute.slab(d));
            // the room behind is only a way through: show its onward door too
            if (!done(other) && other.getType() != RoomType.FAIRY) continue;
            for (DoorRoute.Door e : adj.getOrDefault(other, java.util.List.of())) {
                if (e == d || !passable(e, mc.level)) continue;
                DungeonRoom next = e.a() == other ? e.b() : e.a();
                if (next == current) continue;
                Set<DungeonRoom> seen2 = Collections.newSetFromMap(new IdentityHashMap<>());
                seen2.add(current);
                seen2.add(other);
                seen2.add(next);
                if (useful(next, adj, seen2, mc.level)) doors.add(DoorRoute.slab(e));
            }
        }
    }

    // same look as the fairy door: soft fill plus outline
    private static void renderDoors(PoseStack pose, Vec3 cam) {
        if (doors.isEmpty()) return;
        int rgb = TeslaMapsConfig.parseColor(cfg().m4DoorEspColor) & 0xFFFFFF;
        double max = cfg().m4DoorEspRange;
        for (AABB box : doors) {
            if (box.getCenter().distanceToSqr(cam) > max * max) continue;
            com.teslamaps.render.ESPRenderer.drawFilledBox(pose, box, 0x40000000 | rgb, cam);
            com.teslamaps.render.ESPRenderer.drawBoxOutline(pose, box, 0xB0000000 | rgb, 2.0f, cam);
        }
    }

    private static void tick() {
        boolean on = DungeonManager.isInDungeon() && active();
        hyperNow = on && cfg().m4HyperFocus && DungeonManager.isInBossArea();
        focusNow = on && (cfg().m4FocusMode || cfg().m4HyperFocus);
        if (!DungeonManager.isInDungeon()) {
            bloodOpen = false;
            route.clear();
            doors.clear();
            return;
        }
        DungeonRoom cur = DungeonManager.getCurrentRoom();
        if (cur != doorRoom || ticks % 2 == 0) {
            doorRoom = cur;
            buildDoors();
        }
        if (ticks++ % 10 != 0) return;
        buildRoute();
        int state = route.size() * 31 + (bloodOpen ? 1 : 0) + (active() ? 2 : 0);
        if (state != lastState) {
            lastState = state;
            MapTexture.invalidate();
        }
    }

    // recomputed while doors get scanned; a failed pass keeps the last good route.
    // The rush always runs through the fairy room: entrance -> fairy -> blood.
    private static void buildRoute() {
        DungeonRoom entrance = null, blood = null, fairy = null;
        for (DungeonRoom r : DungeonManager.getGrid().getAllRooms()) {
            if (r.getType() == RoomType.ENTRANCE) entrance = r;
            else if (r.getType() == RoomType.BLOOD) blood = r;
            else if (r.getType() == RoomType.FAIRY) fairy = r;
        }
        if (entrance == null || blood == null) return;
        java.util.List<DungeonRoom> path;
        if (fairy != null) {
            java.util.List<DungeonRoom> a = path(entrance, fairy), b = path(fairy, blood);
            if (a == null || b == null) return;
            path = new java.util.ArrayList<>(a);
            path.addAll(b);
        } else {
            path = path(entrance, blood);
            if (path == null) return;
        }
        route.clear();
        for (DungeonRoom room : path) for (int[] c : room.getComponents()) route.add(c[0] * 64 + c[1]);
    }

    /** Rooms from one room to another over the scanned doors, both ends included; null when not connected. */
    private static java.util.List<DungeonRoom> path(DungeonRoom from, DungeonRoom to) {
        java.util.List<DungeonRoom> out = new java.util.ArrayList<>();
        out.add(to);
        DungeonRoom r = to;
        for (int i = 0; i < 36 && r != from; i++) {
            DoorRoute.Door d = DoorRoute.doorToward(from, r);
            if (d == null) return null;
            r = d.a();
            out.add(r);
        }
        return r == from ? out : null;
    }

    private static boolean onRoute(DungeonRoom room) {
        for (int[] c : room.getComponents()) if (route.contains(c[0] * 64 + c[1])) return true;
        return false;
    }

    static boolean active() {
        return cfg().m4MapMode && cfg().section("Map") && DungeonManager.getCurrentFloor().getLevel() == 4;
    }

    /** Damage numbers and particles off. */
    public static boolean focus() {
        return focusNow;
    }

    /** Boss: everything but arrows and the own player stays unrendered. */
    public static boolean hyperHides(net.minecraft.world.entity.Entity e) {
        return hyperNow && !(e instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow)
                && e != net.minecraft.client.Minecraft.getInstance().player;
    }

    /** True when the map should leave this room out. */
    public static boolean hides(DungeonRoom room) {
        if (!active()) return false;
        if (!bloodOpen) return !route.isEmpty() && !onRoute(room) && !room.isExplored();
        return room.getType() == RoomType.TRAP
                || room.getType() == RoomType.PUZZLE && !"Three Weirdos".equalsIgnoreCase(room.getName());
    }
}
