package com.teslamaps.screen.nia;

import com.teslamaps.config.ConfigProfiles;
import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.render.gui.GuiSounds;
import com.teslamaps.render.gui.TeslaGui;
import com.teslamaps.screen.ClassFilterScreen;
import com.teslamaps.screen.MapConfigScreen;
import com.teslamaps.screen.SoundPickerScreen;
import com.teslamaps.utils.KeyNames;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Ported from NiaMod's gui/component/*Component.java and WrappedText.java
abstract class NiaRow {
    static final int LINE_GAP = 2;
    static final int VERTICAL_PADDING = 4;
    static final int DESC_GAP = 3;
    static final int TEXT = 0xF2F4F7, TEXT_DIM = 0x8B94A3;

    final NiaConfigScreen s;
    final MapConfigScreen.SettingsEntry entry;
    final String label;
    final int indent;
    boolean visible = true;
    /** Sub-option of a feature: tighter row. */
    boolean compact;
    /** The row's feature has sub-options: only the control itself reacts, the rest opens them. */
    boolean controlOnly;
    String desc;
    /** Search results: where the setting lives, drawn dim after the label. */
    String where;
    int x, y, width;
    int height = 18;
    private List<FormattedCharSequence> lines = List.of();
    private List<FormattedCharSequence> descLines = List.of();
    private boolean descCut, labelCut, linesAlways;
    private String whereText;

    /** The description does not fit the row (or is not shown inline): hovering shows it. */
    boolean descCut() { return descCut; }

    /** Hover tooltip: the description, plus the full label when it was cut. */
    String tipText() {
        boolean has = desc != null && !desc.isBlank();
        if (labelCut) return has ? label + " - " + desc : label;
        return desc;
    }

    static boolean alwaysDesc() { return "Always".equals(TeslaMapsConfig.get().configRowDesc); }

    /** Tooltip with the description appended while descriptions are hover-only. */
    String withDesc(String tip) {
        return desc == null || desc.isBlank() || alwaysDesc() ? tip : tip + ". " + desc;
    }

    /** Label stays on one line, cut with "..." (multi-line text rows override). */
    boolean oneLine() { return true; }
    private int linesFor = -1;

    NiaRow(NiaConfigScreen s, MapConfigScreen.SettingsEntry entry) {
        this.s = s;
        this.entry = entry;
        String l = entry.getLabel();
        int i = 0;
        while (i < l.length() && l.charAt(i) == ' ') i++;
        this.indent = i;
        this.label = l.trim();
    }

    static NiaRow of(NiaConfigScreen s, MapConfigScreen.SettingsEntry e) {
        if (e instanceof MapConfigScreen.ToggleEntry t) return new Toggle(s, t);
        if (e instanceof MapConfigScreen.SliderEntry t) return new Slider(s, t);
        if (e instanceof MapConfigScreen.DropdownEntry t) return new Choice(s, t, t.options(), false);
        if (e instanceof MapConfigScreen.SoundDropdownEntry t) return new Choice(s, t, t.options(), true);
        if (e instanceof MapConfigScreen.ColorEntry t) return new ColorPicker(s, t);
        if (e instanceof MapConfigScreen.ButtonEntry t) return new Button(s, t);
        if (e instanceof MapConfigScreen.ButtonRowEntry t) return new Buttons(s, t);
        if (e instanceof MapConfigScreen.KeybindEntry t) return new Keybind(s, t);
        if (e instanceof MapConfigScreen.ClassFilterEntry t) return new ClassFilter(s, t);
        if (e instanceof MapConfigScreen.InfoEntry) return new Info(s, e);
        if (e.isLabel()) return new Caption(s, e);
        if (e instanceof MapConfigScreen.ProfileTilesEntry) return new ProfileTiles(s, e);
        if (e instanceof MapConfigScreen.SearchListEntry t) return new SearchList(s, t);
        if (e instanceof MapConfigScreen.LineOrderEntry t) return new LineOrder(s, t);
        return new Delegate(s, e);
    }

    int minHeight() { return alwaysDesc() ? (compact ? 20 : 26) : (compact ? 18 : 21); }

    int pad() { return alwaysDesc() ? (compact ? 4 : 7) : (compact ? 3 : 4); }

    int labelMaxWidth(int w) { return w; }

    /** False: the description is a hover tooltip instead of a second line. */
    boolean inlineDesc() { return true; }

    /** Over the part that changes the value. */
    boolean overControl(double mx, double my) { return mx >= x + width * 0.55; }

    int textBlockHeight(Font font) {
        int h = textHeight(font, lines);
        if (!descLines.isEmpty()) h += DESC_GAP + textHeight(font, descLines);
        return h;
    }

    final List<FormattedCharSequence> lines() { return lines; }

    void layout(Font font, int w) {
        width = w;
        boolean always = alwaysDesc();
        if (w != linesFor || always != linesAlways) {
            int max = labelMaxWidth(w);
            labelCut = false;
            if (always || !oneLine()) {
                lines = NiaRender.wrap(font, label, max);
            } else {
                String cut = NiaRender.ellipsize(font, label, max);
                labelCut = !cut.equals(label);
                lines = NiaRender.wrap(font, cut, Integer.MAX_VALUE / 4);
            }
            descLines = List.of();
            boolean has = desc != null && !desc.isBlank();
            descCut = has || labelCut;
            if (always && inlineDesc() && has) {
                // one line only, the full text is the hover tooltip
                String cut = NiaRender.ellipsize(font, desc, max);
                descCut = !cut.equals(desc) || labelCut;
                descLines = NiaRender.wrap(font, cut, Integer.MAX_VALUE / 4);
            }
            whereText = null;
            if (where != null && lines.size() == 1) {
                int room = max - font.width(lines.getFirst()) - 12;
                if (room >= 30) whereText = NiaRender.ellipsize(font, where, room);
            }
            linesFor = w;
            linesAlways = always;
        }
        int th = textBlockHeight(font);
        height = th == 0 ? minHeight() : Math.max(minHeight(), th + pad() * 2);
    }

    int getHeight() { return height; }

    void setPosition(int x, int y) {
        this.x = x;
        this.y = y;
    }

    boolean contains(double mx, double my) {
        return mx >= x && mx <= x + width && my >= y && my < y + height;
    }

    abstract void render(GuiGraphicsExtractor g, Font font, int mx, int my, NiaTheme theme, int opacity);

    boolean mouseClicked(double mx, double my, int button) { return false; }

    boolean mouseDragged(double mx, double my) { return false; }

    boolean mouseReleased(double mx, double my) { return false; }

    boolean scroll(double mx, double my, double v) { return false; }

    void drawLabel(GuiGraphicsExtractor g, Font font, int lx, int rowH, int color) {
        int ty = centeredY(y, rowH, textBlockHeight(font));
        if (whereText != null && !lines.isEmpty()) {
            int dimWhere = ((color >>> 24) * 2 / 3 << 24) | 0x5E6775;
            NiaRender.text(g, font, whereText, lx + font.width(lines.getFirst()) + 12, ty, dimWhere);
        }
        for (FormattedCharSequence line : lines) {
            NiaRender.text(g, font, line, lx, ty, color);
            ty += font.lineHeight + LINE_GAP;
        }
        if (descLines.isEmpty()) return;
        ty += DESC_GAP - LINE_GAP;
        int dim = ((color >>> 24) * 3 / 4 << 24) | TEXT_DIM;
        for (FormattedCharSequence line : descLines) {
            NiaRender.text(g, font, line, lx, ty, dim);
            ty += font.lineHeight + LINE_GAP;
        }
    }

    static int textHeight(Font font, List<FormattedCharSequence> lines) {
        if (lines.isEmpty()) return 0;
        return lines.size() * font.lineHeight + (lines.size() - 1) * LINE_GAP;
    }

    static int rowHeight(Font font, List<FormattedCharSequence> lines, int minimum) {
        int th = textHeight(font, lines);
        if (th == 0) return minimum;
        return Math.max(minimum, th + VERTICAL_PADDING * 2);
    }

    static int centeredY(int y, int rowH, int textH) {
        return y + Math.max(0, (rowH - textH) / 2);
    }

    static boolean left(int button) { return button == NiaConfigScreen.LEFT; }

