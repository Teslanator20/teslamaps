package com.teslamaps.screen.nia;

import com.teslamaps.render.gui.GuiSounds;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;

/** One group card: folding header, then a row per feature with its sub-options underneath. */
final class NiaSection {
    private static final int HEADER_H = 26;
    private static final int PAD_X = 14;
    private static final int BOTTOM_PAD = 4;
    private static final int KID_INSET = 12;
    private static final int KID_GAP = 1;
    private static final int KID_PAD = 5;
    private static final int INDENT_STEP = 10;

    /** Groups the user flipped from their default and features whose sub-options are open, kept for the session. */
    static final Set<String> FOLDED = new HashSet<>();
    static final Set<String> OPEN = new HashSet<>();

    static final class Feature {
        final NiaRow main;
        final List<NiaRow> kids = new ArrayList<>();
        final String key;
        boolean open;
        private final Animation kidsH = new Animation(Animation.Easing.EASE_OUT_EXPO, 220);
        private final int[] depth = new int[8];
        private final NiaRow[] parents = new NiaRow[8];
        private int y, kidsFull;

        /** With a filter, only the sub-options it keeps are shown, opened. */
        Feature(NiaConfigScreen s, NiaLayout.Item item, String key, Predicate<NiaLayout.Node> keep, String where) {
            this.key = key;
            main = NiaRow.of(s, item.main.entry);
            main.desc = item.main.desc;
            main.where = where;
            boolean filter = keep != null;
            for (NiaLayout.Node n : item.kids) {
                if (filter && !keep.test(n)) continue;
                NiaRow r = NiaRow.of(s, n.entry);
                r.desc = n.desc;
                r.compact = true;
                kids.add(r);
            }
            main.controlOnly = !kids.isEmpty();
            open = !kids.isEmpty() && (filter || OPEN.contains(key));
        }

        private void visibility() {
            int n = 0;
            for (NiaRow r : kids) {
                while (n > 0 && depth[n - 1] >= r.indent) n--;
                boolean hidden = false;
                for (int i = 0; i < n; i++) {
                    if (!((NiaRow.Toggle) parents[i]).t.value()) { hidden = true; break; }
                }
                r.visible = !hidden;
                if (r instanceof NiaRow.Toggle && n < 8) {
                    depth[n] = r.indent;
                    parents[n] = r;
                    n++;
                }
            }
        }

        private int kidIndent(NiaRow r) {
            return Math.clamp((r.indent - 2) / 2, 0, 4) * INDENT_STEP;
        }

        int layout(Font font, int w) {
            main.layout(font, w);
            kidsFull = 0;
            if (!kids.isEmpty() && (open || kidsH.getValue() > 0.5)) {
                visibility();
                int h = KID_PAD;
                for (NiaRow r : kids) {
                    if (!r.visible) continue;
                    r.layout(font, w - KID_INSET - 4 - kidIndent(r));
                    h += r.getHeight() + KID_GAP;
                }
                kidsFull = h + KID_PAD;
            }
            if (open) {
                kidsH.setDuration(Math.clamp(kidsFull * 2L, 160, 380));
                kidsH.run(kidsFull);
            } else {
                kidsH.run(0);
            }
            return height();
        }

        void snap() {
            kidsH.setValue(open ? kidsFull : 0);
        }

        int height() {
            return main.getHeight() + (int) Math.round(kidsH.getValue());
        }
    }

    /** Compact jump row: opens a group somewhere else. */
    record Link(String text, String count, Runnable action) {}

    private static final int LINK_H = 20;
    private static final int FOOTER_H = 20;

    final NiaConfigScreen s;
    final String key;
    final String title;
    String count;
    final boolean search;
    final List<Feature> items = new ArrayList<>();
    final List<Link> links = new ArrayList<>();
    String footer;
    Runnable footerAction;
    private int itemsH;
    private final Animation body = new Animation(Animation.Easing.EASE_OUT_EXPO, 240);
    private boolean folded;
    private boolean snapped;
    private int x, y, width;
    private int clipTop = Integer.MIN_VALUE, clipBottom = Integer.MAX_VALUE;
    private int bodyFull;

    private final boolean openByDefault;

    NiaSection(NiaConfigScreen s, String key, String title, List<NiaLayout.Item> source, boolean search, String query,
               boolean openByDefault) {
        this(s, key, title, source, null, null, search, openByDefault);
    }

    NiaSection(NiaConfigScreen s, String key, String title, List<NiaLayout.Item> source, List<String> wheres,
               List<Predicate<NiaLayout.Node>> filters, boolean search, boolean openByDefault) {
        this.openByDefault = openByDefault;
        this.s = s;
        this.key = key;
        this.title = title.toUpperCase(Locale.ROOT);
        this.search = search;
        int n = 0;
        for (int i = 0; i < source.size(); i++) {
            NiaLayout.Item it = source.get(i);
            items.add(new Feature(s, it, key + "#" + it.label(), filters == null ? null : filters.get(i),
                    wheres == null ? null : wheres.get(i)));
            if (!(it.main.entry instanceof com.teslamaps.screen.MapConfigScreen.InfoEntry)) n++;
            for (NiaLayout.Node k : it.kids) {
                if (!(k.entry instanceof com.teslamaps.screen.MapConfigScreen.InfoEntry) && !k.entry.isLabel()) n++;
            }
        }
        this.count = Integer.toString(n);
        this.folded = !search && (FOLDED.contains(key) == openByDefault);
    }

