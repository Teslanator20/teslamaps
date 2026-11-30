package com.teslamaps.features.bazaar;

// Ported from Skysoft's BazaarTrackerHud / Alerts / Chat / Parsing, trimmed to one class
import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.config.TeslaMapsConfig.BzTrackedOrder;
import com.teslamaps.features.croesus.PriceManager;
import com.teslamaps.features.hud.TextHud;
import com.teslamaps.registry.Feature;
import com.teslamaps.registry.HudEditElement;
import com.teslamaps.utils.ItemUtil;
import com.teslamaps.utils.SbProfile;
import com.teslamaps.utils.SkyblockItems;
import com.teslamaps.utils.StringUtil;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class BazaarOrderTracker {

    enum Status {
        COMPETITIVE("§a"), MATCHED("§e"), OUTBID("§c"), UNDERCUT("§6"), FILLED("§b"), UNKNOWN("§8");
        final String color;
        Status(String color) { this.color = color; }
        boolean warning() { return this == OUTBID || this == UNDERCUT || this == MATCHED; }
    }

    private static final Pattern TITLE = Pattern.compile("(?:Your|Co-op) Bazaar Orders");
    public static final Pattern HEADER = Pattern.compile("^(BUY|SELL) (.+)$");
    public static final Pattern AMOUNT = Pattern.compile("^(?:Order|Offer) amount: ([\\d,]+)x");
    private static final Pattern FILLED = Pattern.compile("^Filled: ([\\d,.kKmM]+)/([\\d,.kKmM]+)(?: (\\S+))?");
    public static final Pattern PRICE = Pattern.compile("^Price per unit: ([\\d,.]+) coins");
    private static final Pattern OWNER = Pattern.compile("^By: (?:\\[[^]]+] )*(\\w{1,16})$");

    /** Order lore "By: [RANK] name": true = someone else's order, false = yours, null = not a By line. */
    public static Boolean foreignOwner(String line, String own) {
        Matcher m = OWNER.matcher(StringUtil.stripTrim(line));
        if (!m.find()) return null;
        String name = m.group(1);
        return !(name.equalsIgnoreCase(own) || name.equalsIgnoreCase("You"));
    }

    private static final Pattern BUY_SETUP = Pattern.compile("^\\[Bazaar] Buy Order Setup! ([\\d,]+)x (.+) for ([\\d,.]+) coins\\.$");
    private static final Pattern SELL_SETUP = Pattern.compile("^\\[Bazaar] Sell Offer Setup! ([\\d,]+)x (.+) for ([\\d,.]+) coins\\.$");
    private static final Pattern FLIPPED = Pattern.compile("^\\[Bazaar] Order Flipped! ([\\d,]+)x (.+) for ([\\d,.]+) coins of total expected profit\\.$");
    private static final Pattern BUY_CANCEL = Pattern.compile("^(?:\\[Bazaar] )?Cancelled! Refunded ([\\d,.]+) coins from cancelling Buy Order!$", Pattern.CASE_INSENSITIVE);
    private static final Pattern SELL_CANCEL = Pattern.compile("^(?:\\[Bazaar] )?Cancelled! Refunded ([\\d,]+)x (.+) from cancelling sell offer!$", Pattern.CASE_INSENSITIVE);
    private static final Pattern BUY_CLAIM = Pattern.compile("^\\[Bazaar] Claimed ([\\d,]+)x (.+) worth ([\\d,.]+) coins bought for ([\\d,.]+) each!$");
    private static final Pattern SELL_CLAIM = Pattern.compile("^\\[Bazaar] Claimed ([\\d,.]+) coins from selling ([\\d,]+)x (.+) at ([\\d,.]+) each!$");
    private static final Pattern WAS_FILLED = Pattern.compile("^\\[Bazaar] Your (Buy Order|Sell Offer) for ([\\d,]+)x (.+) was filled!$");

    private static final long OUTBID_COOLDOWN_MS = 60_000;
    private static final double EPSILON = 0.05;
    private static final long MARKET_INTERVAL_MS = 20_000;
    private static final List<String> SAMPLE = List.of("§e§lBazaar Orders",
            "§bBUY §e640x §fEnchanted Diamond §7@ §6172k §8(120/640) §aCOMPETITIVE",
            "§dSELL §e64x §fBooster Cookie §7@ §63.1M §8(0/64) §cUNDERCUT");

    private static HudEditElement hud;
    private static List<String> lines = List.of();
    private static int width;
    private static int ticks;
    private static Screen scanned;
    private static int screenTicks;
    private static final Map<String, Status> lastStatus = new HashMap<>();
    private static final Map<String, Long> lastOutbidSound = new HashMap<>();
    // product id -> {price, amount, orders} of the best buy order / sell offer
    private static volatile Map<String, double[]> topBuy = Map.of(), topSell = Map.of();
    private static volatile long marketUpdated, marketFetched;
    private static volatile boolean fetching;
    private static long lastMarketFetch;
    private static double confirmPrice;
    private static boolean confirmBuy;
    private static long confirmAt;

    /** Last order clicked in the orders menu, so a cancel line knows the item. */
    public static String lastClickedItem;
    public static boolean lastClickedBuy;

    private BazaarOrderTracker() {}

    private static TeslaMapsConfig cfg() { return TeslaMapsConfig.get(); }

    public static void register() {
        hud = HudEditElement.of("bzTracker", "Bazaar Order Tracker")
                .enabled(() -> cfg().bzTracker)
                .size(() -> lines.isEmpty() ? TextHud.width(SAMPLE) : width,
                        () -> TextHud.height(lines.isEmpty() ? SAMPLE.size() : lines.size()))
                .preview((g, mc, x, y, s) -> TextHud.draw(g, mc, x, y, s, lines.isEmpty() ? SAMPLE : lines,
                        lines.isEmpty() ? TextHud.width(SAMPLE) : width));
        Feature.of("BazaarOrderTracker").section("Inventory").when(() -> cfg().bzTracker)
                .tick(BazaarOrderTracker::tick)
                .serverChat(BazaarOrderTracker::onChat)
                .hudForeground("bztracker", BazaarOrderTracker::render)
                .config("Inventory", b -> {
                    TeslaMapsConfig c = cfg();
                    b.label("Bazaar & Auction Tools");
                    b.toggle("Bazaar Order Tracker HUD", () -> c.bzTracker, v -> { c.bzTracker = v; ticks = 0; })
                            .desc("Buy orders and offers with fill and market status")
                            .tags("bazaar", "order", "flip", "outbid", "undercut", "tracker");
                    b.slider("  Max Orders", 1, 20, () -> (float) c.bzTrackerMaxOrders, v -> c.bzTrackerMaxOrders = Math.round(v), 0);
                    b.toggle("  Only In Bazaar Menus", () -> c.bzTrackerOnlyMenus, v -> c.bzTrackerOnlyMenus = v);
                    b.toggle("  Only While Inventory Open", () -> c.bzTrackerOnlyInventory, v -> c.bzTrackerOnlyInventory = v)
                            .desc("HUD only shows in your own inventory");
                    b.toggle("  Hide When Empty", () -> c.bzTrackerHideEmpty, v -> { c.bzTrackerHideEmpty = v; ticks = 0; });
                    b.toggle("  Sound: Filled", () -> c.bzTrackerSoundFilled, v -> c.bzTrackerSoundFilled = v);
                    b.toggle("  Sound: Partly Filled", () -> c.bzTrackerSoundPartial, v -> c.bzTrackerSoundPartial = v);
                    b.toggle("  Sound: Outbid / Undercut", () -> c.bzTrackerSoundOutbid, v -> c.bzTrackerSoundOutbid = v)
                            .desc("At most once per minute per order");
                    b.toggle("  Chat: Outbid / Undercut", () -> c.bzTrackerChatOutbid, v -> c.bzTrackerChatOutbid = v)
                            .desc("Chat line when an order is outbid or undercut");
                    b.toggle("  Color Orders In Menu", () -> c.bzTrackerColorSlots, v -> c.bzTrackerColorSlots = v)
                            .desc("Colors orders in the Bazaar Orders menu by status");
                });
    }

    /** Strips § codes and Hypixel's private-use item icons ("15x \uE008 Perfect Amethyst Gemstone"). */
    public static String clean(String s) {
        return StringUtil.stripTrim(s).replaceAll("[\\uE000-\\uF8FF]", "").replaceAll("\\s{2,}", " ").trim();
    }

    private static List<BzTrackedOrder> orders() {
        String k = SbProfile.key();
        List<BzTrackedOrder> list = cfg().bzTrackerOrders.computeIfAbsent(k == null ? "default" : k, x -> new ArrayList<>());
        for (BzTrackedOrder o : list) {
            if (!o.cleaned) { o.item = clean(o.item); o.cleaned = true; }
        }
        return list;
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        String title = mc.gui.screen() instanceof AbstractContainerScreen<?> c ? StringUtil.stripTrim(c.getTitle().getString()) : "";
        if (mc.gui.screen() instanceof AbstractContainerScreen<?> cs && TITLE.matcher(title).matches()) {
            if (cs != scanned) { scanned = cs; screenTicks = 0; }
            // Hypixel fills the menu async
            if (++screenTicks >= 20 && screenTicks % 10 == 0) scan(cs, mc);
        } else {
            scanned = null;
        }
        if (mc.gui.screen() instanceof AbstractContainerScreen<?> cs
                && (title.equals("Confirm Buy Order") || title.equals("Confirm Sell Offer"))) {
            for (Slot slot : cs.getMenu().slots) {
                if (slot.container instanceof Inventory || slot.getItem().isEmpty()) continue;
                for (String line : ItemUtil.loreLines(slot.getItem())) {
                    Matcher m = PRICE.matcher(line.trim());
                    if (!m.find()) continue;
                    confirmPrice = parseDouble(m.group(1));
                    confirmBuy = title.equals("Confirm Buy Order");
                    confirmAt = System.currentTimeMillis();
                }
            }
        }
        if (ticks++ % 20 != 0) return;
        PriceManager.ensureFresh();
        fetchMarket();
        build();
    }

    private static void scan(AbstractContainerScreen<?> cs, Minecraft mc) {
        if (mc.player == null) return;
        String own = mc.player.getName().getString();
        List<BzTrackedOrder> old = orders();
        List<BzTrackedOrder> found = new ArrayList<>();
        boolean partial = false;
        for (Slot slot : cs.getMenu().slots) {
            if (slot.container instanceof Inventory) continue;
            ItemStack stack = slot.getItem();
            if (stack.isEmpty()) continue;
            Matcher h = HEADER.matcher(clean(stack.getHoverName().getString()));
            if (!h.matches()) continue;
            BzTrackedOrder o = new BzTrackedOrder();
            o.buy = h.group(1).equals("BUY");
            o.item = h.group(2);
            boolean mine = true, full = false;
            int filledTotal = 0;
            for (String line : ItemUtil.loreLines(stack)) {
                String l = line.trim();
                Matcher m;
                if ((m = AMOUNT.matcher(l)).find()) o.amount = parseInt(m.group(1));
                else if ((m = FILLED.matcher(l)).find()) {
                    o.filled = parseShort(m.group(1));
                    filledTotal = parseShort(m.group(2));
                    full = "100%!".equals(m.group(3));
                } else if ((m = PRICE.matcher(l)).find()) o.price = parseDouble(m.group(1));
                else if (foreignOwner(l, own) instanceof Boolean f) mine = !f;
            }
            if (!mine) continue;
            if (o.amount <= 0) o.amount = filledTotal;
            if (full) o.filled = o.amount;
            BzTrackedOrder prev = match(old, o.buy, o.item, o.price);
            o.created = prev != null ? prev.created : System.currentTimeMillis();
            if (prev != null && o.filled > prev.filled && o.filled < o.amount) partial = true;
            found.add(o);
        }
        boolean changed = found.size() != old.size();
        for (int i = 0; !changed && i < found.size(); i++) {
            BzTrackedOrder a = found.get(i), b = old.get(i);
            changed = a.buy != b.buy || !a.item.equals(b.item) || a.amount != b.amount || a.filled != b.filled
                    || Math.abs(a.price - b.price) > EPSILON;
        }
        if (!changed) return;
        old.clear();
        old.addAll(found);
        if (partial && cfg().bzTrackerSoundPartial) play(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f, 0.35f);
        TeslaMapsConfig.save();
        ticks = 0;
    }

    private static BzTrackedOrder match(List<BzTrackedOrder> list, boolean buy, String item, double price) {
        BzTrackedOrder best = null;
        for (BzTrackedOrder o : list) {
            if (o.buy != buy || !o.item.equalsIgnoreCase(item)) continue;
            if (price > 0 && Math.abs(o.price - price) < EPSILON) return o;
            if (best == null) best = o;
        }
        return best;
    }

    private static void onChat(String raw) {
        String s = clean(raw);
        if (!s.startsWith("[Bazaar]") && !s.startsWith("Cancelled!")) return;
        List<BzTrackedOrder> list = orders();
        Matcher m;
        if ((m = BUY_SETUP.matcher(s)).matches() || (m = SELL_SETUP.matcher(s)).matches()) {
            BzTrackedOrder o = new BzTrackedOrder();
            o.buy = s.contains("Buy Order Setup");
            o.amount = parseInt(m.group(1));
            o.item = m.group(2);
            double total = parseDouble(m.group(3));
            // sell setup totals are after tax, the confirm screen has the real unit price
            if (confirmPrice > 0 && confirmBuy == o.buy && System.currentTimeMillis() - confirmAt < 60_000) o.price = confirmPrice;
            else o.price = o.amount > 0 ? round(total / o.amount) : 0;
            confirmPrice = 0;
            o.created = System.currentTimeMillis();
            o.cleaned = true;
            list.add(o);
        } else if ((m = FLIPPED.matcher(s)).matches()) {
            int amount = parseInt(m.group(1));
            String item = m.group(2);
            BzTrackedOrder buy = match(list, true, item, 0);
            if (buy != null) list.remove(buy);
            BzTrackedOrder o = new BzTrackedOrder();
            o.amount = amount;
            o.item = item;
            o.created = System.currentTimeMillis();
            list.add(o);
        } else if (BUY_CANCEL.matcher(s).matches()) {
            if (lastClickedItem != null && lastClickedBuy) {
                BzTrackedOrder o = match(list, true, lastClickedItem, 0);
                if (o != null) list.remove(o);
            }
        } else if ((m = SELL_CANCEL.matcher(s)).matches()) {
            BzTrackedOrder o = match(list, false, m.group(2), 0);
            if (o != null) list.remove(o);
        } else if ((m = BUY_CLAIM.matcher(s)).matches()) {
            claimed(list, true, m.group(2), parseDouble(m.group(4)));
        } else if ((m = SELL_CLAIM.matcher(s)).matches()) {
            claimed(list, false, m.group(3), parseDouble(m.group(4)));
        } else if ((m = WAS_FILLED.matcher(s)).matches()) {
            boolean buy = m.group(1).equals("Buy Order");
            BzTrackedOrder o = match(list, buy, m.group(3), 0);
            int amount = parseInt(m.group(2));
            for (BzTrackedOrder x : list) {
                if (x.buy == buy && x.item.equalsIgnoreCase(m.group(3)) && x.amount == amount && x.filled < x.amount) { o = x; break; }
            }
            if (o != null) o.filled = o.amount;
            if (cfg().bzTrackerSoundFilled) play(SoundEvents.NOTE_BLOCK_PLING.value(), 1.0f, 0.8f);
        } else {
            return;
        }
        TeslaMapsConfig.save();
        ticks = 0;
    }

    private static void claimed(List<BzTrackedOrder> list, boolean buy, String item, double price) {
        BzTrackedOrder o = match(list, buy, item, price);
        if (o != null && o.filled >= o.amount) list.remove(o);
    }

    /** Called from the slot click hook in every container. */
    public static void onSlotClick(AbstractContainerScreen<?> cs, Slot slot) {
        if (!TeslaMapsConfig.get().bzTracker || slot == null || slot.container instanceof Inventory || slot.getItem().isEmpty()) return;
        if (!TITLE.matcher(StringUtil.stripTrim(cs.getTitle().getString())).matches()) return;
        Matcher h = HEADER.matcher(clean(slot.getItem().getHoverName().getString()));
        if (!h.matches()) return;
        lastClickedBuy = h.group(1).equals("BUY");
        lastClickedItem = h.group(2);
    }

    private static String idOf(String item) {
        String id = PriceManager.idForName(item);
        return id != null ? id : SkyblockItems.idForName(item);
    }

    // own poll while unfilled orders exist, PriceManager only refreshes every 10 min
    private static void fetchMarket() {
        long now = System.currentTimeMillis();
        if (fetching || now - lastMarketFetch < MARKET_INTERVAL_MS) return;
        List<String> ids = new ArrayList<>();
        for (BzTrackedOrder o : orders()) {
            if (o.amount > 0 && o.filled >= o.amount) continue;
            String id = idOf(o.item);
            if (id != null && !ids.contains(id)) ids.add(id);
        }
        if (ids.isEmpty()) return;
        lastMarketFetch = now;
        fetching = true;
        long sent = now;
        java.util.concurrent.CompletableFuture.runAsync(() -> {
            try {
                java.net.http.HttpClient client = java.net.http.HttpClient.newBuilder()
                        .connectTimeout(java.time.Duration.ofSeconds(10)).build();
                java.net.http.HttpResponse<String> resp = client.send(java.net.http.HttpRequest.newBuilder()
                                .uri(java.net.URI.create("https://api.hypixel.net/v2/skyblock/bazaar"))
                                .timeout(java.time.Duration.ofSeconds(20)).GET().build(),
                        java.net.http.HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() != 200) return;
                com.google.gson.JsonObject json = com.google.gson.JsonParser.parseString(resp.body()).getAsJsonObject();
                com.google.gson.JsonObject products = json.getAsJsonObject("products");
                Map<String, double[]> buy = new HashMap<>(), sell = new HashMap<>();
                for (String id : ids) {
                    if (!products.has(id)) continue;
                    com.google.gson.JsonObject p = products.getAsJsonObject(id);
                    // sell_summary = buy orders, buy_summary = sell offers
                    double[] b = top(p.getAsJsonArray("sell_summary")), s = top(p.getAsJsonArray("buy_summary"));
                    if (b != null) buy.put(id, b);
                    if (s != null) sell.put(id, s);
                }
                topBuy = buy;
                topSell = sell;
                marketUpdated = json.has("lastUpdated") ? json.get("lastUpdated").getAsLong() : System.currentTimeMillis();
                marketFetched = sent;
            } catch (Exception e) {
                com.teslamaps.TeslaMaps.LOGGER.warn("[BazaarTracker] bazaar fetch failed: {}", e.toString());
            } finally {
                fetching = false;
            }
        });
    }

    private static double[] top(com.google.gson.JsonArray arr) {
        if (arr == null || arr.isEmpty()) return null;
        com.google.gson.JsonObject r = arr.get(0).getAsJsonObject();
        return new double[]{r.get("pricePerUnit").getAsDouble(), r.get("amount").getAsDouble(), r.get("orders").getAsDouble()};
    }

    private static double round(double price) { return Math.round(price * 10) / 10.0; }

    // after BazaarNotifier's Order.updateStatus
    static Status status(BzTrackedOrder o, List<BzTrackedOrder> all) {
        if (o.amount > 0 && o.filled >= o.amount) return Status.FILLED;
        if (o.price <= 0) return Status.UNKNOWN;
        String id = idOf(o.item);
        if (id == null) return Status.UNKNOWN;
        double[] top = (o.buy ? topBuy : topSell).get(id);
        if (top == null) return Status.UNKNOWN;
        // market data older than the order would flag every fresh order
        if (marketUpdated <= o.created || marketFetched <= o.created) return Status.COMPETITIVE;
        double price = round(o.price);
        if (o.buy ? price + EPSILON < top[0] : price - EPSILON > top[0]) return o.buy ? Status.OUTBID : Status.UNDERCUT;
        if (Math.abs(price - top[0]) > EPSILON) return Status.COMPETITIVE;
        int own = 0;
        for (BzTrackedOrder x : all) {
            if (x.buy == o.buy && x.item.equalsIgnoreCase(o.item) && Math.abs(round(x.price) - price) <= EPSILON
                    && !(x.amount > 0 && x.filled >= x.amount)) own++;
        }
        return top[2] > own ? Status.MATCHED : Status.COMPETITIVE;
    }

    private static int priority(Status s) {
        return switch (s) {
            case FILLED -> 3;
            case OUTBID, UNDERCUT, MATCHED -> 2;
            case COMPETITIVE -> 1;
            case UNKNOWN -> 0;
        };
    }

    private static void build() {
        TeslaMapsConfig c = cfg();
        List<BzTrackedOrder> list = orders();
        List<Status> statuses = new ArrayList<>(list.size());
        long now = System.currentTimeMillis();
        Map<String, Status> seen = new HashMap<>();
        for (BzTrackedOrder o : list) {
            Status st = status(o, list);
            statuses.add(st);
            String key = (o.buy ? "B|" : "S|") + o.item + "|" + round(o.price);
            seen.put(key, st);
            Status prev = lastStatus.get(key);
            if (prev != st && prev != null) {
                double[] top = (o.buy ? topBuy : topSell).get(idOf(o.item));
                com.teslamaps.TeslaMaps.LOGGER.info("[BazaarTracker] {} {} @ {}: {} -> {} (best {})", o.buy ? "BUY" : "SELL",
                        o.item, o.price, prev, st, top == null ? "?" : top[0] + " x" + top[1] + " /" + top[2]);
            }
            boolean fresh = (prev == null || prev == Status.UNKNOWN) && now - o.created < 120_000;
            if (st.warning() && prev != st && (prev == Status.COMPETITIVE || prev == Status.MATCHED || fresh)) {
                Long last = lastOutbidSound.get(key);
                if (last == null || now - last >= OUTBID_COOLDOWN_MS) {
                    lastOutbidSound.put(key, now);
                    if (c.bzTrackerSoundOutbid) play(SoundEvents.NOTE_BLOCK_BASS.value(), 0.65f, 0.7f);
                    if (c.bzTrackerChatOutbid) notify(o, st);
                }
            }
        }
        lastStatus.clear();
        lastStatus.putAll(seen);
        lastOutbidSound.keySet().retainAll(seen.keySet());

        if (list.isEmpty() && c.bzTrackerHideEmpty) {
            lines = List.of();
            return;
        }
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) order.add(i);
        order.sort((a, b) -> {
            int p = Integer.compare(priority(statuses.get(b)), priority(statuses.get(a)));
            return p != 0 ? p : Long.compare(list.get(b).created, list.get(a).created);
        });
        List<String> out = new ArrayList<>();
        out.add("§e§lBazaar Orders");
        if (list.isEmpty()) out.add("§7Open §eBazaar Orders §7to load orders.");
        int max = Math.max(1, Math.min(20, c.bzTrackerMaxOrders));
        for (int i = 0; i < order.size() && i < max; i++) {
            BzTrackedOrder o = list.get(order.get(i));
            Status st = statuses.get(order.get(i));
            out.add((o.buy ? "§bBUY " : "§dSELL ") + "§e" + com.teslamaps.utils.ItemPrice.full(o.amount) + "x §f" + o.item
                    + " §7@ §6" + (o.price > 0 ? coins(o.price) : "?")
                    + " §8(" + com.teslamaps.utils.ItemPrice.full(o.filled) + "/" + com.teslamaps.utils.ItemPrice.full(o.amount) + ") " + st.color + (st == Status.UNKNOWN ? "" : st.name())
                    + (st.warning() ? best(o) : ""));
        }
        if (order.size() > max) out.add("§8+" + (order.size() - max) + " more");
        lines = out;
        width = TextHud.width(out);
    }

    static String coins(double v) {
        if (v >= 1000) return com.teslamaps.utils.ItemPrice.format(v);
        double r = Math.round(v * 10) / 10.0;
        return r == Math.floor(r) ? String.valueOf((long) r) : String.valueOf(r);
    }

    private static void render(GuiGraphicsExtractor g, DeltaTracker d) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.hud.isHidden() || lines.isEmpty()) return;
        if (cfg().bzTrackerOnlyMenus || cfg().bzTrackerOnlyInventory) {
            boolean inv = cfg().bzTrackerOnlyInventory
                    && mc.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen;
            boolean menu = cfg().bzTrackerOnlyMenus && mc.gui.screen() instanceof AbstractContainerScreen<?> cs
                    && (cs.getTitle().getString().contains("Bazaar") || cs.getTitle().getString().contains("Order options"));
            if (!inv && !menu) return;
        }
        TextHud.draw(g, mc, hud.x(), hud.y(), hud.scale(), lines, width);
    }

    private record SlotOrder(BzTrackedOrder o, boolean foreign) {}
    private static final Map<ItemStack, SlotOrder> slotOrders = new java.util.IdentityHashMap<>();

    /** Colors the order slots of the Bazaar Orders menu by status. */
    public static void renderSlots(GuiGraphicsExtractor g) {
        TeslaMapsConfig c = cfg();
        if (!c.bzTracker || !c.bzTrackerColorSlots) return;
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.gui.screen() instanceof AbstractContainerScreen<?> cs)
                || !TITLE.matcher(StringUtil.stripTrim(cs.getTitle().getString())).matches()) return;
        List<BzTrackedOrder> list = orders();
        com.teslamaps.mixin.HandledScreenAccessor acc = (com.teslamaps.mixin.HandledScreenAccessor) cs;
        if (slotOrders.size() > 128) slotOrders.clear();
        for (Slot slot : cs.getMenu().slots) {
            if (slot.container instanceof Inventory) continue;
            ItemStack stack = slot.getItem();
            if (stack.isEmpty()) continue;
            SlotOrder so = slotOrders.computeIfAbsent(stack, BazaarOrderTracker::fromSlot);
            if (so == null) continue;
            BzTrackedOrder o = so.o();
            // co-op orders: "Only My Orders" colors just your own
            if (so.foreign() && c.bazaarOwnOrders && c.bazaarOnlyMyOrders) continue;
            BzTrackedOrder tracked = match(list, o.buy, o.item, o.price);
            if (tracked == null || Math.abs(tracked.price - o.price) > EPSILON) continue;
            int color = switch (status(tracked, list)) {
                case OUTBID, UNDERCUT -> 0xFFFF5555;
                case MATCHED -> 0xFFFFFF55;
                case COMPETITIVE -> 0xFF55FF55;
                case FILLED -> 0xFF55FFFF;
                case UNKNOWN -> 0;
            };
            if (color == 0) continue;
            int x = acc.getX() + slot.x, y = acc.getY() + slot.y;
            g.fill(x, y, x + 16, y + 16, (color & 0xFFFFFF) | 0x66000000);
            g.fill(x, y, x + 16, y + 1, color);
            g.fill(x, y + 15, x + 16, y + 16, color);
            g.fill(x, y, x + 1, y + 16, color);
            g.fill(x + 15, y, x + 16, y + 16, color);
        }
    }

    private static SlotOrder fromSlot(ItemStack stack) {
        Matcher h = HEADER.matcher(clean(stack.getHoverName().getString()));
        if (!h.matches()) return null;
        BzTrackedOrder o = new BzTrackedOrder();
        o.buy = h.group(1).equals("BUY");
        o.item = h.group(2);
        Minecraft mc = Minecraft.getInstance();
        String own = mc.player == null ? "" : mc.player.getName().getString();
        boolean foreign = false;
        for (String line : ItemUtil.loreLines(stack)) {
            String l = line.trim();
            Matcher m;
            if ((m = PRICE.matcher(l)).find()) o.price = parseDouble(m.group(1));
            else if (foreignOwner(l, own) instanceof Boolean f) foreign = f;
        }
        return new SlotOrder(o, foreign);
    }

    private static String best(BzTrackedOrder o) {
        double[] top = (o.buy ? topBuy : topSell).get(idOf(o.item));
        return top == null ? "" : " §7(best §6" + coins(top[0]) + "§7)";
    }

    private static void notify(BzTrackedOrder o, Status st) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        double[] top = (o.buy ? topBuy : topSell).get(idOf(o.item));
        String what = switch (st) {
            case OUTBID -> "§coutbid";
            case UNDERCUT -> "§6undercut";
            default -> "§ematched";
        };
        mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§b[TeslaMaps] §7Your "
                + (o.buy ? "buy order" : "sell offer") + " for §e" + com.teslamaps.utils.ItemPrice.full(o.amount) + "x §f" + o.item + " §7was " + what
                + (top != null ? " §7(best §6" + coins(top[0]) + "§7, yours §6" + coins(o.price) + "§7)" : ""))
                .withStyle(s -> s.withClickEvent(new net.minecraft.network.chat.ClickEvent.RunCommand("/bz " + StringUtil.strip(o.item)))
                        .withHoverEvent(new net.minecraft.network.chat.HoverEvent.ShowText(
                                net.minecraft.network.chat.Component.literal("§eClick to open the Bazaar")))));
    }

    static void play(SoundEvent sound, float volume, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    static int parseInt(String s) {
        try {
            return Integer.parseInt(s.replace(",", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    static double parseDouble(String s) {
        try {
            return Double.parseDouble(s.replace(",", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** The filled line abbreviates: "1.2k", "34", "1.9m". */
    static int parseShort(String s) {
        String clean = s.replace(",", "").toLowerCase(Locale.ROOT);
        double f = 1;
        if (clean.endsWith("k")) { f = 1_000; clean = clean.substring(0, clean.length() - 1); }
        else if (clean.endsWith("m")) { f = 1_000_000; clean = clean.substring(0, clean.length() - 1); }
        try {
            return (int) Math.round(Double.parseDouble(clean) * f);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