    static int textColor(int opacity) { return (Math.min(235, opacity) << 24) | TEXT; }

    // ------------------------------------------------------------------ toggle

    static final class Toggle extends NiaRow {
        static final int SWITCH_WIDTH = 26;
        static final int SWITCH_HEIGHT = 14;
        private static final int SWITCH_RIGHT_PADDING = 4;
        private static final int LABEL_CONTROL_GAP = 8;
        static final String CHEAT_TIP = "Cheat - may break Hypixel rules (ban risk)";

        final MapConfigScreen.ToggleEntry t;
        private float anim = -1;

        Toggle(NiaConfigScreen s, MapConfigScreen.ToggleEntry t) {
            super(s, t);
            this.t = t;
        }

        @Override
        int labelMaxWidth(int w) {
            return Math.max(1, w - SWITCH_WIDTH - SWITCH_RIGHT_PADDING - LABEL_CONTROL_GAP - 10 - (t.isCheat() ? 12 : 0));
        }

        static void renderToggle(GuiGraphicsExtractor g, NiaTheme theme, int sx, int sy, float anim, int opacity, boolean dim) {
            int trackColor = NiaRender.withAlpha(0xFFFFFF, Math.min(dim ? 16 : 30, opacity));
            int onColor = NiaRender.withAlpha(dim ? 0x6A6F78 : theme.accentColor(), Math.min(255, opacity));
            int current = NiaRender.lerpColor(trackColor, onColor, anim);
            NiaRender.roundedRect(g, sx, sy, SWITCH_WIDTH, SWITCH_HEIGHT, SWITCH_HEIGHT / 2f, current);
            int knob = SWITCH_HEIGHT - 4;
            float kx0 = sx + 2;
            float kx1 = sx + SWITCH_WIDTH - 2 - knob;
            float kx = kx0 + anim * (kx1 - kx0);
            int knobAlpha = dim ? Math.min(110, opacity) : Math.min(255, opacity + 50);
            NiaRender.roundedRect(g, kx, sy + 2, knob, knob, knob / 2f, NiaRender.withAlpha(0xFFFFFF, knobAlpha));
        }

        static boolean overSwitch(double mx, double my, int sx, int sy) {
            return mx >= sx && mx <= sx + SWITCH_WIDTH && my >= sy && my <= sy + SWITCH_HEIGHT;
        }

        static float animate(float a, boolean on) {
            if (a < 0) return on ? 1 : 0;
            return (a * 4f + (on ? 1f : 0f)) / 5f;
        }

        @Override
        void render(GuiGraphicsExtractor g, Font font, int mx, int my, NiaTheme theme, int opacity) {
            boolean on = t.value();
            String gate = t.gateReason();
            anim = animate(anim, on);
            int alpha = Math.min(220, opacity);
            int color;
            if (gate != null) color = NiaRender.withAlpha(0x8A8A8A, Math.min(140, opacity));
            else if (t.isCheat()) color = NiaRender.withAlpha(0xFF5555, alpha);
            else color = textColor(opacity);
            int lx = x;
            if (t.isCheat()) {
                NiaIcons.draw(g, font, "triangle-alert", lx + 4, centeredY(y, height, textBlockHeight(font)) + 4, color, 0.8f);
                lx += 12;
            }
            drawLabel(g, font, lx, height, color);
            renderToggle(g, theme, x + width - SWITCH_WIDTH - SWITCH_RIGHT_PADDING,
                    y + height / 2 - SWITCH_HEIGHT / 2, anim, opacity, gate != null);
            if (contains(mx, my)) {
                if (gate != null) s.tip(withDesc(gate));
                else if (t.isCheat()) s.tip(withDesc(CHEAT_TIP));
            }
        }

        @Override
        boolean overControl(double mx, double my) { return mx >= x + width - SWITCH_WIDTH - SWITCH_RIGHT_PADDING - 8; }

        @Override
        boolean mouseClicked(double mx, double my, int button) {
            if (!left(button) || !contains(mx, my)) return false;
            if (controlOnly && !overControl(mx, my)) return false;
            if (t.gateReason() != null) return true;
            boolean v = !t.value();
            t.writeValue(v);
            TeslaMapsConfig.save();
            GuiSounds.toggle(v);
            return true;
        }
    }

    // ------------------------------------------------------------------ slider

    static final class Slider extends NiaRow {
        private static final int TRACK_HEIGHT = 3;
        private static final int GRABBER_SIZE = 9;
        private static final int VALUE_W = 38;

        final MapConfigScreen.SliderEntry t;
        private final float min, max;
        private final int decimals;
        private int trackX, trackWidth, valueX, valueWidth;
        private boolean dragging;
        private float dragSquish;
        private int lastNotch = Integer.MIN_VALUE;
        private float cachedFor = Float.NaN;
        private String cachedText = "";

        Slider(NiaConfigScreen s, MapConfigScreen.SliderEntry t) {
            super(s, t);
            this.t = t;
            this.min = t.min();
            this.max = t.max();
            this.decimals = t.decimals();
        }

        @Override
        int labelMaxWidth(int w) { return Math.max(1, w - trackW(w) - VALUE_W - 26); }

        private static int trackW(int w) { return Math.clamp((int) (w * 0.28f), 50, 110); }

        @Override
        boolean overControl(double mx, double my) { return mx >= valueX - 4; }

        private float value() { return (Float) t.readValue(); }

        private float progress() {
            if (max == min) return 0;
            return Math.clamp((value() - min) / (max - min), 0, 1);
        }

        private String format() {
            float v = value();
            if (v != cachedFor) {
                cachedFor = v;
                cachedText = String.format(Locale.ROOT, "%." + decimals + "f", v);
            }
            return cachedText;
        }

        @Override
        void render(GuiGraphicsExtractor g, Font font, int mx, int my, NiaTheme theme, int opacity) {
            int textColor = textColor(opacity);
            int centerY = y + height / 2;
            drawLabel(g, font, x, height, textColor);

            float pct = progress();
            dragSquish *= 0.82f;
            String valueText = format();
            trackWidth = trackW(width);
            trackX = x + width - trackWidth - 8;
            valueWidth = Math.max(VALUE_W, NiaRender.width(font, valueText) + 10);
            valueX = trackX - 10 - valueWidth;
            float trackY = centerY - TRACK_HEIGHT / 2f;

            NiaRender.roundedRect(g, trackX, trackY, trackWidth, TRACK_HEIGHT, TRACK_HEIGHT / 2f, NiaRender.withAlpha(0xFFFFFF, Math.min(30, opacity)));
            NiaRender.roundedRect(g, trackX, trackY, Math.max(TRACK_HEIGHT, pct * trackWidth), TRACK_HEIGHT, TRACK_HEIGHT / 2f,
                    NiaRender.withAlpha(0xFFFFFF, Math.min(235, opacity)));
            float gcx = trackX + pct * trackWidth;
            float k = GRABBER_SIZE + dragSquish * 0.8f;
            NiaRender.circle(g, gcx, centerY, k, NiaRender.withAlpha(0xFFFFFF, Math.min(255, opacity)));

            int boxH = 16;
            int boxY = centerY - boxH / 2;
            boolean editing = s.editing(this);
            int border = editing ? NiaRender.withAlpha(theme.accentColor(), Math.min(160, opacity + 30)) : 0;
            NiaRender.surface(g, valueX, boxY, valueWidth, boxH, 5, NiaRender.withAlpha(0xFFFFFF, Math.min(16, opacity)), border);
            if (editing) {
                s.placeEditor(valueX + 5, boxY, valueWidth - 10, boxH);
            } else {
                int tw = NiaRender.width(font, valueText);
                NiaRender.text(g, font, valueText, valueX + (valueWidth - tw) / 2, centerY - font.lineHeight / 2, textColor);
            }
        }

        @Override
        boolean mouseClicked(double mx, double my, int button) {
            if (!left(button) || !contains(mx, my)) return false;
            if (mx >= valueX && mx <= valueX + valueWidth) {
                if (!s.editing(this)) s.beginEdit(this, format(), 12, this::typed);
                return true;
            }
            if (mx >= trackX - 5 && mx <= trackX + trackWidth + 5) {
                dragging = true;
                fromMouse(mx);
                return true;
            }
            return false;
        }

