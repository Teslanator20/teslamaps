package com.teslamaps.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.teslamaps.TeslaMaps;
import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.registry.Feature;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Current mayor, minister and perks from the keyless election resource.
 * Ported from Skyblocker's MayorUtils / Devonian's MayorApi: refetch every 20 min, and
 * clear everything the moment a new mayor is elected so an outgoing Paul never counts.
 */
public final class ElectionApi {

    private static final String URL = "https://api.hypixel.net/v2/resources/skyblock/election";
    private static final long REFRESH_MS = 20 * 60_000L;
    private static final long RETRY_MS = 5 * 60_000L;
    private static final long SB_EPOCH = 1560275700000L;
    private static final long YEAR_MS = 446400000L;
    private static final long ELECTION_END_MS = 105600000L;

    private static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    private static volatile String mayor = "";
    private static volatile String minister = "";
    private static volatile Set<String> perks = Set.of();
    private static volatile boolean loaded = false;

    public record Perk(String name, String description, boolean minister) {}
    public record Person(String name, java.util.List<Perk> perks) {}

    private static volatile Person mayorFull = null;
    private static volatile Person ministerFull = null;
    private static volatile java.util.List<Person> candidates = java.util.List.of();
    private static volatile boolean fetching = false;
    private static volatile long nextFetch = 0L;
    private static long clearAt = 0L;
    private static volatile String staleMayor = "";
    private static volatile long staleUntil = 0L;

    public static final java.util.Map<String, String> PERK_MAYOR = perkMayors();

    private static java.util.Map<String, String> perkMayors() {
        java.util.Map<String, String> m = new java.util.HashMap<>();
        String[][] t = {
                {"Aatrox", "SLASHED Pricing", "Slayer XP Buff", "Pathfinder"},
                {"Cole", "Prospection", "Mining XP Buff", "Mining Fiesta", "Molten Forge"},
                {"Diana", "Huntress' Intuition", "Mythological Ritual", "Pet XP Buff", "Sharing is Caring"},
                {"Diaz", "Volume Trading", "Shopping Spree", "Stock Exchange", "Long Term Investment"},
                {"Finnegan", "Pelt-pocalypse", "Grand Feast", "GOATed", "Blooming Business", "Pest Eradicator"},
                {"Foxy", "Sweet Benevolence", "A Time for Giving", "Chivalrous Carnival", "Extra Event"},
                {"Marina", "Fishing XP Buff", "Luck of the Sea 2.0", "Fishing Festival", "Double Trouble"},
                {"Paul", "Marauder", "EZPZ", "Benediction"},
                {"Scorpius", "Bribe", "Darker Auctions"},
                {"Derpy", "TURBO MINIONS!!!", "QUAD TAXES!!!", "DOUBLE MOBS HP!!!", "MOAR SKILLZ!!!"},
                {"Aura", "Fundraising", "Minion Union", "Universal Income", "Work Better", "Work Harder", "Work Smarter"}};
        for (String[] row : t) for (int i = 1; i < row.length; i++) m.put(row[i], row[0]);
        return m;
    }

    private ElectionApi() {}

    public static void register() {
        Feature.of("ElectionApi").when(ElectionApi::wanted).tick(ElectionApi::tick);
    }

    private static boolean wanted() {
        TeslaMapsConfig c = TeslaMapsConfig.get();
        return c.paulAutoDetect || c.witherDragonPaulAuto || (c.petOverlay && c.section("Skills")) || c.mayorOverlay
                || (c.skillTracker && c.skillTrackerSlayerStats);
    }

    private static void tick() {
        long now = System.currentTimeMillis();
        if (clearAt == 0L) clearAt = nextElectionEnd(now);
        if (now >= clearAt) {
            staleMayor = mayor;
            staleUntil = now + 30 * 60_000L;
            mayor = "";
            minister = "";
            perks = Set.of();
            mayorFull = null;
            ministerFull = null;
            candidates = java.util.List.of();
            loaded = false;
            clearAt = nextElectionEnd(now + 60_000L);
            nextFetch = now + 60_000L;
            TeslaMaps.LOGGER.info("[Election] new mayor elected, perks cleared until the next fetch");
        }
        if (fetching || now < nextFetch) return;
        fetch();
    }

    public static void refresh() {
        nextFetch = 0L;
        if (!fetching) fetch();
    }

