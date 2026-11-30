package com.teslamaps.features;

// Ported from SkyHanni's WhispersPerHotfPerk.kt, PowderPerHotmPerk.kt, CurrencyPerHotxPerk.kt (costs from HotmData/HotfData)
import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.profileviewer.data.PerkRegistry;
import com.teslamaps.registry.Feature;
import com.teslamaps.utils.ItemUtil;
import com.teslamaps.utils.StringUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class HotxPerkCurrency {

    private static final int MITHRIL = 0, GEMSTONE = 1, GLACITE = 2, WHISPERS = 3;
    private static final String[] CUR_NAME = {"Mithril Powder", "Gemstone Powder", "Glacite Powder", "Forest Whispers"};
    private static final String[] CUR_COLOR = {"§2", "§d", "§b", "§3"};
    private static final String[] CUR_LABEL = {"Powder", "Powder", "Powder", "Whispers"};

    private static PerkRegistry.Perk find(String name) {
        for (PerkRegistry.Perk p : tree == 1 ? PerkRegistry.hotm() : PerkRegistry.hotf()) {
            if (name.equals(p.name()) && p.max() != null && p.cost() != null && p.costKind() != null) return p;
        }
        return null;
    }

    private static int currency(String kind) {
        return switch (kind) {
            case "MITHRIL" -> MITHRIL;
            case "GEMSTONE" -> GEMSTONE;
            case "GLACITE" -> GLACITE;
            default -> WHISPERS;
        };
    }

    private static final Pattern LEVEL = Pattern.compile("Level (\\d+).*");
    private static final Pattern[] HEART = {
            Pattern.compile("Mithril Powder: ([\\d,]+)"), Pattern.compile("Gemstone Powder: ([\\d,]+)"),
            Pattern.compile("Glacite Powder: ([\\d,]+)"), Pattern.compile("Forest Whispers: ([\\d,]+)")};

    private static final class Built {
        PerkRegistry.Perk perk;
        int level, currency;
        Component spent, for10, toMax, have;
        long haveAmount = -1;
    }

    private static final Map<ItemStack, Built> CACHE = new WeakHashMap<>();
    private static final long[] current = {-1, -1, -1, -1};
    private static Feature feature;
    private static Screen lastScreen;
    private static int tree; // 0 none, 1 HotM, 2 HotF
    private static int ticks;

    private HotxPerkCurrency() {}

    private static TeslaMapsConfig cfg() { return TeslaMapsConfig.get(); }

    public static void register() {
        feature = Feature.of("HotxPerkCurrency").when(() -> cfg().hotxCurrencyPerPerk)
                .tick(HotxPerkCurrency::tick)
                .config("Mining", b -> {
                    TeslaMapsConfig c = b.config();
                    b.toggle("Powder / Whispers Per Perk", () -> c.hotxCurrencyPerPerk, v -> c.hotxCurrencyPerPerk = v)
                            .desc("HotM / HotF perk tooltips: powder or whispers spent and needed");
                    b.toggle("  Spent So Far", () -> c.hotxCurrencySpent, v -> c.hotxCurrencySpent = v);
                    b.toggle("  Next 10 Levels (Shift)", () -> c.hotxCurrencyFor10, v -> c.hotxCurrencyFor10 = v);
                    b.toggle("  Current Amount", () -> c.hotxCurrencyCurrent, v -> c.hotxCurrencyCurrent = v);
                    b.toggle("  Rest Until Max", () -> c.hotxCurrencyToMax, v -> c.hotxCurrencyToMax = v)
                            .desc("Powder or whispers still needed to max the perk");
                });
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, ctx, flag, lines) -> {
            if (tree == 0 || feature == null || !feature.active() || lines.size() < 2) return;
            com.teslamaps.debug.Perf.begin("HotxPerkCurrency");
            try {
                onTooltip(stack, lines);
            } catch (Exception e) {
                com.teslamaps.TeslaMaps.debug("[HotxPerkCurrency] {}", e.toString());
            } finally {
                com.teslamaps.debug.Perf.end();
            }
        });
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() != lastScreen) {
            lastScreen = mc.gui.screen();
            tree = 0;
            if (mc.gui.screen() instanceof AbstractContainerScreen<?> cs) {
                String t = StringUtil.stripTrim(cs.getTitle().getString());
                if (t.contains("Heart of the Mountain")) tree = cfg().section("Mining") ? 1 : 0;
                else if (t.contains("Heart of the Forest")) tree = cfg().section("Foraging") ? 2 : 0;
            }
            ticks = 9;
        }
        if (tree == 0 || ++ticks % 10 != 0) return;
        if (!(mc.gui.screen() instanceof AbstractContainerScreen<?> cs)) return;
        String heart = tree == 1 ? "Heart of the Mountain" : "Heart of the Forest";
        for (Slot slot : cs.getMenu().slots) {
            if (slot.container instanceof Inventory) continue;
            ItemStack st = slot.getItem();
            if (st.isEmpty() || !StringUtil.stripTrim(st.getHoverName().getString()).equals(heart)) continue;
            for (String line : ItemUtil.loreLines(st)) {
                String l = line.trim();
                for (int i = 0; i < HEART.length; i++) {
                    Matcher mt = HEART[i].matcher(l);
                    if (mt.find()) current[i] = parse(mt.group(1));
                }
            }
            break;
        }
    }

    private static long parse(String s) {
        try {
            return Long.parseLong(s.replace(",", ""));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static void onTooltip(ItemStack stack, List<Component> lines) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() != lastScreen) return;
        Built b = CACHE.get(stack);
        if (b == null) {
            b = build(stack);
            if (CACHE.size() > 256) CACHE.clear();
            CACHE.put(stack, b);
        }
        if (b.perk == null) return;
        TeslaMapsConfig c = cfg();
        int cur = b.currency;

        if (c.hotxCurrencySpent) lines.add(Math.min(2, lines.size()), b.spent);
        if (b.level >= b.perk.max()) return;
        int costIdx = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (StringUtil.stripTrim(lines.get(i).getString()).equals("Cost")) { costIdx = i; break; }
        }
        if (costIdx < 0) return;
        if (c.hotxCurrencyToMax && b.toMax != null) lines.add(Math.min(costIdx + 2, lines.size()), b.toMax);
        if (c.hotxCurrencyFor10 && mc.hasShiftDown()) lines.add(Math.min(costIdx + 2, lines.size()), b.for10);
        long have = current[cur];
        if (c.hotxCurrencyCurrent && have >= 0) {
            if (b.haveAmount != have) {
                b.haveAmount = have;
                b.have = Component.literal(CUR_COLOR[cur] + fmt(have) + " " + CUR_NAME[cur]);
            }
            int at = Math.min(costIdx + 2, lines.size());
            lines.add(at, Component.literal(" "));
            lines.add(at + 1, Component.literal("§7You have"));
            lines.add(at + 2, b.have);
        }
    }

    private static Built build(ItemStack stack) {
        Built b = new Built();
        String name = StringUtil.stripTrim(stack.getHoverName().getString());
        PerkRegistry.Perk p = find(name);
        if (p == null) return b;
        List<String> lore = ItemUtil.loreLines(stack);
        int level = -1;
        for (String l : lore) {
            Matcher m = LEVEL.matcher(l.trim());
            if (m.matches()) { level = Integer.parseInt(m.group(1)); break; }
        }
        if (level < 1) return b;
        int max = p.max();
        level = Math.min(level, max);
        b.perk = p;
        b.level = level;
        b.currency = currency(p.costKind());
        String label = CUR_LABEL[b.currency];
        long spent = PerkRegistry.cost(p, 1, level), maxSpent = PerkRegistry.cost(p, 1, max);
        if (level >= max) {
            b.spent = Component.literal("§7" + label + " spent: §e" + fmt(maxSpent) + " §7(§aMax level§7)");
        } else {
            double pct = maxSpent == 0 ? 0 : spent * 100.0 / maxSpent;
            b.spent = Component.literal("§7" + label + " spent: §e" + fmt(spent) + "§7/§e" + fmt(maxSpent)
                    + String.format(Locale.ROOT, "§7 (§e%.2f%%§7)", pct));
        }
        int target = Math.min(level + 10, max);
        int n = target - level;
        b.for10 = Component.literal("§7" + label + " for " + n + (n == 1 ? " level " : " levels ")
                + "§e" + fmt(PerkRegistry.cost(p, level, target)));
        if (max - level > 10) {
            b.toMax = Component.literal("§7" + label + " until max (" + (max - level) + " levels) §e" + fmt(maxSpent - spent));
        }
        return b;
    }

    private static String fmt(long v) {
        return String.format(Locale.US, "%,d", v);
    }
}