        private void typed(String text) {
            try {
                float v = Math.clamp(Float.parseFloat(text.trim()), min, max);
                t.writeValue(v);
            } catch (NumberFormatException ignored) {
            }
        }

        @Override
        boolean mouseDragged(double mx, double my) {
            if (!dragging) return false;
            dragSquish = Math.min(3.0f, dragSquish + 0.6f);
            fromMouse(mx);
            return true;
        }

        @Override
        boolean mouseReleased(double mx, double my) {
            if (!dragging) return false;
            dragging = false;
            TeslaMapsConfig.save();
            return true;
        }

        private void fromMouse(double mx) {
            float pct = Math.clamp((float) ((mx - trackX) / trackWidth), 0, 1);
            float v = min + pct * (max - min);
            if (decimals == 0) v = Math.round(v);
            t.writeValue(v);
            float step = (float) Math.pow(10, -decimals);
            int notch = Math.round(v / step);
            if (notch != lastNotch) {
                lastNotch = notch;
                GuiSounds.step(pct);
            }
        }
    }

    // ------------------------------------------------------------------ choice (dropdown / sound)

    static final class Choice extends NiaRow {
        private static final int ARROW_WIDTH = 16;
        private static final int MIN_CONTROL_WIDTH = 104;
        private static final int CONTROL_HEIGHT = 16;
        private static final int ROW_SIDE_PADDING = 4;
        private static final int LABEL_GAP = 10;

        private final String[] options;
        private final boolean sound;
        private int cx, cy, cw;

        Choice(NiaConfigScreen s, MapConfigScreen.SettingsEntry e, String[] options, boolean sound) {
            super(s, e);
            this.options = options;
            this.sound = sound;
        }

        private static int controlW(int w) { return Math.clamp((int) (w * 0.36f), 80, 150); }

        @Override
        int labelMaxWidth(int w) { return Math.max(1, w - controlW(w) - ROW_SIDE_PADDING - LABEL_GAP - 10); }

        @Override
        boolean overControl(double mx, double my) { return mx >= cx - 4; }

        private String value() {
            Object v = entry.readValue();
            return v == null ? "" : v.toString();
        }

        @Override
        void render(GuiGraphicsExtractor g, Font font, int mx, int my, NiaTheme theme, int opacity) {
            int textAlpha = Math.min(220, opacity);
            int textColor = textColor(opacity);
            drawLabel(g, font, x + 1, height, textColor);

            cw = controlW(width);
            cx = x + width - ROW_SIDE_PADDING - cw;
            cy = y + (height - CONTROL_HEIGHT) / 2;
            boolean hovered = mx >= cx && mx <= cx + cw && my >= cy && my <= cy + CONTROL_HEIGHT;
            NiaRender.roundedRect(g, cx, cy, cw, CONTROL_HEIGHT, 5, NiaRender.withAlpha(0xFFFFFF, Math.min(hovered ? 26 : 16, opacity)));

            int ty = cy + Math.max(0, (CONTROL_HEIGHT - font.lineHeight) / 2);
            int arrowColor = NiaRender.withAlpha(0xFFFFFF, hovered ? Math.min(255, opacity) : Math.min(200, opacity));
            int inner = cw - 4;
            int labelLeft = cx + 2;
            if (!sound) {
                boolean leftSide = hovered && mx <= cx + ARROW_WIDTH, rightSide = hovered && mx > cx + ARROW_WIDTH;
                NiaIcons.draw(g, font, "chevron-left", cx + ARROW_WIDTH / 2f, cy + CONTROL_HEIGHT / 2f,
                        NiaRender.withAlpha(0xFFFFFF, Math.min(leftSide ? 255 : 120, opacity)), 0.75f);
                NiaIcons.draw(g, font, "chevron-right", cx + cw - ARROW_WIDTH / 2f, cy + CONTROL_HEIGHT / 2f,
                        NiaRender.withAlpha(0xFFFFFF, Math.min(rightSide ? 255 : 120, opacity)), 0.75f);
                inner = cw - ARROW_WIDTH * 2 - 4;
                labelLeft = cx + ARROW_WIDTH + 2;
            } else {
                NiaIcons.draw(g, font, "music", cx + cw - 9, cy + CONTROL_HEIGHT / 2f, arrowColor, 0.75f);
                inner = cw - 18;
            }
            String v = NiaRender.ellipsize(font, value(), inner);
            int lw = NiaRender.width(font, v);
            NiaRender.text(g, font, v, labelLeft + (inner - lw) / 2, ty, textColor);
        }

        @Override
        boolean mouseClicked(double mx, double my, int button) {
            if (!left(button)) return false;
            if (mx < cx || mx > cx + cw || my < cy || my > cy + CONTROL_HEIGHT) return contains(mx, my);
            if (sound) {
                GuiSounds.press();
                Minecraft.getInstance().gui.setScreen(new SoundPickerScreen(s, label, options, value(),
                        v -> { entry.writeValue(v); TeslaMapsConfig.save(); }));
                return true;
            }
            if (options.length == 0) return true;
            int i = 0;
            String cur = value();
            for (int k = 0; k < options.length; k++) if (options[k].equals(cur)) i = k;
            i = mx <= cx + ARROW_WIDTH ? (i - 1 + options.length) % options.length : (i + 1) % options.length;
            entry.writeValue(options[i]);
            TeslaMapsConfig.save();
            GuiSounds.select();
            return true;
        }
    }

    // ------------------------------------------------------------------ colour

    static final class ColorPicker extends NiaRow {
        private static final int CLOSED_HEIGHT = 18;
        private static final int SWATCH_SIZE = 12;
        private static final int SWATCH_RIGHT_PADDING = 4;
        private static final int HEX_WIDTH = 66;
        private static final int HEX_GAP = 8;
        private static final int LABEL_CONTROL_GAP = 8;
        private static final int PICKER_PANEL_GAP = 2;
        private static final int PICKER_BOTTOM_PADDING = 4;
        private static final int SV_H = 70;
        private static final int BAR_H = 8;
        private static final int PANEL_H = 4 + SV_H + 6 + BAR_H + 6 + BAR_H + 4;
        private static final int[] HUES = {0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF, 0xFF0000FF, 0xFFFF00FF, 0xFFFF0000};

        final MapConfigScreen.ColorEntry t;
        boolean expanded;
        private float hue, sat, val;
        private int alpha = 255;
        private boolean dragSV, dragHue, dragAlpha;
        private String syncedFrom;
        private int closedHeight = CLOSED_HEIGHT;

        ColorPicker(NiaConfigScreen s, MapConfigScreen.ColorEntry t) {
            super(s, t);
            this.t = t;
            syncFromSetting();
        }

        @Override
        int labelMaxWidth(int w) {
            return Math.max(1, w - SWATCH_SIZE - SWATCH_RIGHT_PADDING - HEX_WIDTH - HEX_GAP - LABEL_CONTROL_GAP);
        }

        @Override
        void layout(Font font, int w) {
            super.layout(font, w);
            closedHeight = height;
            if (expanded) height = closedHeight + PICKER_PANEL_GAP + PANEL_H + PICKER_BOTTOM_PADDING;
        }

        private int argb() {
            return (alpha << 24) | NiaRender.hsvToRgb(hue, sat, val);
        }

        private int hexFor;
        private String hexText;

        private String hex(int argb) {
            if (hexText == null || argb != hexFor) {
                hexFor = argb;
                hexText = (argb >>> 24) == 255 ? String.format("#%06X", argb & 0xFFFFFF) : String.format("#%08X", argb);
            }
            return hexText;
        }

        private void syncFromSetting() {
            String v = (String) t.readValue();
            if (v == syncedFrom) return;
            syncedFrom = v;
            int c = TeslaMapsConfig.parseColor(v);
            if (c == argb()) return;
            float[] hsv = NiaRender.rgbToHsv(c & 0xFFFFFF);
            hue = hsv[0];
            sat = hsv[1];
            val = hsv[2];
            alpha = c >>> 24;
        }

        private void commit() {
            int c = argb();
            String v = alpha == 255 ? String.format("%06X", c & 0xFFFFFF) : String.format("%08X", c);
            t.writeValue(v);
            syncedFrom = (String) t.readValue();
        }

        private int swatchX() { return x + width - SWATCH_SIZE - SWATCH_RIGHT_PADDING; }

