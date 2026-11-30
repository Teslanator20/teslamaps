package com.teslamaps.screen.nia;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

import java.util.HashMap;
import java.util.Map;

/** Lucide icons, drawn from a subset of the icon font. */
final class NiaIcons {

    private static final Map<String, String> CODES = Map.ofEntries(
            Map.entry("zap", "\uE1B4"),
            Map.entry("sparkles", "\uE417"),
            Map.entry("map", "\uE114"),
            Map.entry("scan-eye", "\uE53B"),
            Map.entry("puzzle", "\uE29C"),
            Map.entry("skull", "\uE221"),
            Map.entry("trophy", "\uE377"),
            Map.entry("sprout", "\uE1EB"),
            Map.entry("pickaxe", "\uE5CB"),
            Map.entry("fish", "\uE3AA"),
            Map.entry("trees", "\uE2F5"),
            Map.entry("swords", "\uE2B4"),
            Map.entry("graduation-cap", "\uE234"),
            Map.entry("flame", "\uE0D7"),
            Map.entry("orbit", "\uE3EB"),
            Map.entry("tornado", "\uE218"),
            Map.entry("calendar-days", "\uE2B9"),
            Map.entry("backpack", "\uE2C8"),
            Map.entry("coins", "\uE09B"),
            Map.entry("tag", "\uE183"),
            Map.entry("message-square", "\uE11B"),
            Map.entry("alarm-clock", "\uE03A"),
            Map.entry("map-pin", "\uE115"),
            Map.entry("volume-2", "\uE1AB"),
            Map.entry("bot", "\uE1BB"),
            Map.entry("layout-grid", "\uE105"),
            Map.entry("eye", "\uE0BE"),
            Map.entry("eye-off", "\uE0BF"),
            Map.entry("ghost", "\uE20E"),
            Map.entry("layout-dashboard", "\uE1C1"),
            Map.entry("user-round-cog", "\uE46F"),
            Map.entry("sliders-vertical", "\uE166"),
            Map.entry("sliders-horizontal", "\uE29A"),
            Map.entry("shield-check", "\uE1FF"),
            Map.entry("bug", "\uE20C"),
            Map.entry("search", "\uE155"),
            Map.entry("keyboard", "\uE284"),
            Map.entry("command", "\uE09E"),
            Map.entry("chevron-down", "\uE071"),
            Map.entry("chevron-right", "\uE073"),
            Map.entry("chevron-left", "\uE072"),
            Map.entry("x", "\uE1B2"),
            Map.entry("triangle-alert", "\uE193"),
            Map.entry("rotate-ccw", "\uE14C"),
            Map.entry("check", "\uE070"),
            Map.entry("star", "\uE17A"),
            Map.entry("power", "\uE144"),
            Map.entry("music", "\uE126"),
            Map.entry("grip-vertical", "\uE0EE"),
            Map.entry("plus", "\uE141"),
            Map.entry("minus", "\uE120"),
            Map.entry("circle-help", "\uE082"),
            Map.entry("package", "\uE12D"),
            Map.entry("terminal", "\uE185"));

    private static final int[] SIZES = {10, 12, 16};
    private static final Map<String, FormattedCharSequence> SEQ = new HashMap<>();

    private NiaIcons() {}

    private static FormattedCharSequence seq(String name, int size) {
        String tag = NiaRender.scaleTag();
        return SEQ.computeIfAbsent(name + "/" + size + "/" + tag, k -> FormattedCharSequence.forward(
                CODES.getOrDefault(name, CODES.get("package")), Style.EMPTY.withFont(new FontDescription.Resource(
                        Identifier.fromNamespaceAndPath("teslamaps", "nia/lucide_" + size + "_" + tag)))));
    }

    /** Icon centered on a point. */
    static void draw(GuiGraphicsExtractor g, Font font, String name, float cx, float cy, int color) {
        draw(g, font, name, cx, cy, color, 1f);
    }

    /** Scale picks the nearest baked size: below 0.7 small, up to 0.9 medium, else large. */
    static void draw(GuiGraphicsExtractor g, Font font, String name, float cx, float cy, int color, float scale) {
        int size = scale < 0.7f ? SIZES[0] : scale <= 0.9f ? SIZES[1] : SIZES[2];
        FormattedCharSequence s = seq(name, size);
        // glyph middle below the text origin, measured: 10 - 0.7825 * size
        float center = 10f - 0.7825f * size;
        NiaRender.snap(g, cx - font.width(s) / 2f, cy - center);
        g.text(font, s, 0, 0, color, false);
        g.pose().popMatrix();
    }
}
