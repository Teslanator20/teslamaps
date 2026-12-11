package com.teslamaps.features.secretsync;

import com.teslamaps.TeslaMaps;
import com.teslamaps.database.RoomData;
import com.teslamaps.database.RoomDatabase;
import com.teslamaps.utils.HypixelModApi;
import com.teslamaps.utils.PartyTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Read-only listener on Devonian's party websocket. Identity goes through Mojang's joinServer like
 * Devonian does; their server only sees the random id. Joins the party room, never sends secrets.
 */
class DevonianBridge {
    private static final String WS_URL = "ws://wss.docilelm.top/";
    private static final String KEY_NAME = "devonianwebsocket";
    private static final Pattern ROOM_SECRETS = Pattern.compile("^RoomSecrets\\[(\\d+)/(\\d+), (-?\\d+)]$");
    private static final long AUTH_RETRY_MS = 5 * 60_000;

    private static final SocketClient socket = new SocketClient("DevonianSync");
    private static volatile boolean authBusy;
    private static long authRetryAt;
    private static String party;

    static void tick() {
        if (!socket.open()) {
            party = null;
            if (!socket.connecting() && !authBusy && System.currentTimeMillis() >= authRetryAt) connect();
            return;
        }
        String hash = partyHash();
        if (hash == null || hash.equals(party)) return;
        if (party != null) socket.send("PartyLeave");
        socket.send("Party[" + hash + "]");
        party = hash;
        TeslaMaps.debug("[DevonianSync] party {}", hash);
    }

    static void leave() {
        if (party == null && !socket.open()) return;
        if (socket.open()) socket.send("Disconnect");
        party = null;
        socket.close();
    }

    private static void connect() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getUser() == null) return;
        UUID self = mc.player.getUUID();
        String name = mc.getUser().getName();
        String token = mc.getUser().getAccessToken();
        String r = UUID.randomUUID().toString();
        authBusy = true;
        CompletableFuture.runAsync(() -> {
            try {
                MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
                String serverId = new BigInteger(1, sha1.digest((KEY_NAME + r).getBytes(StandardCharsets.UTF_8))).toString(16);
                mc.services().sessionService().joinServer(self, token, serverId);
                socket.connect(WS_URL, Map.of(), DevonianBridge::onMessage,
                        () -> socket.send("Authenticate[" + name + ", " + r + "]"));
            } catch (Exception e) {
                TeslaMaps.LOGGER.warn("[DevonianSync] auth failed: {}", e.toString());
                authRetryAt = System.currentTimeMillis() + AUTH_RETRY_MS;
            } finally {
                authBusy = false;
            }
        });
    }

    /** sha256 of the sorted party uuids, same as Devonian's Party.partyHash. */
    private static String partyHash() {
        List<UUID> ids = new ArrayList<>(HypixelModApi.partyUuids());
        if (ids.isEmpty()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.getConnection() == null || PartyTracker.members().isEmpty()) return null;
            for (String n : PartyTracker.members()) {
                PlayerInfo info = mc.getConnection().getPlayerInfo(n);
                if (info == null) return null;
                ids.add(info.getProfile().id());
            }
            if (mc.player != null && !ids.contains(mc.player.getUUID())) ids.add(mc.player.getUUID());
        }
        if (ids.size() < 2) return null;
        String joined = ids.stream().distinct().sorted().map(UUID::toString).collect(Collectors.joining(","));
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(joined.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return null;
        }
    }

    private static void onMessage(String text) {
        if ("3002".equals(text)) {
            Minecraft.getInstance().execute(() -> party = null);
            return;
        }
        Matcher m = ROOM_SECRETS.matcher(text);
        if (!m.matches()) {
            TeslaMaps.debug("[DevonianSync] {}", text);
            return;
        }
        int found = Integer.parseInt(m.group(1));
        int total = Integer.parseInt(m.group(2));
        int id = Integer.parseInt(m.group(3));
        if (id < 0) return;
        Minecraft.getInstance().execute(() -> {
            RoomData data = RoomDatabase.getInstance().findById(id);
            if (data == null) return;
            var room = SecretSync.roomByName(data.getName());
            if (room == null || room.getSecrets() != total) return;
            TeslaMaps.debug("[DevonianSync] {} {}/{}", data.getName(), found, total);
            SecretSync.applyCount(room, found);
        });
    }
}