        private int hexX() { return swatchX() - HEX_WIDTH - HEX_GAP; }

        @Override
        void render(GuiGraphicsExtractor g, Font font, int mx, int my, NiaTheme theme, int opacity) {
            if (!dragSV && !dragHue && !dragAlpha && !s.editing(this)) syncFromSetting();
            int textColor = textColor(opacity);
            int centerY = y + closedHeight / 2;
            drawLabel(g, font, x, closedHeight, textColor);

            int current = argb();
            int sx = swatchX();
            int sy = centerY - SWATCH_SIZE / 2;
            NiaRender.surface(g, sx - 1, sy - 1, SWATCH_SIZE + 2, SWATCH_SIZE + 2, 4,
                    NiaRender.withAlpha(current, Math.min(opacity, current >>> 24)), NiaRender.withAlpha(0xFFFFFF, Math.min(72, opacity)));

            int hx = hexX();
            int hh = Math.max(16, font.lineHeight + 4);
            int hy = centerY - hh / 2;
            boolean editing = s.editing(this);
            int border = editing ? NiaRender.withAlpha(theme.accentColor(), Math.min(120, opacity + 30))
                    : NiaRender.withAlpha(0xFFFFFF, Math.min(34, opacity / 6 + 18));
            NiaRender.surface(g, hx, hy, HEX_WIDTH, hh, 5, NiaRender.withAlpha(theme.secondary(), Math.min(200, opacity)), border);
            if (editing) s.placeEditor(hx + 6, hy, HEX_WIDTH - 12, hh);
            else NiaRender.text(g, font, hex(current), hx + 6, centerY - font.lineHeight / 2, textColor);

            if (!expanded) return;

            int px = x + 4;
            int py = y + closedHeight + PICKER_PANEL_GAP;
            int pw = width - 8;
            NiaRender.surface(g, px, py, pw, PANEL_H, 6, NiaRender.withAlpha(theme.secondary(), opacity),
                    NiaRender.withAlpha(0xFFFFFF, Math.min(28, opacity / 6 + 16)));

            int svX = px + 4, svY = py + 4, svW = pw - 8;
            NiaRender.horizontalGradient(g, svX, svY, svX + svW, svY + SV_H, 0xFFFFFFFF, 0xFF000000 | NiaRender.hsvToRgb(hue, 1, 1));
            g.fillGradient(svX, svY, svX + svW, svY + SV_H, 0x00000000, 0xFF000000);
            NiaRender.outline(g, svX - 1, svY - 1, svW + 2, SV_H + 2, NiaRender.withAlpha(0xFFFFFF, Math.min(40, opacity)));
            int crossX = svX + Math.round(sat * svW);
            int crossY = svY + Math.round((1 - val) * SV_H);
            NiaRender.circle(g, crossX, crossY, 6, NiaRender.withAlpha(0xFFFFFF, opacity));
            NiaRender.circle(g, crossX, crossY, 4, NiaRender.withAlpha(current, opacity));

            int barX = px + 4, barW = pw - 8;
            int hueY = svY + SV_H + 6;
            float seg = barW / 6f;
            for (int i = 0; i < 6; i++) {
                NiaRender.horizontalGradient(g, barX + seg * i, hueY, barX + seg * (i + 1), hueY + BAR_H, HUES[i], HUES[i + 1]);
            }
            NiaRender.outline(g, barX - 1, hueY - 1, barW + 2, BAR_H + 2, NiaRender.withAlpha(0xFFFFFF, Math.min(40, opacity)));
            int hm = barX + Math.round(hue / 360f * barW);
            NiaRender.roundedRect(g, hm - 2, hueY - 1, 4, BAR_H + 2, 2, NiaRender.withAlpha(0xFFFFFF, opacity));

            int alphaY = hueY + BAR_H + 6;
            for (int cx = 0; cx < barW; cx += 4) {
                g.fill(barX + cx, alphaY, Math.min(barX + barW, barX + cx + 4), alphaY + BAR_H / 2, (cx / 4) % 2 == 0 ? 0xFFCCCCCC : 0xFF888888);
                g.fill(barX + cx, alphaY + BAR_H / 2, Math.min(barX + barW, barX + cx + 4), alphaY + BAR_H, (cx / 4) % 2 == 0 ? 0xFF888888 : 0xFFCCCCCC);
            }
            NiaRender.horizontalGradient(g, barX, alphaY, barX + barW, alphaY + BAR_H, current & 0x00FFFFFF, current | 0xFF000000);
            NiaRender.outline(g, barX - 1, alphaY - 1, barW + 2, BAR_H + 2, NiaRender.withAlpha(0xFFFFFF, Math.min(40, opacity)));
            int am = barX + Math.round(alpha / 255f * barW);
            NiaRender.roundedRect(g, am - 2, alphaY - 1, 4, BAR_H + 2, 2, NiaRender.withAlpha(0xFFFFFF, opacity));
        }

        @Override
        boolean mouseClicked(double mx, double my, int button) {
            if (!left(button)) return false;
            if (mx >= x && mx <= x + width && my >= y && my <= y + closedHeight) {
                if (mx >= hexX() && mx <= hexX() + HEX_WIDTH) {
                    if (!s.editing(this)) s.beginEdit(this, hex(argb()).substring(1), 8, this::typed);
                    return true;
                }
                expanded = !expanded;
                GuiSounds.fold(expanded);
                return true;
            }
            if (!expanded || !contains(mx, my)) return false;
            int px = x + 4, pw = width - 8;
            int svX = px + 4, svY = y + closedHeight + PICKER_PANEL_GAP + 4, svW = pw - 8;
            int hueY = svY + SV_H + 6;
            int alphaY = hueY + BAR_H + 6;
            if (my >= svY && my <= svY + SV_H) dragSV = true;
            else if (my >= hueY - 2 && my <= hueY + BAR_H + 2) dragHue = true;
            else if (my >= alphaY - 2 && my <= alphaY + BAR_H + 2) dragAlpha = true;
            else return true;
            mouseDragged(mx, my);
            return true;
        }

        private void typed(String text) {
            String h = text.startsWith("#") ? text.substring(1) : text;
            if ((h.length() == 6 || h.length() == 8) && h.chars().allMatch(c -> Character.digit(c, 16) >= 0)) {
                t.writeValue(h.length() == 8 && h.toUpperCase(Locale.ROOT).startsWith("FF") ? h.substring(2).toUpperCase(Locale.ROOT) : h.toUpperCase(Locale.ROOT));
                syncedFrom = null;
                syncFromSetting();
            }
        }

        @Override
        boolean mouseDragged(double mx, double my) {
            if (!dragSV && !dragHue && !dragAlpha) return false;
            int px = x + 4, pw = width - 8;
            int svX = px + 4, svY = y + closedHeight + PICKER_PANEL_GAP + 4, svW = pw - 8;
            if (dragSV) {
                sat = Math.clamp((float) (mx - svX) / svW, 0, 1);
                val = Math.clamp(1.0f - (float) (my - svY) / SV_H, 0, 1);
            } else if (dragHue) {
                hue = Math.clamp((float) (mx - svX) / svW * 360.0f, 0, 359.9f);
            } else {
                alpha = Math.round(Math.clamp((float) (mx - svX) / svW, 0, 1) * 255);
            }
            commit();
            return true;
        }

        @Override
        boolean mouseReleased(double mx, double my) {
            if (!dragSV && !dragHue && !dragAlpha) return false;
            dragSV = dragHue = dragAlpha = false;
            TeslaMapsConfig.save();
            return true;
        }
    }

    // ------------------------------------------------------------------ buttons

    static final class Button extends NiaRow {
        private static final int PILL_W = 26, PILL_H = 16;
        final MapConfigScreen.ButtonEntry t;

        Button(NiaConfigScreen s, MapConfigScreen.ButtonEntry t) {
            super(s, t);
            this.t = t;
        }

        @Override
        int labelMaxWidth(int w) { return Math.max(1, w - PILL_W - 22); }