    void setFolded(boolean f) {
        folded = f;
        if (!search) {
            if (folded == openByDefault) FOLDED.add(key);
            else FOLDED.remove(key);
        }
    }

    List<NiaRow> rows() {
        List<NiaRow> out = new ArrayList<>();
        for (Feature f : items) {
            out.add(f.main);
            out.addAll(f.kids);
        }
        return out;
    }

    void setPosition(int x, int y, int width) {
        this.x = x;
        this.y = y;
        this.width = width;
    }

    void setViewportClip(int top, int bottom) {
        clipTop = top;
        clipBottom = bottom;
    }

    int getHeight() {
        return HEADER_H + (int) Math.round(body.getValue());
    }

    /** Layout and animation step; also for cards outside the viewport. */
    void update(Font font) {
        int w = width - PAD_X * 2;
        int h = 0;
        boolean live = !folded || body.getValue() > 0.5;
        if (live) {
            for (Feature f : items) {
                f.y = h;
                h += f.layout(font, w);
            }
            itemsH = h;
            bodyFull = h + extraH() + BOTTOM_PAD;
        }
        if (!snapped) {
            snapped = true;
            for (Feature f : items) f.snap();
            int hh = 0;
            for (Feature f : items) {
                f.y = hh;
                hh += f.height();
            }
            itemsH = hh;
            bodyFull = hh + extraH() + BOTTOM_PAD;
            body.setValue(folded ? 0 : bodyFull);
            return;
        }
        body.setDuration(Math.clamp(bodyFull, 180L, 420L));
        body.run(folded ? 0 : bodyFull);
    }

    private int extraH() {
        return links.size() * LINK_H + (footer != null ? FOOTER_H : 0);
    }

    private void renderExtras(GuiGraphicsExtractor g, Font font, int mx, int my, int top, int visTop, int visBottom) {
        int rx = x + PAD_X, rw = width - PAD_X * 2;
        int ly = top + itemsH;
        boolean inView = my >= visTop && my < visBottom && mx >= x && mx <= x + width;
        for (Link l : links) {
            boolean hover = inView && my >= ly && my < ly + LINK_H;
            if (ly != top) g.fill(rx, ly, rx + rw, ly + 1, 0x10FFFFFF);
            if (hover) NiaRender.roundedRect(g, x + 4, ly + 1, width - 8, LINK_H - 1, 6, 0x0CFFFFFF);
            int ty = ly + (LINK_H - font.lineHeight) / 2 + 1;
            int cw = NiaRender.width(font, l.count());
            NiaRender.text(g, font, NiaRender.ellipsize(font, l.text(), rw - cw - 24), rx, ty, hover ? 0xFFF2F4F7 : 0xFFC4CAD4);
            NiaRender.text(g, font, l.count(), rx + rw - 14 - cw, ty, 0xFF5E6775);
            NiaIcons.draw(g, font, "chevron-right", rx + rw - 4, ly + LINK_H / 2f, hover ? 0xFFF2F4F7 : 0xFF6B7482, 0.65f);
            ly += LINK_H;
        }
        if (footer != null) {
            boolean hover = inView && my >= ly && my < ly + FOOTER_H;
            if (ly != top) g.fill(rx, ly, rx + rw, ly + 1, 0x10FFFFFF);
            int fw = NiaRender.width(font, footer);
            int fx = x + (width - fw) / 2 - 6;
            NiaRender.text(g, font, footer, fx, ly + (FOOTER_H - font.lineHeight) / 2 + 1, hover ? 0xFFF2F4F7 : 0xFF8B94A3);
            NiaIcons.draw(g, font, "chevron-down", fx + fw + 8, ly + FOOTER_H / 2f, hover ? 0xFFF2F4F7 : 0xFF8B94A3, 0.65f);
        }
    }

