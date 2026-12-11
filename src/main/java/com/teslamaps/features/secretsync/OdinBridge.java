package com.teslamaps.features.secretsync;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.teslamaps.TeslaMaps;
import com.teslamaps.utils.ScoreboardUtils;
import com.teslamaps.utils.StringUtil;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Read-only listener on Odin's dungeon sync socket, one channel per scoreboard lobby id. Never sends. */
class OdinBridge {
    private static final String WS_URL = "wss://ws.odtheking.com/";
    private static final Pattern LOBBY = Pattern.compile("\\d\\d/\\d\\d/\\d\\d (\\w{1,6})");

    private static final SocketClient socket = new SocketClient("OdinSync");
    private static String lobby;

    static void tick() {
        String id = lobbyId();
        if (id == null) return;
        if (socket.open() && id.equals(lobby)) return;
        if (socket.open()) socket.close();
        if (socket.connecting()) return;
        lobby = id;
        socket.connect(WS_URL + id, Map.of("X-Mod-Version", "TeslaMaps/" + version()), OdinBridge::onMessage,
                () -> TeslaMaps.debug("[OdinSync] joined {}", id));
    }

    static void leave() {
        if (lobby == null && !socket.open()) return;
        lobby = null;
        socket.close();
    }

    private static String lobbyId() {
        for (String line : ScoreboardUtils.getScoreboardLines()) {
            Matcher m = LOBBY.matcher(StringUtil.strip(line));
            if (m.find()) return m.group(1);
        }
        return null;
    }

    private static void onMessage(String text) {
        JsonObject o = JsonParser.parseString(text).getAsJsonObject();
        if (!o.has("playerName") || !o.has("roomName") || !o.has("foundSecrets") || o.get("foundSecrets").isJsonNull()) return;
        String name = o.get("playerName").getAsString();
        String room = o.get("roomName").getAsString();
        int found = o.get("foundSecrets").getAsInt();
        Minecraft.getInstance().execute(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.getConnection() == null) return;
            PlayerInfo info = mc.getConnection().getPlayerInfo(name);
            if (info == null) return;
            JsonObject msg = new JsonObject();
            msg.addProperty("type", "room_secret_count");
            msg.addProperty("uuid", info.getProfile().id().toString());
            msg.addProperty("room", room);
            msg.addProperty("secretCount", found);
            SecretSync.handle(msg, "odin");
        });
    }

    private static String version() {
        return FabricLoader.getInstance().getModContainer("teslamaps")
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
    }
}