        @Override
        void render(GuiGraphicsExtractor g, Font font, int mx, int my, NiaTheme theme, int opacity) {
            boolean hovered = contains(mx, my);
            boolean active = t.isActive();
            int color = active ? NiaRender.withAlpha(theme.accentColor(), Math.min(255, opacity)) : textColor(opacity);
            drawLabel(g, font, x, height, color);
            int bx = x + width - PILL_W - 4, by = y + (height - PILL_H) / 2;
            NiaRender.surface(g, bx, by, PILL_W, PILL_H, 5, NiaRender.withAlpha(0xFFFFFF, Math.min(hovered ? 34 : 16, opacity)),
                    active ? NiaRender.withAlpha(theme.accentColor(), Math.min(200, opacity)) : 0);
            NiaIcons.draw(g, font, active ? "check" : "chevron-right", bx + PILL_W / 2f, by + PILL_H / 2f,
                    NiaRender.withAlpha(active ? theme.accentColor() : 0xFFFFFF, Math.min(hovered ? 255 : 190, opacity)), 0.8f);
        }

        @Override
        boolean overControl(double mx, double my) { return true; }

        @Override
        boolean mouseClicked(double mx, double my, int button) {
            if (!left(button) || !contains(mx, my)) return false;
            GuiSounds.press();
            t.press();
            return true;
        }
    }

    static final class Buttons extends NiaRow {
        private static final int GAP = 6;
        final MapConfigScreen.ButtonRowEntry t;
        private final String[] labels;

        Buttons(NiaConfigScreen s, MapConfigScreen.ButtonRowEntry t) {
            super(s, t);
            this.t = t;
            this.labels = t.labels();
        }

        @Override
        boolean inlineDesc() { return false; }

        @Override
        boolean overControl(double mx, double my) { return true; }

        @Override
        void layout(Font font, int w) {
            width = w;
            height = alwaysDesc() ? (compact ? 22 : 26) : (compact ? 20 : 22);
        }

        private int buttonWidth() {
            return Math.min(150, (width - 4 - GAP * (labels.length - 1)) / labels.length);
        }

        @Override
        void render(GuiGraphicsExtractor g, Font font, int mx, int my, NiaTheme theme, int opacity) {
            int bw = buttonWidth(), bh = 18, by = y + (height - bh) / 2;
            for (int i = 0; i < labels.length; i++) {
                int bx = x + 2 + i * (bw + GAP);
                boolean hovered = mx >= bx && mx <= bx + bw && my >= by && my <= by + bh;
                NiaRender.roundedRect(g, bx, by, bw, bh, 6, NiaRender.withAlpha(0xFFFFFF, Math.min(hovered ? 34 : 16, opacity)));
                String text = NiaRender.ellipsize(font, labels[i], bw - 8);
                int tw = NiaRender.width(font, text);
                NiaRender.text(g, font, text, bx + (bw - tw) / 2, by + (bh - font.lineHeight) / 2 + 1,
                        NiaRender.withAlpha(0xFFFFFF, Math.min(hovered ? 255 : 214, opacity)));
            }
        }

        @Override
        boolean mouseClicked(double mx, double my, int button) {
            if (!left(button) || !contains(mx, my)) return false;
            int bw = buttonWidth();
            for (int i = 0; i < labels.length; i++) {
                int bx = x + 2 + i * (bw + GAP);
                if (mx >= bx && mx <= bx + bw) {
                    GuiSounds.press();
                    t.press(i);
                    return true;
                }
            }
            return true;
        }
    }

    // ------------------------------------------------------------------ keybind / class filter (ButtonComponent)

    abstract static class SideButton extends NiaRow {
        private static final int BUTTON_HEIGHT = 16;
        private static final int BUTTON_RIGHT_PADDING = 4;
        private static final int LABEL_CONTROL_GAP = 8;
        private final int buttonWidth;
        int bx, by;

        SideButton(NiaConfigScreen s, MapConfigScreen.SettingsEntry e, int buttonWidth) {
            super(s, e);
            this.buttonWidth = buttonWidth;
        }

        @Override
        int labelMaxWidth(int w) { return Math.max(1, w - buttonWidth - BUTTON_RIGHT_PADDING - LABEL_CONTROL_GAP - 10); }

        @Override
        boolean overControl(double mx, double my) { return mx >= bx - 4; }

        abstract String buttonText();

        int buttonTextColor(int opacity) { return textColor(opacity); }

        boolean highlighted() { return false; }

        @Override
        void render(GuiGraphicsExtractor g, Font font, int mx, int my, NiaTheme theme, int opacity) {
            drawLabel(g, font, x, height, textColor(opacity));
            bx = x + width - buttonWidth - BUTTON_RIGHT_PADDING;
            by = y + height / 2 - BUTTON_HEIGHT / 2;
            boolean hovered = overButton(mx, my);
            int fill = NiaRender.withAlpha(0xFFFFFF, Math.min(hovered ? 26 : 16, opacity));
            int border = highlighted() ? NiaRender.withAlpha(theme.accentColor(), Math.min(200, opacity)) : 0;
            NiaRender.surface(g, bx, by, buttonWidth, BUTTON_HEIGHT, 5, fill, border);
            String text = NiaRender.ellipsize(font, buttonText(), buttonWidth - 6);
            int tw = NiaRender.width(font, text);
            NiaRender.text(g, font, text, bx + (buttonWidth - tw) / 2, by + (BUTTON_HEIGHT - font.lineHeight) / 2 + 1, buttonTextColor(opacity));
        }

        boolean overButton(double mx, double my) {
            return mx >= bx && mx <= bx + buttonWidth && my >= by && my <= by + BUTTON_HEIGHT;
        }
    }

    static final class Keybind extends SideButton {
        final MapConfigScreen.KeybindEntry t;
        private int shownKey = Integer.MIN_VALUE;
        private String shownText = "";

        Keybind(NiaConfigScreen s, MapConfigScreen.KeybindEntry t) {
            super(s, t, 70);
            this.t = t;
        }

        @Override
        String buttonText() {
            if (s.model.listening(t)) return "press a key...";
            int k = (Integer) t.readValue();
            if (k != shownKey) {
                shownKey = k;
                shownText = KeyNames.display(k);
            }
            return shownText;
        }

        @Override
        boolean highlighted() { return s.model.listening(t); }

        @Override
        int buttonTextColor(int opacity) {
            return t.conflicts() != null ? NiaRender.withAlpha(0xFF5555, Math.min(255, opacity)) : textColor(opacity);
        }

        @Override
        void render(GuiGraphicsExtractor g, Font font, int mx, int my, NiaTheme theme, int opacity) {
            super.render(g, font, mx, my, theme, opacity);
            if (overButton(mx, my)) {
                List<String> c = t.conflicts();
                if (c != null) s.tip("Also bound to: " + String.join(", ", c));
            }
        }

        @Override
        boolean mouseClicked(double mx, double my, int button) {
            if (!left(button) || !contains(mx, my)) return false;
            if (overButton(mx, my)) {
                GuiSounds.press();
                s.model.listen(t);
            }
            return true;
        }
    }

    static final class ClassFilter extends SideButton {
        final MapConfigScreen.ClassFilterEntry t;

        ClassFilter(NiaConfigScreen s, MapConfigScreen.ClassFilterEntry t) {
            super(s, t, 96);
            this.t = t;
        }

        @Override
        String buttonText() { return t.filter().summary(); }

        @Override
        boolean mouseClicked(double mx, double my, int button) {
            if (!left(button) || !contains(mx, my)) return false;
            if (overButton(mx, my)) {
                GuiSounds.press();
                Minecraft.getInstance().gui.setScreen(new ClassFilterScreen(s, label, t.filter()));
            }
            return true;
        }
    }

    // ------------------------------------------------------------------ info

    static final class Info extends NiaRow {
        Info(NiaConfigScreen s, MapConfigScreen.SettingsEntry e) {
            super(s, e);
        }

        @Override
        boolean inlineDesc() { return false; }

        @Override
        boolean oneLine() { return false; }

        @Override
        void layout(Font font, int w) {
            super.layout(font, w);
            height = Math.max(12, textHeight(font, lines()) + (compact ? 4 : 10));
        }

        @Override
        void render(GuiGraphicsExtractor g, Font font, int mx, int my, NiaTheme theme, int opacity) {
            int ty = y + (compact ? 2 : 5);
            int color = NiaRender.withAlpha(TEXT_DIM, Math.min(200, opacity));
            for (FormattedCharSequence line : lines()) {
                NiaRender.text(g, font, line, x, ty, color);
                ty += font.lineHeight + LINE_GAP;
            }
        }
    }

