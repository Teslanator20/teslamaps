package com.teslamaps.features.secretsync;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.teslamaps.TeslaMaps;
import com.teslamaps.dungeon.DungeonManager;
import com.teslamaps.map.DungeonRoom;
import com.teslamaps.map.RoomType;
import com.teslamaps.utils.PartyTracker;
import net.minecraft.client.Minecraft;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Listener on NoammAddons' websocket. Their server groups a run by the dungeon_start message, so that
 * one is sent (server id, floor, member names, entrance tile). Room secret counts are never sent.
 */
class NoammBridge {
    private static final String AUTH_URL = "https://api.noamm.org/hypixel/auth";
    private static final String WS_URL = "wss://ws.noamm.org";
    private static final long RETRY_MS = 15 * 60_000;

    private static final SocketClient socket = new SocketClient("NoammSync");
    private static volatile String token;
    private static volatile long tokenExpires;
    private static volatile boolean authBusy;
    private static volatile boolean rejected;
    private static volatile long retryAt;
    private static String startedOn;

    static void tick(String server) {
        if (rejected) return;
        long now = System.currentTimeMillis();
        if (token == null || now > tokenExpires - 60_000) {
            if (!authBusy && now >= retryAt) authenticate();
            return;
        }
        if (!socket.open()) {
            startedOn = null;
            if (!socket.connecting()) {
                String name = Minecraft.getInstance().getUser().getName();
                socket.connect(WS_URL + "?name=" + enc(name) + "&token=" + enc(token),
                        Map.of("User-Agent", ProfileKeyAuth.userAgent()), NoammBridge::onMessage, () -> {});
            }
            return;
        }
        if (!server.equals(startedOn)) sendStart(server);
    }

    static void leave() {
        if (startedOn == null && !socket.open()) return;
        if (startedOn != null) socket.send("{\"type\":\"dungeon_end\"}");
        startedOn = null;
        socket.close();
    }

    private static void sendStart(String server) {
        String floor = DungeonManager.getFloorName();
        if (floor.isEmpty() || "UNKNOWN".equals(floor) || DungeonManager.getGrid() == null) return;
        DungeonRoom entrance = null;
        for (DungeonRoom room : DungeonManager.getGrid().getAllRooms()) {
            if (room.getType() == RoomType.ENTRANCE) entrance = room;
        }
        if (entrance == null) return;
        Minecraft mc = Minecraft.getInstance();
        Set<String> names = new LinkedHashSet<>(PartyTracker.members());
        if (mc.player != null) names.add(mc.player.getGameProfile().name());
        if (names.size() < 2) return;

        JsonArray members = new JsonArray();
        names.forEach(members::add);
        int[] tile = entrance.getPrimaryComponent();
        JsonObject pos = new JsonObject();
        pos.addProperty("first", tile[0] * 2);
        pos.addProperty("second", tile[1] * 2);
        JsonObject o = new JsonObject();
        o.addProperty("type", "dungeon_start");
        o.addProperty("serverId", server);
        o.addProperty("floor", floor);
        o.add("members", members);
        o.add("entrance", pos);
        socket.send(o.toString());
        startedOn = server;
        TeslaMaps.debug("[NoammSync] start {}", o);
    }

    private static void onMessage(String text) {
        JsonObject o = JsonParser.parseString(text).getAsJsonObject();
        String type = o.has("type") ? o.get("type").getAsString() : "";
        if (!"dungeonroomsecrets".equals(type)) {
            TeslaMaps.debug("[NoammSync] {}", text);
            return;
        }
        String room = o.get("room").getAsString();
        int secrets = o.get("secrets").getAsInt();
        Minecraft.getInstance().execute(() -> {
            TeslaMaps.debug("[NoammSync] {} {}", room, secrets);
            SecretSync.applyCount(SecretSync.roomByName(room), secrets);
        });
    }

    private static void authenticate() {
        authBusy = true;
        CompletableFuture.runAsync(() -> {
            try {
                ProfileKeyAuth.Token t = ProfileKeyAuth.fetch(AUTH_URL, false);
                token = t.token();
                tokenExpires = t.expiresAt();
                TeslaMaps.LOGGER.info("[NoammSync] authenticated");
            } catch (ProfileKeyAuth.Refused e) {
                TeslaMaps.LOGGER.warn("[NoammSync] auth refused {}", e.getMessage());
                if (e.status >= 400 && e.status < 500) rejected = true;
                retryAt = System.currentTimeMillis() + RETRY_MS;
            } catch (Exception e) {
                TeslaMaps.LOGGER.warn("[NoammSync] auth failed: {}", e.toString());
                retryAt = System.currentTimeMillis() + RETRY_MS;
            } finally {
                authBusy = false;
            }
        });
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
