package com.teslamaps.features.kuudra;

// Ported from IQ's SupplyDetector + custom supply message, regex from Odin's SupplyHelper.kt,
// splits HUD from legitcatmod's SupplySplits
import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.registry.Feature;
import com.teslamaps.registry.HudEditElement;
import com.teslamaps.render.gui.HudStyle;
import com.teslamaps.utils.StringUtil;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class KuudraSupply {

    private KuudraSupply() {}

    private static final Pattern RECOVERED = Pattern.compile(
            "^(?:\\[[^\\]]*\\] ?)?(\\w{1,16}) recovered one of Elle's supplies! \\((\\d)/(\\d)\\)$");
    private static final String RETRIEVED = "You retrieved some of Elle's supplies from the Lava!";

    private static final List<String> SAMPLE = List.of("§6§lSupplies", "§f1. §bPlayerOne §7- §a0:21.4", "§f2. §bPlayerTwo §7- §a0:24.0");
    private static final List<String> lines = new ArrayList<>();
    private static HudEditElement hud;
    private static int linesW;

    private static TeslaMapsConfig cfg() { return TeslaMapsConfig.get(); }

    public static void register() {
        hud = HudEditElement.of("kuudraSupplySplits", "Kuudra Supply Splits").section("Kuudra")
                .enabled(() -> cfg().kuudraSupplySplits)
                .size(() -> width(SAMPLE) + 8, () -> SAMPLE.size() * 10 + 6)
                .preview((g, mc, x, y, s) -> draw(g, mc, x, y, s, SAMPLE, width(SAMPLE)));
        Feature.of("KuudraSupply").section("Kuudra").when(() -> cfg().kuuSupplyMessage || cfg().kuudraSupplySplits)
                .serverChat(KuudraSupply::onChat)
                .hud("kuudrasupplysplits", KuudraSupply::render)
                .config("Kuudra", b -> {
                    TeslaMapsConfig c = cfg();
                    b.label("Supplies");
                    b.toggle("Compact Supply Message", () -> c.kuuSupplyMessage, v -> c.kuuSupplyMessage = v)
                            .desc("Shorter supply recovered line with name, time and count");
                    b.toggle("Supply Splits", () -> c.kuudraSupplySplits, v -> c.kuudraSupplySplits = v)
                            .desc("Who placed each supply and how long after run start")
                            .tags("supply", "splits", "recovered");
                    KuudraRunInfo.supplyConfig(b);
                });
    }

    static void reset() {
        lines.clear();
    }

    private static void onChat(String raw) {
        if (!cfg().kuudraSupplySplits || KuudraContext.phase() != KuudraContext.SUPPLIES) return;
        Matcher m = RECOVERED.matcher(StringUtil.stripTrim(raw));
        if (!m.matches()) return;
        long start = KuudraContext.runStart();
        String time = start > 0 ? format(System.currentTimeMillis() - start) : "?";
        if (lines.isEmpty()) lines.add("§6§lSupplies");
        lines.add("§f" + m.group(2) + ". §b" + m.group(1) + " §7- §a" + time);
        linesW = width(lines);
    }

    private static String format(long ms) {
        long s = ms / 1000;
        long tenth = ms / 100 % 10;
        return s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60 + "." + tenth;
    }

    private static int width(List<String> l) {
        int w = 0;
        for (String s : l) w = Math.max(w, Minecraft.getInstance().font.width(s));
        return w;
    }

    private static void render(GuiGraphicsExtractor g, DeltaTracker d) {
        Minecraft mc = Minecraft.getInstance();
        if (!cfg().kuudraSupplySplits || mc.gui.hud.isHidden() || lines.isEmpty() || !KuudraContext.inKuudra()) return;
        draw(g, mc, hud.x(), hud.y(), hud.scale(), lines, linesW);
    }

    private static void draw(GuiGraphicsExtractor g, Minecraft mc, int x, int y, float scale, List<String> l, int w) {
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(scale, scale);
        HudStyle.panel(g, 0, 0, w + 8, l.size() * 10 + 6);
        for (int i = 0; i < l.size(); i++) g.text(mc.font, l.get(i), 4, 4 + i * 10, 0xFFFFFFFF, true);
        pose.popMatrix();
    }

    private static boolean on() {
        TeslaMapsConfig c = cfg();
        return c.kuuSupplyMessage && c.section("Kuudra") && KuudraBuild.inKuudra();
    }

    /** ChatMixin HEAD: drop the pickup line. */
    public static boolean hide(String text) {
        if (!text.contains("Elle's supplies from the Lava") || !on()) return false;
        return StringUtil.stripTrim(text).equals(RETRIEVED);
    }

    public static Component rewrite(Component message) {
        String s = message.getString();
        if (!s.contains("recovered one of Elle's supplies") || !on()) return message;
        Matcher m = RECOVERED.matcher(StringUtil.stripTrim(s));
        if (!m.matches()) return message;
        long runStart = Kuudra.runStartMs();
        String time = runStart > 0
                ? "§e" + String.format(Locale.ROOT, "%.2fs", (System.currentTimeMillis() - runStart) / 1000.0) : "§e?";
        return Component.literal("§6" + m.group(1) + " §arecovered a supply in " + time + " §8(" + m.group(2) + "/" + m.group(3) + ")");
    }
}