    /** Sub-heading between the sub-options of one feature. */
    static final class Caption extends NiaRow {
        private final String upper;

        Caption(NiaConfigScreen s, MapConfigScreen.SettingsEntry e) {
            super(s, e);
            upper = label.toUpperCase(Locale.ROOT);
        }

        @Override
        boolean inlineDesc() { return false; }

        @Override
        void layout(Font font, int w) {
            width = w;
            height = 16;
        }

        @Override
        void render(GuiGraphicsExtractor g, Font font, int mx, int my, NiaTheme theme, int opacity) {
            NiaRender.text(g, font, upper, x, y + 5, NiaRender.withAlpha(TEXT_DIM, Math.min(170, opacity)));
        }
    }

    // ------------------------------------------------------------------ profile tiles

    static final class ProfileTiles extends NiaRow {
        private static final int TILE_H = 20;
        private static final int TILE_MAX_W = 150;
        private static final int GAP = 6;
        private final List<String> names;
        private String confirm;

        ProfileTiles(NiaConfigScreen s, MapConfigScreen.SettingsEntry e) {
            super(s, e);
            names = new ArrayList<>(ConfigProfiles.list());
        }

        @Override
        boolean inlineDesc() { return false; }

        private int columns() { return Math.max(2, Math.min(5, (width - 4) / (TILE_MAX_W + GAP))); }

        private int tileWidth() {
            int cols = columns();
            return Math.min(TILE_MAX_W, (width - 4 - GAP * (cols - 1)) / cols);
        }

        @Override
        void layout(Font font, int w) {
            width = w;
            int rows = (names.size() + columns() - 1) / columns();
            height = Math.max(1, rows) * (TILE_H + GAP) + 2;
        }

        @Override
        void render(GuiGraphicsExtractor g, Font font, int mx, int my, NiaTheme theme, int opacity) {
            String active = ConfigProfiles.active();
            int cols = columns(), tw = tileWidth();
            for (int i = 0; i < names.size(); i++) {
                String name = names.get(i);
                int tx = x + 2 + (i % cols) * (tw + GAP);
                int ty = y + 2 + (i / cols) * (TILE_H + GAP);
                boolean isActive = name.equals(active);
                boolean deletable = !isActive && !ConfigProfiles.isPreset(name);
                boolean confirming = name.equals(confirm);
                boolean hovered = mx >= tx && mx <= tx + tw && my >= ty && my <= ty + TILE_H;
                boolean onDelete = deletable && hovered && mx >= tx + tw - 16;
                int border = confirming ? NiaRender.withAlpha(0xFF5555, Math.min(200, opacity))
                        : isActive ? NiaRender.withAlpha(theme.accentColor(), Math.min(200, opacity))
                        : NiaRender.withAlpha(0xFFFFFF, Math.min(hovered ? 56 : 26, opacity));
                NiaRender.surface(g, tx, ty, tw, TILE_H, 6, NiaRender.withAlpha(theme.secondary(), Math.min(hovered ? 242 : 224, opacity)), border);
                int textColor = confirming ? NiaRender.withAlpha(0xFF5555, Math.min(255, opacity))
                        : isActive ? NiaRender.withAlpha(theme.accentColor(), Math.min(255, opacity)) : textColor(opacity);
                int lx = tx + (isActive ? 18 : 7);
                int right = deletable ? tx + tw - 16 : tx + tw - 6;
                NiaRender.text(g, font, NiaRender.ellipsize(font, confirming ? "delete?" : name, right - lx), lx,
                        ty + (TILE_H - font.lineHeight) / 2 + 1, textColor);
                if (isActive) TeslaGui.checkIcon(g, tx + 6, ty + 5, 9, textColor);
                if (deletable) {
                    NiaRender.text(g, font, "x", tx + tw - 11, ty + (TILE_H - font.lineHeight) / 2 + 1,
                            onDelete || confirming ? NiaRender.withAlpha(0xFF5555, Math.min(255, opacity)) : NiaRender.withAlpha(theme.trinaryText(), Math.min(200, opacity)));
                }
            }
        }

        @Override
        boolean mouseClicked(double mx, double my, int button) {
            if (!left(button) || !contains(mx, my)) return false;
            String active = ConfigProfiles.active();
            int cols = columns(), tw = tileWidth();
            for (int i = 0; i < names.size(); i++) {
                String name = names.get(i);
                int tx = x + 2 + (i % cols) * (tw + GAP);
                int ty = y + 2 + (i / cols) * (TILE_H + GAP);
                if (mx < tx || mx > tx + tw || my < ty || my > ty + TILE_H) continue;
                boolean isActive = name.equals(active);
                boolean deletable = !isActive && !ConfigProfiles.isPreset(name);
                if (deletable && mx >= tx + tw - 16) {
                    if (name.equals(confirm)) {
                        GuiSounds.press();
                        ConfigProfiles.delete(name);
                        confirm = null;
                        s.rebuildModel();
                    } else {
                        GuiSounds.fold(true);
                        confirm = name;
                    }
                    return true;
                }
                confirm = null;
                if (!isActive) {
                    GuiSounds.select();
                    ConfigProfiles.switchTo(name);
                    s.rebuildModel();
                }
                return true;
            }
            return true;
        }
    }

    // ------------------------------------------------------------------ searchable multi-select list

    static final class SearchList extends NiaRow {
        private static final int HEAD = 18, FIELD_H = 16, ITEM_H = 18, VIEW_ROWS = 8, BUTTON_H = 18, GAP = 4;
        final MapConfigScreen.SearchListEntry t;
        private boolean expanded;
        private int scroll;
        private String query = "";
        private String colorId;
        private boolean editingColor;
        private long clearArmed;
        private List<String> rows;
        private final java.util.Set<String> on = new java.util.HashSet<>();
        private String rowsQuery;
        private long rowsAt;
        private int countFor = -1;
        private String countText = "";
        private int listX, listY, listW, fieldY, actionsY;

        SearchList(NiaConfigScreen s, MapConfigScreen.SearchListEntry t) {
            super(s, t);
            this.t = t;
        }

        @Override
        int labelMaxWidth(int w) { return Math.max(1, w - 90); }

        @Override
        boolean inlineDesc() { return false; }

        private boolean editingColor() { return editingColor && colorId != null && s.editing(this); }

        private boolean hasActions() { return t.canPick() || t.canClearAll(); }

        @Override
        void layout(Font font, int w) {
            super.layout(font, w);
            height = Math.max(HEAD, height);
            if (!expanded) return;
            height += GAP + FIELD_H + GAP + VIEW_ROWS * ITEM_H + 4 + GAP;
            if (editingColor()) height += BUTTON_H + GAP;
            if (hasActions()) height += BUTTON_H + GAP;
        }

        private void invalidate() { rows = null; }

        private List<String> rows() {
            long now = System.currentTimeMillis();
            if (rows != null && query.equals(rowsQuery) && now - rowsAt < 1000) return rows;
            String q = query.toLowerCase(Locale.ROOT);
            List<String> sel = new ArrayList<>(), rest = new ArrayList<>();
            on.clear();
            for (String id : t.options()) {
                boolean v = t.isSelected(id);
                if (v) on.add(id);
                if (!q.isEmpty() && !id.toLowerCase(Locale.ROOT).contains(q) && !t.displayName(id).toLowerCase(Locale.ROOT).contains(q)) continue;
                (v ? sel : rest).add(id);
            }
            sel.addAll(rest);
            rows = sel;
            rowsQuery = query;
            rowsAt = now;
            return sel;
        }

        private int swatch(String id) {
            String hex = t.color(id);
            return hex == null ? 0xFF555555 : TeslaMapsConfig.parseColor(hex);
        }

