package com.teslamaps.features.secretsync;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.teslamaps.TeslaMaps;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.util.Map;

/**
 * Read-only listener on Skyblocker's secret sync websocket. Authenticates under the "Skyblocker"
 * mod id, so only runs when Skyblocker itself is not installed (it would hold that channel). Never publishes.
 */
class HyskyBridge {
    private static final String AUTH_URL = "https://hysky.de/api/aaron/authenticate";
    private static final String WS_URL = "wss://ws.hysky.de";
    private static final String MOD_ID = "Skyblocker";
    private static final long RETRY_MS = 15 * 60_000;
    private static final boolean SKYBLOCKER_LOADED = FabricLoader.getInstance().isModLoaded("skyblocker");

    private static final SocketClient socket = new SocketClient("SkyblockerSync");

    private static volatile String token;
    private static volatile long tokenExpires;
    private static volatile boolean authBusy;
    private static volatile boolean rejected;
    private static volatile long retryAt;
    private static String subscribed;

    static void tick(String server) {
        if (rejected || SKYBLOCKER_LOADED) return;
        long now = System.currentTimeMillis();
        if (token == null || now > tokenExpires - 60_000) {
            if (!authBusy && now >= retryAt) authenticate();
            return;
        }
        if (!socket.open()) {
            subscribed = null;
            if (!socket.connecting()) {
                socket.connect(WS_URL, Map.of("Authorization", "Bearer " + token, "User-Agent", ProfileKeyAuth.userAgent()),
                        HyskyBridge::onMessage, () -> {});
            }
            return;
        }
        if (!server.equals(subscribed)) {
            if (subscribed != null) socket.send(payload("unsubscribe", subscribed));
            socket.send(payload("subscribe", server));
            subscribed = server;
            TeslaMaps.debug("[SkyblockerSync] subscribed {}", server);
        }
    }

    static void leave() {
        if (subscribed == null && !socket.open()) return;
        if (subscribed != null) socket.send(payload("unsubscribe", subscribed));
        subscribed = null;
        socket.close();
    }

    private static String payload(String type, String server) {
        JsonObject o = new JsonObject();
        o.addProperty("type", type);
        o.addProperty("service", "DUNGEON_SECRETS");
        o.addProperty("serverId", server);
        return o.toString();
    }

    private static void onMessage(String text) {
        JsonObject o = JsonParser.parseString(text).getAsJsonObject();
        if (!"response".equals(o.has("type") ? o.get("type").getAsString() : null)) {
            TeslaMaps.debug("[SkyblockerSync] {}", text);
            return;
        }
        if (!o.has("message") || !o.get("message").isJsonObject()) return;
        JsonObject msg = o.getAsJsonObject("message");
        Minecraft.getInstance().execute(() -> SecretSync.handle(msg, "skyblocker"));
    }

    private static void authenticate() {
        authBusy = true;
        java.util.concurrent.CompletableFuture.runAsync(() -> {
            try {
                ProfileKeyAuth.Token t = ProfileKeyAuth.fetch(AUTH_URL, true, MOD_ID);
                token = t.token();
                tokenExpires = t.expiresAt();
                TeslaMaps.LOGGER.info("[SkyblockerSync] authenticated");
            } catch (ProfileKeyAuth.Refused e) {
                TeslaMaps.LOGGER.warn("[SkyblockerSync] auth refused {}", e.getMessage());
                if (e.status >= 400 && e.status < 500) rejected = true;
                retryAt = System.currentTimeMillis() + RETRY_MS;
            } catch (Exception e) {
                TeslaMaps.LOGGER.warn("[SkyblockerSync] auth failed: {}", e.toString());
                retryAt = System.currentTimeMillis() + RETRY_MS;
            } finally {
                authBusy = false;
            }
        });
    }
}