    private static void fetch() {
        fetching = true;
        nextFetch = System.currentTimeMillis() + REFRESH_MS;
        CompletableFuture<HttpResponse<String>> call;
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(URL)).timeout(Duration.ofSeconds(15)).GET().build();
            call = CLIENT.sendAsync(req, HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) {
            call = CompletableFuture.failedFuture(e);
        }
        call.whenComplete((resp, err) -> {
            try {
                if (err != null) throw err instanceof java.util.concurrent.CompletionException && err.getCause() != null ? err.getCause() : err;
                if (resp.statusCode() != 200) throw new IllegalStateException("HTTP " + resp.statusCode());
                JsonObject root = JsonParser.parseString(resp.body()).getAsJsonObject();
                JsonObject m = root.getAsJsonObject("mayor");
                if (m == null) throw new IllegalStateException("no mayor");
                if (!staleMayor.isEmpty() && staleMayor.equals(str(m, "name")) && System.currentTimeMillis() < staleUntil)
                    throw new IllegalStateException("api still on the old mayor");

                Set<String> p = new HashSet<>();
                addPerks(p, m.getAsJsonArray("perks"));
                String min = "";
                JsonObject mi = m.getAsJsonObject("minister");
                if (mi != null) {
                    min = str(mi, "name");
                    JsonObject mp = mi.getAsJsonObject("perk");
                    if (mp != null) p.add(key(str(mp, "name")));
                }
                mayorFull = new Person(str(m, "name"), perkList(m.getAsJsonArray("perks"), false));
                ministerFull = mi == null ? null : new Person(min, mi.getAsJsonObject("perk") == null ? java.util.List.of()
                        : java.util.List.of(perk(mi.getAsJsonObject("perk"), true)));
                java.util.List<Person> cands = new java.util.ArrayList<>();
                JsonObject cur = root.getAsJsonObject("current");
                JsonArray ca = cur == null ? null : cur.getAsJsonArray("candidates");
                if (ca != null) for (JsonElement e : ca) {
                    if (e.isJsonObject()) cands.add(new Person(str(e.getAsJsonObject(), "name"),
                            perkList(e.getAsJsonObject().getAsJsonArray("perks"), false)));
                }
                candidates = java.util.List.copyOf(cands);
                mayor = str(m, "name");
                minister = min;
                perks = Set.copyOf(p);
                loaded = true;
                TeslaMaps.LOGGER.info("[Election] mayor={} minister={} perks={}", mayor, minister, perks);
            } catch (Throwable e) {
                nextFetch = System.currentTimeMillis() + (System.currentTimeMillis() < staleUntil ? 60_000L : RETRY_MS);
                TeslaMaps.LOGGER.warn("[Election] fetch failed: {}", e.toString());
            } finally {
                fetching = false;
            }
        });
    }

    private static Perk perk(JsonObject o, boolean minister) {
        JsonElement mm = o.get("minister");
        return new Perk(str(o, "name"), str(o, "description"), minister || (mm != null && !mm.isJsonNull() && mm.getAsBoolean()));
    }

    private static java.util.List<Perk> perkList(JsonArray arr, boolean minister) {
        if (arr == null) return java.util.List.of();
        java.util.List<Perk> out = new java.util.ArrayList<>();
        for (JsonElement e : arr) if (e.isJsonObject()) out.add(perk(e.getAsJsonObject(), minister));
        return java.util.List.copyOf(out);
    }

    public static Person mayorFull() { return mayorFull; }
    public static Person ministerFull() { return ministerFull; }
    public static java.util.List<Person> candidates() { return candidates; }

    /** Real time of the next election end. */
    public static long nextMayorAt() {
        return nextElectionEnd(System.currentTimeMillis());
    }

    private static void addPerks(Set<String> out, JsonArray arr) {
        if (arr == null) return;
        for (JsonElement e : arr) {
            if (e.isJsonObject()) out.add(key(str(e.getAsJsonObject(), "name")));
        }
    }

    private static String str(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e == null || e.isJsonNull() ? "" : e.getAsString();
    }

    /** Next "Late Spring 27th" in real time. */
    static long nextElectionEnd(long now) {
        long inYear = Math.floorMod(now - SB_EPOCH, YEAR_MS);
        long until = inYear < ELECTION_END_MS ? ELECTION_END_MS - inYear : YEAR_MS - inYear + ELECTION_END_MS;
        return now + until;
    }

    public static boolean isLoaded() { return loaded; }
    public static String mayor() { return mayor; }
    public static String minister() { return minister; }
    public static Set<String> perks() { return perks; }

    /** Perk name, case-insensitive, from the mayor or the minister. */
    public static boolean hasPerk(String name) {
        if (perks.contains(key(name))) return true;
        TeslaMapsConfig c = TeslaMapsConfig.get();
        if (!"Jerry".equals(mayor) || c.jerryMayorUntil <= System.currentTimeMillis()) return false;
        for (java.util.Map.Entry<String, String> e : PERK_MAYOR.entrySet())
            if (e.getValue().equals(c.jerryMayorName) && key(e.getKey()).equals(key(name))) return true;
        return false;
    }

    // derpy perks end in "!!!"
    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT).replace("!", "").trim();
    }

    /** Paul's +10 score perk, mayor or minister. */
    public static boolean ezpz() {
        return hasPerk("ezpz");
    }

    /** Paul's blessings +25% perk. */
    public static boolean benediction() {
        return hasPerk("benediction");
    }
}