        @Override
        void render(GuiGraphicsExtractor g, Font font, int mx, int my, NiaTheme theme, int opacity) {
            List<String> all = rows();
            int textColor = textColor(opacity);
            boolean headHover = mx >= x && mx <= x + width && my >= y && my < y + HEAD;
            if (headHover) NiaRender.roundedRect(g, x, y, width, HEAD, 5, NiaRender.withAlpha(0xFFFFFF, Math.min(10, opacity)));
            drawLabel(g, font, x, HEAD, textColor);
            if (on.size() != countFor) {
                countFor = on.size();
                countText = countFor + " selected";
            }
            int cw = NiaRender.width(font, countText);
            int ty = centeredY(y, HEAD, font.lineHeight);
            NiaRender.text(g, font, countText, x + width - 14 - cw, ty, NiaRender.withAlpha(theme.trinaryText(), Math.min(200, opacity)));
            NiaRender.text(g, font, expanded ? "-" : "+", x + width - 8, ty, NiaRender.withAlpha(theme.accentColor(), Math.min(255, opacity)));
            if (!expanded) return;

            listX = x;
            listW = width;
            fieldY = y + HEAD + GAP;
            boolean typing = s.editing(this) && !editingColor;
            boolean fieldHover = mx >= listX && mx <= listX + listW && my >= fieldY && my < fieldY + FIELD_H;
            int border = typing ? NiaRender.withAlpha(theme.accentColor(), Math.min(120, opacity + 30))
                    : NiaRender.withAlpha(0xFFFFFF, Math.min(fieldHover ? 50 : 30, opacity));
            NiaRender.surface(g, listX, fieldY, listW, FIELD_H, 5, NiaRender.withAlpha(theme.secondary(), Math.min(220, opacity)), border);
            int fty = fieldY + (FIELD_H - font.lineHeight) / 2 + 1;
            if (typing) s.placeEditor(listX + 6, fieldY, listW - 12, FIELD_H);
            else if (query.isEmpty()) NiaRender.text(g, font, "Search...", listX + 6, fty, NiaRender.withAlpha(theme.trinaryText(), Math.min(160, opacity)));
            else NiaRender.text(g, font, NiaRender.ellipsize(font, query, listW - 12), listX + 6, fty, textColor);

            listY = fieldY + FIELD_H + GAP;
            int viewH = VIEW_ROWS * ITEM_H + 4;
            NiaRender.surface(g, listX, listY, listW, viewH, 6, NiaRender.withAlpha(theme.secondary(), Math.min(170, opacity)),
                    NiaRender.withAlpha(0xFFFFFF, Math.min(20, opacity)));
            int max = Math.max(0, all.size() - VIEW_ROWS);
            if (scroll > max) scroll = max;
            if (all.isEmpty()) NiaRender.text(g, font, "Nothing here", listX + 8, listY + 7, NiaRender.withAlpha(theme.trinaryText(), Math.min(160, opacity)));
            int right = listX + listW - (max > 0 ? 8 : 4);
            for (int i = 0; i < VIEW_ROWS && scroll + i < all.size(); i++) {
                String id = all.get(scroll + i);
                boolean sel = on.contains(id);
                int ry = listY + 2 + i * ITEM_H;
                boolean hover = mx >= listX + 2 && mx < right && my >= ry && my < ry + ITEM_H;
                if (hover) NiaRender.roundedRect(g, listX + 2, ry, right - listX - 2, ITEM_H, 4, NiaRender.withAlpha(0xFFFFFF, Math.min(14, opacity)));
                int tx = listX + 6;
                if (t.hasIcons()) {
                    net.minecraft.world.item.ItemStack st = t.icon(id);
                    if (st != null && !st.isEmpty()) g.item(st, tx, ry + 1);
                    else NiaRender.roundedRect(g, tx + 2, ry + 3, 12, 12, 3, NiaRender.withAlpha(0xFFFFFF, Math.min(24, opacity)));
                    tx += 20;
                }
                int sx = right - Toggle.SWITCH_WIDTH - 2;
                int nameRight = sx - 6;
                if (t.hasColors()) {
                    int c = swatch(id);
                    NiaRender.surface(g, sx - 18, ry + 3, 12, 12, 3, NiaRender.withAlpha(c, Math.min(opacity, c >>> 24)),
                            NiaRender.withAlpha(0xFFFFFF, Math.min(72, opacity)));
                    nameRight -= 18;
                }
                int nameColor = NiaRender.withAlpha(0xFFFFFF, Math.min(sel ? 235 : 150, opacity));
                NiaRender.text(g, font, NiaRender.ellipsize(font, t.displayName(id), nameRight - tx), tx, ry + (ITEM_H - font.lineHeight) / 2 + 1, nameColor);
                Toggle.renderToggle(g, theme, sx, ry + (ITEM_H - Toggle.SWITCH_HEIGHT) / 2, sel ? 1 : 0, opacity, false);
                if (hover && t.hasColors()) s.tip("Right-click: colour");
            }
            if (max > 0) {
                int trackH = VIEW_ROWS * ITEM_H;
                int thumbH = Math.max(12, trackH * VIEW_ROWS / all.size());
                int thumbY = listY + 2 + (trackH - thumbH) * scroll / max;
                g.fill(listX + listW - 4, thumbY, listX + listW - 3, thumbY + thumbH, theme.scrollbarColor());
            }

            int below = listY + viewH + GAP;
            if (editingColor()) {
                int c = swatch(colorId);
                NiaRender.surface(g, listX, below + 3, 12, 12, 3, NiaRender.withAlpha(c, Math.min(opacity, c >>> 24)),
                        NiaRender.withAlpha(0xFFFFFF, Math.min(72, opacity)));
                String name = NiaRender.ellipsize(font, t.displayName(colorId), Math.max(10, listW - 110));
                NiaRender.text(g, font, name, listX + 18, below + (BUTTON_H - font.lineHeight) / 2 + 1, textColor);
                int hx = listX + listW - 70;
                NiaRender.surface(g, hx, below, 70, BUTTON_H, 5, NiaRender.withAlpha(theme.secondary(), Math.min(220, opacity)),
                        NiaRender.withAlpha(theme.accentColor(), Math.min(120, opacity + 30)));
                s.placeEditor(hx + 6, below, 58, BUTTON_H);
                below += BUTTON_H + GAP;
            }
            actionsY = below;
            if (!hasActions()) return;
            String[] labels = actionLabels();
            int bw = actionWidth(labels.length);
            for (int i = 0; i < labels.length; i++) {
                int bx = listX + i * (bw + 6);
                boolean hover = mx >= bx && mx <= bx + bw && my >= below && my < below + BUTTON_H;
                boolean armed = labels[i].startsWith("Sure");
                NiaRender.surface(g, bx, below, bw, BUTTON_H, 5, NiaRender.withAlpha(theme.secondary(), Math.min(hover ? 242 : 224, opacity)),
                        armed ? NiaRender.withAlpha(0xFF5555, Math.min(200, opacity)) : NiaRender.withAlpha(0xFFFFFF, Math.min(hover ? 56 : 26, opacity)));
                String text = NiaRender.ellipsize(font, labels[i], bw - 8);
                int tw = NiaRender.width(font, text);
                NiaRender.text(g, font, text, bx + (bw - tw) / 2, below + (BUTTON_H - font.lineHeight) / 2 + 1,
                        armed ? NiaRender.withAlpha(0xFF5555, Math.min(255, opacity)) : NiaRender.withAlpha(0xFFFFFF, Math.min(hover ? 255 : 214, opacity)));
            }
        }

        private static final String[] PICK = {"Pick from World"}, CLEAR = {"Clear All"}, ARMED = {"Sure? Click again"},
                PICK_CLEAR = {"Pick from World", "Clear All"}, PICK_ARMED = {"Pick from World", "Sure? Click again"};

        private String[] actionLabels() {
            boolean armed = System.currentTimeMillis() - clearArmed < 3000;
            if (!t.canClearAll()) return PICK;
            if (!t.canPick()) return armed ? ARMED : CLEAR;
            return armed ? PICK_ARMED : PICK_CLEAR;
        }

        private int actionWidth(int n) {
            return Math.min(150, (listW - 6 * (n - 1)) / n);
        }

