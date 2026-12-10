package com.teslamaps.features;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.teslamaps.TeslaMaps;
import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.dungeon.DungeonManager;
import com.teslamaps.map.DoorType;
import com.teslamaps.map.DungeonRoom;
import com.teslamaps.map.RoomType;
import com.teslamaps.player.PlayerTracker;
import com.teslamaps.render.MapRenderer;
import com.teslamaps.scanner.ComponentGrid;
import com.teslamaps.scanner.DoorScanner;
import com.teslamaps.scanner.MapScanner;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public final class LiveMapShare {
    private static final String RPC = "https://sceaxjzzflqcihrcchki.supabase.co/rest/v1/rpc/dungeon_push";
    private static final String APIKEY = "sb_publishable_zJFSpg2f0h_ArG4Y6RyfjQ_vF05zsSI";
    public static final String PAGE = "https://teslanator.com/dungeon/?id=";

    private static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "teslamaps-livemap");
        t.setDaemon(true);
        return t;
    });
    private static final AtomicBoolean busy = new AtomicBoolean();
    private static int ticks;
    private static boolean wasLive;
    private static JsonObject lastMap;
    private static String lastSent;
    private static long backoffUntil;

    private LiveMapShare() {}

    public static String link() {
        ensureId();
        return PAGE + TeslaMapsConfig.get().liveMapId;
    }

    private static void ensureId() {
        TeslaMapsConfig c = TeslaMapsConfig.get();
        if (c.liveMapId == null || !c.liveMapId.matches("[a-z0-9]{8,16}")
                || c.liveMapKey == null || c.liveMapKey.length() < 16) {
            c.liveMapId = random("abcdefghijkmnpqrstuvwxyz23456789", 10);
            c.liveMapKey = random("ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789", 32);
            TeslaMapsConfig.save();
        }
    }

    private static String random(String chars, int n) {
        SecureRandom r = new SecureRandom();
        StringBuilder sb = new StringBuilder(n);
        for (int i = 0; i < n; i++) sb.append(chars.charAt(r.nextInt(chars.length())));
        return sb.toString();
    }

    public static void tick() {
        if (++ticks % 4 != 0) return;
        if (!TeslaMapsConfig.get().liveMapShare) {
            wasLive = false;
            return;
        }
        if (System.currentTimeMillis() < backoffUntil) return;
        boolean in = DungeonManager.isInDungeon();
        JsonObject map;
        if (in) {
            map = snapshot();
            if (map == null) return;
            lastMap = map;
            wasLive = true;
        } else if (wasLive && lastMap != null) {
            map = lastMap.deepCopy();
            map.addProperty("live", false);
            map.remove("players");
            wasLive = false;
        } else {
            return;
        }
        send(map);
    }

    private static JsonObject snapshot() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return null;
        boolean legit = LegitMode.isFiltering();

        JsonObject o = new JsonObject();
        o.addProperty("v", 1);
        o.addProperty("live", true);
        o.addProperty("floor", DungeonManager.getFloorName());
        o.addProperty("start", DungeonManager.getDungeonStartTime());
        o.addProperty("boss", DungeonManager.isInBossArea());
        TeslaMapsConfig cfg = TeslaMapsConfig.get();
        JsonObject st = new JsonObject();
        st.addProperty("bg", hex(TeslaMapsConfig.parseColor(cfg.colorBackground)));
        st.addProperty("room", cfg.mapRoomSize / 28f);
        st.addProperty("door", cfg.mapDoorWidth / 28f);
        st.addProperty("name", cfg.roomNameScale);
        st.addProperty("secret", hex(TeslaMapsConfig.parseColor(cfg.colorSecretCount)));
        st.addProperty("rot", cfg.rotatePlayerHeads);
        st.addProperty("heads", cfg.useHeadsInsteadOfMarkers);
        st.addProperty("border", cfg.mapHeadBorder);
        st.addProperty("pnames", cfg.showPlayerNames);
        st.addProperty("head", cfg.playerHeadScale);
        o.add("style", st);

        JsonArray rooms = new JsonArray();
        for (DungeonRoom r : DungeonManager.getGrid().getAllRooms()) {
            if (!visible(r, legit)) continue;
            JsonObject j = new JsonObject();
            JsonArray comps = new JsonArray();
            for (int[] c : r.getComponents()) {
                JsonArray p = new JsonArray();
                p.add(c[0]);
                p.add(c[1]);
                comps.add(p);
            }
            j.add("c", comps);
            j.addProperty("t", r.getType().name());
            if (r.getName() != null) j.addProperty("n", r.getName());
            j.addProperty("k", r.getCheckmarkState().name());
            j.addProperty("s", r.getSecrets());
            j.addProperty("f", r.getFoundSecrets());
            j.addProperty("col", hex(MapRenderer.getRoomColor(r)));
            j.addProperty("tc", hex(MapRenderer.getTextColor(r)));
            if (r.isIdentified() && MapRenderer.nameVisible(r)) j.addProperty("dn", MapRenderer.getDisplayName(r));
            String sec = secretText(r, cfg);
            if (sec != null) j.addProperty("st", sec);
            rooms.add(j);
        }
        o.add("rooms", rooms);

        JsonArray doors = new JsonArray();
        var grid = DungeonManager.getGrid();
        for (int gx = 0; gx < ComponentGrid.GRID_SIZE; gx++) {
            for (int gz = 0; gz < ComponentGrid.GRID_SIZE; gz++) {
                DungeonRoom a = grid.getRoom(gx, gz);
                if (a == null || !visible(a, legit)) continue;
                for (int d = 0; d < 2; d++) {
                    int nx = d == 0 ? gx + 1 : gx, nz = d == 0 ? gz : gz + 1;
                    DungeonRoom b = grid.getRoom(nx, nz);
                    if (b == null || b == a || !visible(b, legit) || a.getName() == null || b.getName() == null) continue;
                    DoorType t = MapRenderer.doorBetween(gx, gz, nx, nz);
                    if (t == null || t == DoorType.NONE) continue;
                    JsonArray door = new JsonArray();
                    door.add(gx);
                    door.add(gz);
                    door.add(nx);
                    door.add(nz);
                    door.add(t.name());
                    door.add(DoorScanner.isOpened(gx, gz, nx, nz));
                    door.add(hex(MapRenderer.connectionColor(t, a, b, gx, gz, nx, nz)));
                    doors.add(door);
                }
            }
        }
        o.add("doors", doors);

        JsonArray players = new JsonArray();
        players.add(player(mc.player.getName().getString(), PlayerTracker.getLocalClass(), mc.player.getUUID(),
                gridX(mc.player.getX()), gridZ(mc.player.getZ()), mc.player.getYRot() + 180, true));
        List<int[]> mapPositions = MapScanner.getMapPlayerPositions();
        PlayerTracker.DungeonPlayer[] ordered = PlayerTracker.getPlayersOrdered();
        if (ordered == null) ordered = new PlayerTracker.DungeonPlayer[0];
        int idx = 1;
        for (int[] pos : mapPositions) {
            if (pos[3] == 1) continue;
            PlayerTracker.DungeonPlayer dp = null;
            while (idx < ordered.length) {
                dp = ordered[idx++];
                if (dp != null && dp.isAlive()) break;
                dp = null;
            }
            String name = dp != null ? dp.getName() : null;
            String clazz = dp != null ? dp.getDungeonClass() : null;
            Player e = dp != null && dp.getUuid() != null ? mc.level.getPlayerByUUID(dp.getUuid()) : null;
            if (e != null) {
                players.add(player(name, clazz, dp.getUuid(), gridX(e.getX()), gridZ(e.getZ()), e.getYRot() + 180, false));
            } else {
                double[] g = MapScanner.mapToRenderPosition(pos[0], pos[1], 1, 0);
                players.add(player(name, clazz, dp != null ? dp.getUuid() : null, g[0], g[1], pos[2] * 22.5f, false));
            }
        }
        o.add("players", players);
        return o;
    }

    private static boolean visible(DungeonRoom r, boolean legit) {
        if (r.getType() == RoomType.UNKNOWN || "Unknown".equals(r.getName())) return false;
        if (legit && !r.isExplored()) return false;
        return !M4MapMode.hides(r);
    }

    private static double gridX(double x) {
        return (x - ComponentGrid.DUNGEON_MIN_X) / ComponentGrid.TOTAL_SIZE;
    }

    private static double gridZ(double z) {
        return (z - ComponentGrid.DUNGEON_MIN_Z) / ComponentGrid.TOTAL_SIZE;
    }

    private static String hex(int argb) {
        return String.format("#%06x%02x", argb & 0xFFFFFF, (argb >>> 24) & 0xFF);
    }

    private static String secretText(DungeonRoom r, TeslaMapsConfig cfg) {
        if (!cfg.showSecretCount || r.getSecrets() <= 0) return null;
        if (cfg.hideSecretsWhenDone && r.getCheckmarkState() == com.teslamaps.map.CheckmarkState.GREEN) return null;
        if (cfg.hideOneSecretCount && r.getSecrets() == 1) return null;
        return r.getFoundSecrets() >= 0 ? r.getFoundSecrets() + "/" + r.getSecrets() : String.valueOf(r.getSecrets());
    }

    private static JsonObject player(String name, String clazz, java.util.UUID uuid, double x, double z, float rot, boolean self) {
        JsonObject p = new JsonObject();
        if (name != null) p.addProperty("n", name);
        if (clazz != null) p.addProperty("c", clazz);
        if (uuid != null) p.addProperty("u", uuid.toString().replace("-", ""));
        if (clazz != null && !"EMPTY".equals(clazz))
            p.addProperty("cc", hex(com.teslamaps.dungeon.ClassColors.or(clazz, MapRenderer.getDungeonClassColor(clazz))));
        p.addProperty("x", Math.round(x * 1000) / 1000.0);
        p.addProperty("z", Math.round(z * 1000) / 1000.0);
        p.addProperty("r", Math.round(((rot % 360) + 360) % 360));
        if (self) p.addProperty("me", true);
        return p;
    }

    private static void send(JsonObject map) {
        String data = map.toString();
        if (data.equals(lastSent) || !busy.compareAndSet(false, true)) return;
        lastSent = data;
        ensureId();
        TeslaMapsConfig c = TeslaMapsConfig.get();
        JsonObject body = new JsonObject();
        body.addProperty("p_id", c.liveMapId);
        body.addProperty("p_key", c.liveMapKey);
        body.add("p_data", map);
        HttpRequest req = HttpRequest.newBuilder(URI.create(RPC))
                .timeout(Duration.ofSeconds(5))
                .header("apikey", APIKEY)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();
        EXEC.execute(() -> {
            try {
                HttpResponse<String> r = CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
                if (r.statusCode() >= 300) {
                    TeslaMaps.LOGGER.warn("live map push failed: {} {}", r.statusCode(), r.body());
                    backoffUntil = System.currentTimeMillis() + 30_000;
                }
            } catch (Exception e) {
                TeslaMaps.LOGGER.warn("live map push failed: {}", e.toString());
                backoffUntil = System.currentTimeMillis() + 10_000;
                lastSent = null;
            } finally {
                busy.set(false);
            }
        });
    }
}
