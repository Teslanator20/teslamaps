package com.teslamaps.features.secretsync;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.ProfileKeyPair;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.security.Signature;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;

/** Token from a hysky-style auth endpoint: proves the account with the Mojang chat key pair. Blocking. */
final class ProfileKeyAuth {
    static final String MOD_ID = "teslamaps";
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL).build();

    record Token(String token, long expiresAt) {}

    static final class Refused extends Exception {
        final int status;

        Refused(int status, String body) {
            super(status + ": " + body);
            this.status = status;
        }
    }

    private ProfileKeyAuth() {}

    static Token fetch(String url, boolean mimeKey) throws Exception {
        return fetch(url, mimeKey, MOD_ID);
    }

    static Token fetch(String url, boolean mimeKey, String modId) throws Exception {
        Minecraft mc = Minecraft.getInstance();
        ProfileKeyPair keys = mc.getProfileKeyPairManager().prepareKeyPair().get()
                .filter(k -> !k.publicKey().data().hasExpired())
                .orElseThrow(() -> new IllegalStateException("no profile keys"));
        UUID random = UUID.randomUUID();
        byte[] original = ByteBuffer.allocate(16)
                .putLong(random.getMostSignificantBits()).putLong(random.getLeastSignificantBits()).array();
        Signature sig = Signature.getInstance("SHA256withRSA");
        sig.initSign(keys.privateKey());
        sig.update(original);

        JsonObject keyPair = new JsonObject();
        keyPair.addProperty("uuid", mc.getUser().getProfileId().toString());
        keyPair.addProperty("publicKey", (mimeKey ? Base64.getMimeEncoder() : Base64.getEncoder()).encodeToString(keys.publicKey().data().key().getEncoded()));
        keyPair.addProperty("publicKeySignature", Base64.getEncoder().encodeToString(keys.publicKey().data().keySignature()));
        keyPair.addProperty("expiresAt", keys.publicKey().data().expiresAt().toEpochMilli());
        JsonObject signed = new JsonObject();
        signed.addProperty("original", Base64.getEncoder().encodeToString(original));
        signed.addProperty("signed", Base64.getEncoder().encodeToString(sig.sign()));
        JsonObject body = new JsonObject();
        body.add("keyPair", keyPair);
        body.add("signedData", signed);
        body.addProperty("mod", modId);
        body.addProperty("minecraftVersion", version("minecraft"));
        body.addProperty("modVersion", version("teslamaps"));

        HttpResponse<String> response = HTTP.send(HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(15))
                        .header("Content-Type", "application/json")
                        .header("User-Agent", userAgent())
                        .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build(),
                HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) throw new Refused(response.statusCode(), response.body());
        JsonObject info = JsonParser.parseString(response.body()).getAsJsonObject();
        return new Token(info.get("token").getAsString(), info.get("expiresAt").getAsLong());
    }

    static String userAgent() {
        return "TeslaMaps/" + version("teslamaps") + " (" + version("minecraft") + ")";
    }

    static String version(String mod) {
        return FabricLoader.getInstance().getModContainer(mod)
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
    }
}