        @Override
        boolean mouseClicked(double mx, double my, int button) {
            if (!contains(mx, my)) return false;
            if (my < y + HEAD) {
                if (!left(button)) return true;
                expanded = !expanded;
                if (!expanded && s.editing(this)) s.endEdit();
                colorId = null;
                GuiSounds.fold(expanded);
                return true;
            }
            if (!expanded) return true;
            if (left(button) && my >= fieldY && my < fieldY + FIELD_H) {
                editingColor = false;
                s.beginEdit(this, query, 40, v -> {
                    query = v;
                    scroll = 0;
                });
                return true;
            }
            if (my >= listY + 2 && my < listY + 2 + VIEW_ROWS * ITEM_H) {
                int i = (int) ((my - listY - 2) / ITEM_H);
                List<String> all = rows();
                if (scroll + i >= all.size()) return true;
                String id = all.get(scroll + i);
                if (left(button)) {
                    boolean was = on.contains(id);
                    t.toggle(id);
                    TeslaMapsConfig.save();
                    invalidate();
                    GuiSounds.toggle(!was);
                } else if (t.hasColors()) {
                    colorId = id;
                    editingColor = true;
                    s.beginEdit(this, String.format("%06X", swatch(id) & 0xFFFFFF), 6, v -> {
                        if (v.length() == 6 && v.chars().allMatch(c -> Character.digit(c, 16) >= 0)) {
                            t.setColor(colorId, v.toUpperCase(Locale.ROOT));
                        }
                    });
                }
                return true;
            }
            if (left(button) && hasActions() && my >= actionsY && my < actionsY + BUTTON_H) {
                String[] labels = actionLabels();
                int bw = actionWidth(labels.length);
                for (int i = 0; i < labels.length; i++) {
                    int bx = listX + i * (bw + 6);
                    if (mx < bx || mx > bx + bw) continue;
                    GuiSounds.press();
                    if (labels[i].startsWith("Pick")) {
                        String id = t.pick();
                        if (id != null && !t.isSelected(id)) {
                            t.toggle(id);
                            TeslaMapsConfig.save();
                        }
                    } else if (labels[i].startsWith("Sure")) {
                        t.clearAll();
                        TeslaMapsConfig.save();
                        clearArmed = 0;
                    } else {
                        clearArmed = System.currentTimeMillis();
                    }
                    invalidate();
                }
            }
            return true;
        }

        @Override
        boolean scroll(double mx, double my, double v) {
            if (!expanded || my < listY || my >= listY + VIEW_ROWS * ITEM_H + 4) return false;
            int max = Math.max(0, rows().size() - VIEW_ROWS);
            scroll = Math.clamp(scroll - (int) Math.signum(v), 0, max);
            return true;
        }
    }

    // ------------------------------------------------------------------ hud line order

    static final class LineOrder extends NiaRow {
        private static final int HEAD = 18, LINE = 16;
        final MapConfigScreen.LineOrderEntry t;
        private List<String> order;
        private int dragging = -1;
        private int headH = HEAD;

        LineOrder(NiaConfigScreen s, MapConfigScreen.LineOrderEntry t) {
            super(s, t);
            this.t = t;
        }

        @Override
        boolean inlineDesc() { return false; }

        private List<String> order() {
            if (order == null) order = new ArrayList<>(com.teslamaps.utils.LineOrder.resolved(t.id()));
            return order;
        }

        @Override
        int labelMaxWidth(int w) { return Math.max(1, w - 50); }

        @Override
        void layout(Font font, int w) {
            super.layout(font, w);
            headH = Math.max(HEAD, height);
            height = headH + order().size() * LINE + 4;
        }

        private int resetX(Font font) { return x + width - NiaRender.width(font, "Reset") - 4; }

        @Override
        void render(GuiGraphicsExtractor g, Font font, int mx, int my, NiaTheme theme, int opacity) {
            drawLabel(g, font, x, headH, textColor(opacity));
            boolean custom = com.teslamaps.utils.LineOrder.customized(t.id());
            int rx = resetX(font);
            boolean rHover = custom && mx >= rx - 3 && mx <= x + width && my >= y && my < y + headH;
            NiaRender.text(g, font, "Reset", rx, centeredY(y, headH, font.lineHeight),
                    !custom ? NiaRender.withAlpha(0xFFFFFF, Math.min(60, opacity))
                            : rHover ? NiaRender.withAlpha(theme.accentColor(), Math.min(255, opacity))
                            : NiaRender.withAlpha(theme.trinaryText(), Math.min(200, opacity)));
            var def = com.teslamaps.utils.LineOrder.def(t.id());
            List<String> o = order();
            int top = y + headH;
            for (int i = 0; i < o.size(); i++) {
                String k = o.get(i);
                boolean hidden = k.startsWith("-");
                String key = hidden ? k.substring(1) : k;
                int ry = top + i * LINE;
                boolean hover = mx >= x && mx <= x + width && my >= ry && my < ry + LINE;
                if (i == dragging) NiaRender.roundedRect(g, x, ry, width, LINE, 4, NiaRender.withAlpha(theme.accentColor(), Math.min(40, opacity)));
                else if (hover && dragging < 0) NiaRender.roundedRect(g, x, ry, width, LINE, 4, NiaRender.withAlpha(0xFFFFFF, Math.min(12, opacity)));
                int ty = ry + (LINE - font.lineHeight) / 2 + 1;
                NiaRender.text(g, font, "=", x + 5, ty, NiaRender.withAlpha(theme.trinaryText(), Math.min(160, opacity)));
                int sx = x + width - Toggle.SWITCH_WIDTH - 4;
                String name = def != null ? com.teslamaps.utils.LineOrder.label(def, key) : key;
                NiaRender.text(g, font, NiaRender.ellipsize(font, name, sx - x - 24), x + 16, ty,
                        hidden ? NiaRender.withAlpha(0xFFFFFF, Math.min(110, opacity)) : textColor(opacity));
                Toggle.renderToggle(g, theme, sx, ry + (LINE - Toggle.SWITCH_HEIGHT) / 2, hidden ? 0 : 1, opacity, false);
            }
        }

        @Override
        boolean mouseClicked(double mx, double my, int button) {
            if (!left(button) || !contains(mx, my)) return false;
            if (my < y + headH) {
                if (com.teslamaps.utils.LineOrder.customized(t.id()) && mx >= resetX(Minecraft.getInstance().font) - 3) {
                    GuiSounds.press();
                    com.teslamaps.utils.LineOrder.reset(t.id());
                    TeslaMapsConfig.save();
                    order = null;
                }
                return true;
            }
            List<String> o = order();
            int i = (int) ((my - y - headH) / LINE);
            if (i < 0 || i >= o.size()) return true;
            if (mx >= x + width - Toggle.SWITCH_WIDTH - 8) {
                String k = o.get(i);
                boolean hidden = k.startsWith("-");
                o.set(i, hidden ? k.substring(1) : "-" + k);
                com.teslamaps.utils.LineOrder.save(t.id(), o);
                TeslaMapsConfig.save();
                GuiSounds.toggle(hidden);
            } else {
                dragging = i;
            }
            return true;
        }

        @Override
        boolean mouseDragged(double mx, double my) {
            if (dragging < 0) return false;
            List<String> o = order();
            int target = Math.clamp((int) ((my - y - headH) / LINE), 0, o.size() - 1);
            if (target != dragging) {
                o.add(target, o.remove(dragging));
                dragging = target;
                GuiSounds.step(target / (float) Math.max(1, o.size() - 1));
            }
            return true;
        }

        @Override
        boolean mouseReleased(double mx, double my) {
            if (dragging < 0) return false;
            dragging = -1;
            com.teslamaps.utils.LineOrder.save(t.id(), order());
            TeslaMapsConfig.save();
            return true;
        }
    }

    // ------------------------------------------------------------------ everything else: drawn by the row itself

    static final class Delegate extends NiaRow {
        Delegate(NiaConfigScreen s, MapConfigScreen.SettingsEntry e) {
            super(s, e);
        }

        @Override
        boolean inlineDesc() { return false; }

        @Override
        void layout(Font font, int w) {
            width = w;
            entry.reposition(x, w);
            height = entry.getHeight();
        }

        @Override
        void render(GuiGraphicsExtractor g, Font font, int mx, int my, NiaTheme theme, int opacity) {
            if (opacity < 128) return;
            entry.reposition(x, width);
            entry.render(g, s.model, y, mx, my, s.frameClicked && contains(mx, my), s.frameMouseDown);
        }

        @Override
        boolean mouseClicked(double mx, double my, int button) {
            return contains(mx, my);
        }

        @Override
        boolean scroll(double mx, double my, double v) {
            return entry.scrollAt((int) mx, (int) my, y, v);
        }
    }
}