    void render(GuiGraphicsExtractor g, Font font, int mx, int my, NiaTheme theme) {
        update(font);
        int total = getHeight();
        NiaRender.surface(g, x, y, width, total, 10, theme.card(), theme.line());

        boolean inView = my >= clipTop && my < clipBottom;
        boolean headHover = inView && mx >= x && mx <= x + width && my >= y && my < y + HEADER_H;
        int head = headHover ? 0xFFF2F4F7 : 0xFFB6BDC9;
        NiaIcons.draw(g, font, folded ? "chevron-right" : "chevron-down", x + 14, y + HEADER_H / 2f, head, 0.8f);
        NiaRender.text(g, font, title, x + 24, y + (HEADER_H - font.lineHeight) / 2 + 1, head);
        NiaRender.text(g, font, count, x + 30 + NiaRender.width(font, title), y + (HEADER_H - font.lineHeight) / 2 + 1, 0xFF5E6775);

        if (total <= HEADER_H + 1) return;
        int top = y + HEADER_H, bottom = y + total;
        NiaRender.pushClip(g, x, top, x + width, bottom);
        int visTop = Math.max(top, clipTop), visBottom = Math.min(bottom, clipBottom);
        int rx = x + PAD_X, rw = width - PAD_X * 2;
        boolean first = true;
        for (Feature f : items) {
            int fy = top + f.y;
            int fh = f.height();
            if (fy + fh <= visTop || fy >= visBottom) {
                first = false;
                continue;
            }
            NiaRow m = f.main;
            if (!first) g.fill(rx, fy, rx + rw, fy + 1, theme.line());
            first = false;
            m.setPosition(rx, fy);
            boolean hover = my >= visTop && my < visBottom && mx >= x && mx <= x + width && my >= fy && my < fy + m.getHeight();
            if (hover && !(m instanceof NiaRow.Info)) {
                NiaRender.roundedRect(g, x + 4, fy + 1, width - 8, m.getHeight() - 1, 6, 0x08FFFFFF);
                s.hoverRow = m;
            }
            if (!f.kids.isEmpty()) {
                NiaIcons.draw(g, font, f.open ? "chevron-down" : "chevron-right", x + 7, fy + m.getHeight() / 2f,
                        hover ? 0xFFDDE2EA : 0xFF6B7482, 0.65f);
            }
            m.render(g, font, mx, my, theme, 255);

            int kh = fh - m.getHeight();
            if (kh <= 1) continue;
            int ky = fy + m.getHeight();
            NiaRender.pushClip(g, x, ky, x + width, ky + kh);
            NiaRender.roundedRect(g, rx, ky, rw, f.kidsFull - 3, 7, theme.inset());
            int cy = ky + KID_PAD;
            int kTop = Math.max(visTop, ky), kBottom = Math.min(visBottom, ky + kh);
            for (NiaRow r : f.kids) {
                if (!r.visible) continue;
                int ind = f.kidIndent(r);
                r.setPosition(rx + KID_INSET + ind, cy);
                if (cy + r.getHeight() > kTop && cy < kBottom) {
                    r.render(g, font, mx, my, theme, 255);
                    if (my >= kTop && my < kBottom && r.contains(mx, my)) s.hoverRow = r;
                }
                cy += r.getHeight() + KID_GAP;
            }
            NiaRender.popClip(g);
        }
        if (extraH() > 0) renderExtras(g, font, mx, my, top, visTop, visBottom);
        NiaRender.popClip(g);
    }

    boolean mouseClicked(double mx, double my, int button) {
        if (my < clipTop || my >= clipBottom) return false;
        if (mx < x || mx > x + width || my < y || my >= y + getHeight()) return false;
        if (my < y + HEADER_H) {
            if (NiaRow.left(button)) {
                folded = !folded;
                if (!search) {
                    if (folded == openByDefault) FOLDED.add(key);
                    else FOLDED.remove(key);
                }
                GuiSounds.fold(!folded);
            }
            return true;
        }
        if (folded) return true;
        int ly = y + HEADER_H + itemsH;
        if (my >= ly && extraH() > 0) {
            if (!NiaRow.left(button)) return true;
            int i = (int) ((my - ly) / LINK_H);
            if (i < links.size()) {
                GuiSounds.select();
                links.get(i).action().run();
            } else if (footer != null && my < ly + links.size() * LINK_H + FOOTER_H) {
                GuiSounds.fold(true);
                footerAction.run();
            }
            return true;
        }
        for (Feature f : items) {
            NiaRow m = f.main;
            if (my >= m.y && my < m.y + m.getHeight()) {
                if (!f.kids.isEmpty() && NiaRow.left(button) && !(m.contains(mx, my) && m.overControl(mx, my))) {
                    f.open = !f.open;
                    if (f.open) OPEN.add(f.key);
                    else OPEN.remove(f.key);
                    GuiSounds.fold(f.open);
                    return true;
                }
                m.mouseClicked(mx, my, button);
                return true;
            }
            if (!f.open) continue;
            for (NiaRow r : f.kids) {
                if (r.visible && r.mouseClicked(mx, my, button)) return true;
            }
        }
        return true;
    }

    boolean mouseDragged(double mx, double my) {
        for (Feature f : items) {
            if (f.main.mouseDragged(mx, my)) return true;
            for (NiaRow r : f.kids) if (r.mouseDragged(mx, my)) return true;
        }
        return false;
    }

    boolean mouseReleased(double mx, double my) {
        boolean any = false;
        for (Feature f : items) {
            any |= f.main.mouseReleased(mx, my);
            for (NiaRow r : f.kids) any |= r.mouseReleased(mx, my);
        }
        return any;
    }
}
