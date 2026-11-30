package com.teslamaps.screen.nia;

import com.mojang.blaze3d.platform.InputConstants;
import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.render.gui.GuiSounds;
import com.teslamaps.screen.HudEditScreen;
import com.teslamaps.screen.MapConfigScreen;
import com.teslamaps.screen.ScreenFit;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** The config screen: sidebar pages, tabs, group cards. Layout lives in config_layout.txt. */
public class NiaConfigScreen extends Screen {
    static final int LEFT = InputConstants.MOUSE_BUTTON_LEFT;
    static final int RIGHT = InputConstants.MOUSE_BUTTON_RIGHT;

    public static final String[] SIZES = {"Auto", "Smaller", "Larger"};
    public static final String[] ROW_DESC = {"Hover", "Always"};

    /** Narrow panels keep only the sidebar icons. */
    private int sideW() { return panelW < 520 ? 46 : 160; }

    private boolean slim() { return panelW < 520; }
    private static final int ROUND = 14;
    private static final int MODULE_GAP = 8;
    private static final int MIN_PANEL_W = 420;
    private static final int MIN_PANEL_H = 250;
    private static final int MAX_PANEL_W = 1100;
    private static final int MAX_PANEL_H = 800;
    private static final int DEFAULT_PANEL_W = 700;
    private static final int DEFAULT_PANEL_H = 490;
    private static final int SCREEN_MARGIN = 12;
    private static final int TAB_H = 20;
    private static final int TAB_STRIDE = 22;
    private static final int SUB_H = 17;
    private static final int CAPTION_H = 22;
    private static final int BRAND_H = 46;
    private static final int HEADER_H = 46;
    private static final int TABS_H = 24;
    private static final long DESC_DELAY_MS = 500;
    private static final int TEXT = 0xFFF2F4F7, TEXT_DIM = 0xFF8B94A3, TEXT_FAINT = 0xFF5E6775;

    private String fontName;
    public static final String[] THEMES = NiaTheme.NAMES, FONTS = NiaTheme.FONTS;

    private final Screen parent;
    final NiaModel model;
    private int seenBuild = -1;

    private final Animation scaleAnim = new Animation(Animation.Easing.EASE_OUT_EXPO, 300);
    private final Animation opacityAnim = new Animation(Animation.Easing.EASE_OUT_EXPO, 300);
    private boolean closing;
    private double animTime;

    /** Own scale on top of the GUI scale, so the screen looks the same at every setting. */
    private float ui = 1f;
    private int vw, vh;

    private int panelW, panelH, moduleW;
    private float panelX, panelY;
    private boolean dragging;
    private double dragOffX, dragOffY;
    private int resizeEdge;
    private float resizeStartW, resizeStartH;

    private record Side(String caption, String name, String icon, NiaLayout.Page page) {}

    private List<NiaLayout.Page> pages = List.of();
    private final List<Side> side = new ArrayList<>();
    private double sidebarScroll, sidebarScrollTarget;
    private int sidebarMax;
    private String selected = "Map";
    private NiaLayout.Page page;
    private static final Map<String, Integer> TAB = new HashMap<>();
    private boolean searchMode;

    private final Map<String, List<NiaSection>> cards = new HashMap<>();
    private List<NiaSection> activeComps = new ArrayList<>();
    private final List<NiaSection> searchResults = new ArrayList<>();
    boolean sectionsDirty;
    private EditBox searchBox;
    private String searchQuery = "";
    private static String lastSearch = "";
    private double scroll, scrollTarget;
    private long lastFrameTime;

    private EditBox editor;
    private NiaRow editTarget;
    private boolean editorPlaced;
    private Consumer<String> editListener;

    boolean frameClicked, frameMouseDown;
    private boolean wasDown, wasRightDown;
    NiaRow hoverRow;
    private NiaRow descRow;
    private long descStart;
    private String tipText, tipFor;
    private List<FormattedCharSequence> tipLines;
    private long resetArmedAt;
    private boolean contentHovered;
    private String jumpTab;
    private final List<int[]> tabRects = new ArrayList<>();
    private final List<int[]> chipRects = new ArrayList<>();
    private final String version;
    private int hintFor;

    public static Screen create(Screen parent) {
        return new NiaConfigScreen(parent, MapConfigScreen.View.ALL);
    }

    public static Screen create(Screen parent, MapConfigScreen.View view) {
        return new NiaConfigScreen(parent, view);
    }

    public static Screen withSearch(MapConfigScreen.View view, String query) {
        lastSearch = query == null ? "" : query;
        return new NiaConfigScreen(null, view);
    }

    public boolean isBindingKey() {
        return model.isBindingKey() || editTarget != null;
    }

    /** Rows rebuilt from the config, e.g. after a backup restore. */
    public void rebuild() {
        rebuildModel();
    }

    /** Dev: writes every category with its rows to a file. */
    public void dump(java.nio.file.Path file) throws java.io.IOException {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, List<MapConfigScreen.SettingsEntry>> c : model.categories().entrySet()) {
            sb.append("## ").append(c.getKey()).append((char) 10);
            for (MapConfigScreen.SettingsEntry e : c.getValue()) {
                String type = e.isLabel() ? "LABEL" : e.getClass().getSimpleName().replace("Entry", "");
                sb.append(type).append(model.isFresh(e) ? "*" : "").append(" |").append(e.getLabel()).append('|');
                if (e.description() != null) sb.append(" :: ").append(e.description());
                sb.append((char) 10);
            }
        }
        java.nio.file.Files.writeString(file, sb.toString());
    }

    private NiaConfigScreen(Screen parent, MapConfigScreen.View view) {
        super(Component.literal("TeslaMaps"));
        this.parent = parent;
        this.model = new NiaModel(view);
        this.version = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("teslamaps")
                .map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
    }

    private NiaTheme theme() {
        double mul = animTime < 1.0 ? opacityAnim.getValue() : 1.0;
        TeslaMapsConfig c = TeslaMapsConfig.get();
        return NiaTheme.base(c).configured(c.niaOpacity, mul);
    }

    private void computeScale() {
        double gs = minecraft.getWindow().getGuiScale();
        double px = Math.min(minecraft.getWindow().getHeight() / 540.0, minecraft.getWindow().getWidth() / 900.0);
        int idx = 0;
        float[] sc = NiaRender.SCALES;
        for (int i = 0; i < sc.length; i++) if (sc[i] <= px + 0.001) idx = i;
        String mode = TeslaMapsConfig.get().niaScale;
        if ("Smaller".equals(mode)) idx--;
        else if ("Larger".equals(mode)) idx++;
        float best = sc[Math.clamp(idx, 0, sc.length - 1)];
        if (mode != null && !mode.isEmpty() && Character.isDigit(mode.charAt(0))) {
            try {
                float want = Float.parseFloat(mode);
                for (float f : sc) if (Math.abs(f - want) < 0.01f) best = f;
            } catch (NumberFormatException ignored) {
            }
        }
        px = best;
        NiaRender.guiScale = (float) gs;
        if (best != NiaRender.px) {
            NiaRender.px = best;
            fontName = null;
        }
        float s = (float) (px / gs);
        ui = Math.abs(s - 1f) < 0.01f ? 1f : s;
        vw = (int) Math.ceil(width / ui);
        vh = (int) Math.ceil(height / ui);
    }

    @Override
    protected void init() {
        computeScale();
        fontName = TeslaMapsConfig.get().niaFont;
        NiaRender.style = NiaRender.fontStyle(fontName);
        NiaRender.title = NiaRender.titleStyle(fontName);
        if (seenBuild < 0) model.init(width, height);
        TeslaMapsConfig c = TeslaMapsConfig.get();
        if (c.cfgPanelW <= 0 || c.cfgPanelH <= 0) setPanelSize(autoW(), autoH());
        else setPanelSize(c.cfgPanelW, c.cfgPanelH);
        panelX = (vw - panelW) / 2.0f;
        panelY = (vh - panelH) / 2.0f;
        closing = false;
        resizeEdge = 0;

        searchBox = new EditBox(font, 0, 0, 100, 9, Component.literal("Search"));
        searchBox.setBordered(false);
        NiaRender.applyFont(searchBox);
        searchBox.setTextColor(TEXT);
        searchBox.setHint(NiaRender.styled("Search settings").copy().withColor(TEXT_FAINT & 0xFFFFFF));
        searchBox.setResponder(q -> {
            searchQuery = q;
            lastSearch = q;
            updateSearch();
        });
        addRenderableWidget(searchBox);

        editor = new EditBox(font, 0, 0, 30, 9, Component.literal("Value"));
        editor.setBordered(false);
        NiaRender.applyFont(editor);
        editor.setTextColor(0xFFFFFFFF);
        editor.setResponder(v -> { if (editListener != null) editListener.accept(v); });
        editor.visible = false;
        addRenderableWidget(editor);
        editTarget = null;
        searchBox.setValue(lastSearch);
        String[] jump = NiaModel.takeJump();
        if (jump != null) {
            jumpTab = jump[0];
            String q = jump[1] == null ? "" : jump[1].toLowerCase(Locale.ROOT);
            boolean hits = false;
            if (!q.isEmpty()) {
                for (List<MapConfigScreen.SettingsEntry> l : model.categories().values()) {
                    for (MapConfigScreen.SettingsEntry e : l) {
                        if (!e.isLabel() && (e.matchesSearch(q) || e.matchesMeta(q))) { hits = true; break; }
                    }
                    if (hits) break;
                }
            }
            searchBox.setValue(hits ? jump[1] : "");
        }

        scaleAnim.setEasing(Animation.Easing.EASE_OUT_EXPO);
        scaleAnim.setDuration(300);
        scaleAnim.setValue(1);
        scaleAnim.run(1);
        opacityAnim.setEasing(Animation.Easing.EASE_OUT_EXPO);
        opacityAnim.setDuration(300);
        opacityAnim.setValue(0);
        opacityAnim.run(1);
        lastFrameTime = System.currentTimeMillis();

        ScreenFit.clamp(this);
    }

    // ---------------------------------------------------------------- model -> pages

    void rebuildModel() {
        model.init(width, height);
    }

    private void rebuildFromModel() {
        boolean first = seenBuild < 0;
        seenBuild = model.builds;
        cards.clear();
        pages = NiaLayout.build(model.categories(), model.sections());
        side.clear();
        boolean adm = model.view() == MapConfigScreen.View.ADM;
        if (!adm) {
            side.add(new Side("OVERVIEW", null, null, null));
            side.add(new Side(null, NiaModel.TURNED_ON, "check", null));
            if (model.groups().containsKey(NiaModel.NEW_OPTIONS)) side.add(new Side(null, NiaModel.NEW_OPTIONS, "sparkles", null));
        }
        String section = null;
        for (NiaLayout.Page p : pages) {
            if (!p.section.equals(section)) {
                section = p.section;
                side.add(new Side(section.toUpperCase(Locale.ROOT), null, null, null));
            }
            side.add(new Side(null, p.name, p.icon, p));
        }
        if (first) {
            String remembered = model.view() == MapConfigScreen.View.ALL ? TeslaMapsConfig.get().lastConfigCategory : null;
            NiaLayout.Page p = pageFor(remembered);
            if (p != null) selected = p.name;
            p = pageFor(jumpTab);
            if (p != null) selected = p.name;
            if (NiaModel.newMode() && model.groups().containsKey(NiaModel.NEW_OPTIONS)) selected = NiaModel.NEW_OPTIONS;
            jumpTab = null;
        }
        if (!isSideItem(selected)) selected = pages.isEmpty() ? NiaModel.TURNED_ON : pages.getFirst().name;
        selectPage(selected, false);
        updateSearch();
    }

    private boolean isSideItem(String name) {
        for (Side s : side) if (s.name != null && s.name.equals(name)) return true;
        return false;
    }

    /** Page by its own name, by a category it is the home of, or by a category it shows rows of. */
    private NiaLayout.Page pageFor(String name) {
        if (name == null) return null;
        for (NiaLayout.Page p : pages) if (p.name.equals(name)) return p;
        for (NiaLayout.Page p : pages) if (p.cats.contains(name)) return p;
        List<MapConfigScreen.SettingsEntry> l = model.categories().get(name);
        if (l == null) return null;
        for (MapConfigScreen.SettingsEntry e : l) {
            if (e.isLabel()) continue;
            for (NiaLayout.Page p : pages) for (MapConfigScreen.SettingsEntry pe : p.entries()) if (pe == e) return p;
        }
        return null;
    }

    private int tabOf(NiaLayout.Page p) {
        return Math.clamp(TAB.getOrDefault(p.name, 0), 0, Math.max(0, p.tabs.size() - 1));
    }

    private List<NiaSection> cardsOf(NiaLayout.Page p, int tab) {
        String key = p.name + "/" + tab;
        List<NiaSection> cached = cards.get(key);
        if (cached != null) return cached;
        List<NiaSection> out = new ArrayList<>();
        NiaLayout.Tab t = p.tabs.get(tab);
        for (NiaLayout.Group g : t.groups) {
            out.add(new NiaSection(this, p.name + "/" + t.name + "/" + g.title, g.title, g.items, false, null, t.groups.size() == 1));
        }
        cards.put(key, out);
        return out;
    }

    private void selectPage(String name, boolean resetScroll) {
        endEdit();
        selected = name;
        page = null;
        for (NiaLayout.Page p : pages) if (p.name.equals(name)) page = p;
        if (resetScroll) scroll = scrollTarget = 0;
        if (page != null && model.view() == MapConfigScreen.View.ALL) TeslaMapsConfig.get().lastConfigCategory = name;
        scrollSidebarTo(name);
        rebuildActive();
    }

    private void rebuildActive() {
        sectionsDirty = false;
        if (searchMode) {
            activeComps = searchResults;
            return;
        }
        List<NiaSection> list = new ArrayList<>();
        if (NiaModel.TURNED_ON.equals(selected)) {
            for (NiaLayout.Page p : pages) {
                List<NiaLayout.Item> on = new ArrayList<>();
                for (NiaLayout.Tab t : p.tabs) for (NiaLayout.Group g : t.groups) for (NiaLayout.Item it : g.items) {
                    if (it.main.entry instanceof MapConfigScreen.ToggleEntry te && te.value()) on.add(it);
                }
                if (!on.isEmpty()) list.add(new NiaSection(this, "on/" + p.name, p.name, on, true, null, true));
            }
            activeComps = list;
            return;
        }
        if (NiaModel.NEW_OPTIONS.equals(selected)) {
            Map<String, String> titles = new HashMap<>();
            for (Map.Entry<String, List<NiaLayout.Item>> b : NiaLayout.blocks(model.newRows(), 0, titles).entrySet()) {
                if (b.getValue().isEmpty()) continue;
                String title = titles.getOrDefault(b.getKey(), NiaModel.NEW_OPTIONS);
                list.add(new NiaSection(this, "new/" + b.getKey(), title, b.getValue(), true, null, true));
            }
            activeComps = list;
            return;
        }
        if (page != null && onlyOn) {
            NiaLayout.Tab t = page.tabs.get(tabOf(page));
            for (NiaLayout.Group g : t.groups) {
                List<NiaLayout.Item> on = new ArrayList<>();
                for (NiaLayout.Item it : g.items) if (isOn(it)) on.add(it);
                if (on.isEmpty()) continue;
                NiaSection sec = new NiaSection(this, "onf/" + page.name + "/" + t.name + "/" + g.title, g.title, on, true, null, true);
                sec.count = Integer.toString(on.size());
                list.add(sec);
            }
            activeComps = list;
            return;
        }
        activeComps = page == null ? list : cardsOf(page, tabOf(page));
    }

    private static final int BEST_SHOWN = 15;
    private static final String DESC_KEY = "search/desc";
    private static boolean onlyOn;
    private boolean showAll;
    private String searchedFor = "";
    private int searchCount;
    private String pendingKey;
    private long pendingUntil;

    private static boolean wordStart(String label, String q) {
        for (int i = label.indexOf(q); i >= 0; i = label.indexOf(q, i + 1)) {
            if (i == 0 || !Character.isLetterOrDigit(label.charAt(i - 1))) return true;
        }
        return false;
    }

    private static boolean strongWord(NiaLayout.Node n, String label, String w) {
        return label.contains(w) || n.entry.matchesTags(w) || n.entry.matchesSearch(w);
    }

    /** 1 label starts with q, 2 a label word does, 3 label has every word, 4 via tags, 6 description, 0 miss. */
    static int tier(NiaLayout.Node n, String q, String[] words) {
        String label = n.entry.getLabel().trim().toLowerCase(Locale.ROOT);
        boolean all = true, inLabel = true;
        for (String w : words) {
            if (!label.contains(w)) inLabel = false;
            if (!strongWord(n, label, w)) { all = false; break; }
        }
        if (all) {
            if (label.startsWith(q)) return 1;
            if (wordStart(label, q)) return 2;
            return inLabel ? 3 : 4;
        }
        String desc = n.desc == null ? "" : n.desc.toLowerCase(Locale.ROOT);
        for (String w : words) if (!desc.contains(w) && !strongWord(n, label, w)) return 0;
        return 6;
    }

    private static boolean strong(int tier) { return tier >= 1 && tier <= 4; }

    private static boolean isOn(NiaLayout.Item it) {
        return it.main.entry instanceof MapConfigScreen.ToggleEntry te && te.value();
    }

    private record Hit(NiaLayout.Item item, int tier, String where, Predicate<NiaLayout.Node> keep) {}

    private void updateSearch() {
        endEdit();
        String q = searchQuery.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        if (!q.equals(searchedFor)) {
            searchedFor = q;
            showAll = false;
            NiaSection.FOLDED.remove(DESC_KEY);
            scroll = scrollTarget = 0;
        }
        boolean was = searchMode;
        searchMode = !q.isEmpty();
        buildSearch(q);
        if (searchMode || was) rebuildActive();
    }

    private void buildSearch(String q) {
        searchResults.clear();
        searchCount = 0;
        if (q.isEmpty()) return;
        String[] words = q.split(" ");
        List<Hit> best = new ArrayList<>(), desc = new ArrayList<>();
        List<NiaSection.Link> groups = new ArrayList<>();
        for (NiaLayout.Page p : pages) for (int ti = 0; ti < p.tabs.size(); ti++) {
            NiaLayout.Tab t = p.tabs.get(ti);
            for (NiaLayout.Group g : t.groups) {
                String where = p.name + "  ›  " + g.title;
                for (NiaLayout.Item it : g.items) {
                    if (it.main.entry instanceof MapConfigScreen.InfoEntry) continue;
                    if (onlyOn && !isOn(it)) continue;
                    int mt = tier(it.main, q, words);
                    if (strong(mt)) {
                        best.add(new Hit(it, mt, where, null));
                        continue;
                    }
                    boolean kidStrong = false, kidDesc = false;
                    for (NiaLayout.Node k : it.kids) {
                        int kt = tier(k, q, words);
                        if (strong(kt)) kidStrong = true;
                        else if (kt == 6) kidDesc = true;
                    }
                    if (kidStrong) best.add(new Hit(it, 5, where, k -> strong(tier(k, q, words))));
                    else if (mt == 6) desc.add(new Hit(it, 6, where, null));
                    else if (kidDesc) desc.add(new Hit(it, 6, where, k -> tier(k, q, words) > 0));
                }
                String title = g.title.toLowerCase(Locale.ROOT);
                boolean titleHit = true;
                for (String w : words) if (!title.contains(w)) { titleHit = false; break; }
                if (!titleHit) continue;
                int n = 0;
                for (NiaLayout.Item it : g.items) {
                    if (!(it.main.entry instanceof MapConfigScreen.InfoEntry) && (!onlyOn || isOn(it))) n++;
                }
                if (n == 0) continue;
                String path = p.tabs.size() > 1 && !t.name.equals(p.name) && !t.name.equals(g.title)
                        ? p.name + "  ›  " + t.name + "  ›  " + g.title : p.name + "  ›  " + g.title;
                NiaLayout.Page fp = p;
                int ftab = ti;
                String key = p.name + "/" + t.name + "/" + g.title;
                groups.add(new NiaSection.Link(path, n + (n == 1 ? " setting" : " settings"), () -> openGroup(fp, ftab, key)));
            }
        }
        best.sort(java.util.Comparator.comparingInt(Hit::tier));
        searchCount = best.size();
        if (!best.isEmpty()) {
            List<Hit> shown = showAll ? best : best.subList(0, Math.min(BEST_SHOWN, best.size()));
            NiaSection sec = section("search/best", "Best matches", shown, true, true);
            sec.count = Integer.toString(best.size());
            if (shown.size() < best.size()) {
                sec.footer = "Show all " + best.size();
                sec.footerAction = () -> {
                    showAll = true;
                    buildSearch(searchedFor);
                    rebuildActive();
                };
            }
            searchResults.add(sec);
        }
        if (!groups.isEmpty()) {
            NiaSection sec = section("search/groups", "Groups", List.of(), true, true);
            sec.links.addAll(groups);
            sec.count = Integer.toString(groups.size());
            searchResults.add(sec);
        }
        if (!desc.isEmpty()) {
            NiaSection sec = section(DESC_KEY, "Mentioned in descriptions", desc, false, false);
            sec.count = Integer.toString(desc.size());
            searchResults.add(sec);
        }
    }

    private NiaSection section(String key, String title, List<Hit> hits, boolean search, boolean open) {
        List<NiaLayout.Item> items = new ArrayList<>();
        List<String> wheres = new ArrayList<>();
        List<Predicate<NiaLayout.Node>> keeps = new ArrayList<>();
        for (Hit h : hits) {
            items.add(h.item());
            wheres.add(h.where());
            keeps.add(h.keep());
        }
        return new NiaSection(this, key, title, items, wheres, keeps, search, open);
    }

    /** Group-title hit: leaves the search and opens that group on its page. */
    private void openGroup(NiaLayout.Page p, int tab, String key) {
        searchBox.setValue("");
        TAB.put(p.name, tab);
        selectPage(p.name, true);
        for (NiaSection sec : activeComps) if (sec.key.equals(key)) sec.setFolded(false);
        pendingKey = key;
        pendingUntil = System.currentTimeMillis() + 700;
    }

    private void toggleOnlyOn() {
        onlyOn = !onlyOn;
        GuiSounds.toggle(onlyOn);
        endEdit();
        scroll = scrollTarget = 0;
        if (searchMode) buildSearch(searchedFor);
        rebuildActive();
    }

    // ---------------------------------------------------------------- shared inline editor

    boolean editing(NiaRow row) {
        return editTarget == row;
    }

    void beginEdit(NiaRow row, String value, int maxLength, Consumer<String> listener) {
        endEdit();
        editTarget = row;
        editListener = null;
        editor.setMaxLength(maxLength);
        editor.setValue(value);
        editor.moveCursorToEnd(false);
        editor.setHighlightPos(0);
        editListener = listener;
        editor.visible = true;
        editor.active = true;
        searchBox.setFocused(false);
        setFocused(editor);
        editor.setFocused(true);
        GuiSounds.press();
    }

    void placeEditor(int x, int y, int w, int h) {
        editor.setX(x);
        editor.setY(y + (h - 8) / 2);
        editor.setWidth(Math.max(4, w));
        editorPlaced = true;
    }

    void endEdit() {
        if (editTarget == null) return;
        editTarget = null;
        editListener = null;
        editor.visible = false;
        editor.setFocused(false);
        if (getFocused() == editor) setFocused(null);
        TeslaMapsConfig.save();
    }

    void tip(String text) {
        tipText = text;
    }

    // ---------------------------------------------------------------- render

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int realX, int realY, float dt) {
        NiaRender.resetClips();
        computeScale();
        int mouseX = (int) (realX / ui), mouseY = (int) (realY / ui);
        String f = TeslaMapsConfig.get().niaFont;
        if (f != fontName) {
            fontName = f;
            NiaRender.style = NiaRender.fontStyle(f);
            NiaRender.title = NiaRender.titleStyle(f);
            cards.clear();
            sectionsDirty = true;
        }
        if (model.builds != seenBuild) rebuildFromModel();
        if (sectionsDirty) rebuildActive();

        boolean down = com.teslamaps.utils.MouseState.left();
        boolean rightDown = com.teslamaps.utils.MouseState.right();
        frameClicked = down && !wasDown && !dragging && resizeEdge == 0;
        frameMouseDown = down && !dragging && resizeEdge == 0;
        wasDown = down;
        model.beginFrame(rightDown && !wasRightDown);
        wasRightDown = rightDown;

        setPanelSize(panelW, panelH);
        long now = System.currentTimeMillis();
        updateScroll(now - lastFrameTime);
        lastFrameTime = now;

        if (closing) {
            scaleAnim.setEasing(Animation.Easing.LINEAR);
            scaleAnim.setDuration(90);
            scaleAnim.run(1);
            opacityAnim.setEasing(Animation.Easing.LINEAR);
            opacityAnim.setDuration(90);
            opacityAnim.run(0);
        }
        animTime = opacityAnim.getValue();
        if (closing && opacityAnim.isFinished()) {
            minecraft.gui.setScreen(parent);
            return;
        }
        if (animTime <= 0.01) return;

        NiaTheme theme = theme();
        int px = Math.round(panelX), py = Math.round(panelY);
        double sc = scaleAnim.getValue();
        g.pose().pushMatrix();
        g.pose().scale(ui, ui);
        if (sc != 1) {
            double cx = px + panelW / 2.0, cy = py + panelH / 2.0;
            g.pose().translate((float) (cx * (1 - sc)), (float) (cy * (1 - sc)));
            g.pose().scale((float) sc, (float) sc);
        }
        renderPanelFrame(g, mouseX, mouseY, dt, px, py, theme);
        g.pose().popMatrix();

        String tip = tipText;
        tipText = null;
        if (tip == null && hoverRow != null && hoverRow == descRow && !down && hoverRow.descCut()
                && now - descStart >= DESC_DELAY_MS) {
            tip = hoverRow.tipText();
        }
        if (hoverRow != descRow) {
            descRow = hoverRow;
            descStart = now;
        }
        if (tip != null && !closing) {
            if (!tip.equals(tipFor)) {
                tipFor = tip;
                tipLines = NiaRender.wrap(font, tip, 240);
            }
            int tw = 0;
            for (FormattedCharSequence l : tipLines) tw = Math.max(tw, font.width(l));
            tw += 14;
            int th = tipLines.size() * 11 + 8;
            int tx = mouseX + 10, ty = mouseY + 12;
            if (tx + tw > vw - 4) tx = Math.max(4, mouseX - tw - 6);
            if (ty + th > vh - 4) ty = Math.max(4, mouseY - th - 6);
            g.nextStratum();
            g.pose().pushMatrix();
            g.pose().scale(ui, ui);
            NiaRender.surface(g, tx, ty, tw, th, 7, theme.secondary(), 0x30FFFFFF);
            for (int i = 0; i < tipLines.size(); i++) NiaRender.text(g, font, tipLines.get(i), tx + 7, ty + 5 + i * 11, TEXT);
            g.pose().popMatrix();
        }
    }

    private boolean hasTabRow() {
        return !searchMode && page != null && ((slim() && page.tabs.size() > 1) || !page.tabs.get(tabOf(page)).masters.isEmpty());
    }

    private int contentX(int px) { return px + sideW() + 12; }

    private int contentW() { return panelW - sideW() - 24; }

    private int listTop(int py) { return py + HEADER_H + (hasTabRow() ? TABS_H + 4 : 6); }

    private void renderPanelFrame(GuiGraphicsExtractor g, int mx, int my, float dt, int px, int py, NiaTheme theme) {
        NiaRender.dropShadow(g, px, py, panelW, panelH, 8, 0x30000000, ROUND);
        NiaRender.surface(g, px, py, panelW, panelH, ROUND, theme.background(), theme.line());
        NiaRender.surface(g, px + 5, py + 5, sideW() - 5, panelH - 10, ROUND - 4, theme.secondary(), theme.line());
        g.nextStratum();

        NiaRender.pushClip(g, px + 1, py + 1, px + panelW - 1, py + panelH - 1);
        int cx = contentX(px), cw = contentW();
        int top = listTop(py), bottom = py + panelH - 8;
        int viewH = bottom - top;
        int maxScroll = Math.max(0, totalHeight() - viewH + 8);
        scrollTarget = Math.clamp(scrollTarget, -maxScroll, 0);
        scroll = Math.clamp(scroll, -maxScroll, 0);
        hoverRow = null;
        editorPlaced = false;

        renderHeader(g, px, py, cx, cw, mx, my, theme);
        if (hasTabRow()) renderTabRow(g, cx, py + HEADER_H, cw, mx, my, theme);

        contentHovered = mx >= cx && mx < cx + cw + 6 && my >= top && my < bottom;
        NiaRender.pushClip(g, cx - 2, top, cx + cw + 8, bottom);
        if (pendingKey != null) {
            int off = 0;
            for (NiaSection sec : activeComps) {
                if (sec.key.equals(pendingKey)) {
                    scrollTarget = Math.clamp(-off, -maxScroll, 0);
                    break;
                }
                off += sec.getHeight() + MODULE_GAP;
            }
            if (System.currentTimeMillis() > pendingUntil) pendingKey = null;
        }
        double moduleY = top + scroll;
        for (NiaSection sec : activeComps) {
            int sy = (int) Math.round(moduleY);
            sec.setPosition(cx, sy, cw);
            sec.setViewportClip(top, bottom);
            if (sy + sec.getHeight() > top && sy < bottom) sec.render(g, font, contentHovered ? mx : Integer.MIN_VALUE, my, theme);
            else sec.update(font);
            moduleY += sec.getHeight() + MODULE_GAP;
        }
        if (activeComps.isEmpty()) {
            String msg = searchMode ? (onlyOn ? "Nothing switched on matches \"" : "No setting matches \"") + searchQuery.trim() + "\""
                    : onlyOn && page != null ? "Nothing on this page is switched on"
                    : NiaModel.TURNED_ON.equals(selected) ? "Nothing turned on yet"
                    : NiaModel.NEW_OPTIONS.equals(selected) ? "No new options" : "";
            if (!msg.isEmpty()) {
                int w = NiaRender.width(font, msg);
                NiaRender.text(g, font, msg, cx + (cw - w) / 2, top + 30, TEXT_DIM);
            }
        }
        NiaRender.popClip(g);
        if (editTarget != null && !editorPlaced) endEdit();

        super.extractRenderState(g, mx, my, dt);

        renderSidebar(g, px, py, mx, my, theme);
        if (maxScroll > 0) {
            int thumbH = Math.max(18, Math.round(viewH * (float) viewH / (viewH + maxScroll)));
            int thumbY = top + Math.round((viewH - thumbH) * (float) (-scroll / maxScroll));
            NiaRender.roundedRect(g, px + panelW - 7, thumbY, 3, thumbH, 1.5f, 0x38FFFFFF);
        }
        NiaRender.popClip(g);
    }

    // header: icon tile, title, buttons, search

    private static final int BTN = 22;

    private int searchW() { return Math.clamp(contentW() - 300, 70, 170); }

    private int[] headerButton(int index, int px, int py) {
        int right = contentX(px) + contentW() - searchW() - 6;
        int hudW = NiaRender.width(font, "Edit HUD") + 28;
        int y = py + 12;
        if (index == 0) return new int[]{right - hudW, y, hudW, BTN};
        return new int[]{right - hudW - index * (BTN + 5), y, BTN, BTN};
    }

    /** "On" filter chip, left of the header buttons. */
    private int[] onChip(int px, int py) {
        int[] last = headerButton(headerButtons() - 1, px, py);
        int w = NiaRender.width(font, "On") + 24;
        return new int[]{last[0] - 5 - w, last[1], w, BTN};
    }

    private boolean chipFits(int[] r, int cx, String title) {
        return r[0] >= cx + 34 + NiaRender.titleWidth(font, title) + 8;
    }

    private int headerButtons() {
        return page != null && !searchMode && TeslaMapsConfig.get().configResetOptions ? 2 : 1;
    }

    private void renderHeader(GuiGraphicsExtractor g, int px, int py, int cx, int cw, int mx, int my, NiaTheme theme) {
        String title = searchMode ? "Search" : selected;
        String icon = searchMode ? "search" : "package";
        for (Side s : side) if (s.name != null && s.name.equals(selected) && !searchMode) icon = s.icon;
        String sub = searchMode ? searchCount + (searchCount == 1 ? " match" : " matches")
                : page != null ? page.count + " settings"
                : NiaModel.TURNED_ON.equals(selected) ? "Every feature that is switched on" : "Added since your last visit";

        NiaRender.surface(g, cx, py + 10, 26, 26, 8, theme.card(), theme.line());
        NiaIcons.draw(g, font, icon, cx + 13, py + 23, TEXT, 1.1f);
        NiaRender.title(g, font, title, cx + 34, py + 11, TEXT);
        NiaRender.text(g, font, sub, cx + 34, py + 26, TEXT_FAINT);

        int sw = searchW(), sx = cx + cw - sw, sy = py + 12;
        boolean focused = searchBox.isFocused();
        NiaRender.surface(g, sx, sy, sw, BTN, 7, theme.card(), focused ? NiaRender.withAlpha(theme.accentColor(), 170) : theme.line());
        NiaIcons.draw(g, font, "search", sx + 11, sy + BTN / 2f, focused ? TEXT : TEXT_DIM, 0.8f);
        searchBox.setX(sx + 21);
        searchBox.setY(sy + (BTN - 8) / 2);
        searchBox.setWidth(sw - 27);
        if (sw != hintFor) {
            hintFor = sw;
            searchBox.setHint(NiaRender.styled(sw >= 120 ? "Search settings" : "Search").copy().withColor(TEXT_FAINT & 0xFFFFFF));
        }

        String[] icons = {"layout-dashboard", "rotate-ccw"};
        String[] tips = {null, "Reset this page to defaults"};
        boolean armed = System.currentTimeMillis() - resetArmedAt < 3000;
        for (int i = 0; i < headerButtons(); i++) {
            int[] r = headerButton(i, px, py);
            if (r[0] < cx + 34 + NiaRender.titleWidth(font, title) + 8) break;
            boolean hover = mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3];
            boolean red = i == 1 && armed;
            NiaRender.surface(g, r[0], r[1], r[2], r[3], 7, hover ? 0x18FFFFFF : theme.card(),
                    red ? 0xC0FF5555 : theme.line());
            int col = red ? 0xFFFF5555 : hover ? TEXT : 0xFFC4CAD4;
            if (i == 0) {
                NiaIcons.draw(g, font, icons[0], r[0] + 12, r[1] + BTN / 2f, col, 0.8f);
                NiaRender.text(g, font, "Edit HUD", r[0] + 21, r[1] + 7, col);
            } else {
                NiaIcons.draw(g, font, icons[i], r[0] + BTN / 2f, r[1] + BTN / 2f, col, 0.85f);
                if (hover) tip(red ? "Click again to reset " + selected : tips[i]);
            }
        }
        int[] c = onChip(px, py);
        if (chipFits(c, cx, title)) {
            boolean hover = mx >= c[0] && mx <= c[0] + c[2] && my >= c[1] && my <= c[1] + c[3];
            NiaRender.surface(g, c[0], c[1], c[2], c[3], 11, onlyOn ? NiaRender.withAlpha(theme.accentColor(), 60) : hover ? 0x18FFFFFF : theme.card(),
                    onlyOn ? NiaRender.withAlpha(theme.accentColor(), 200) : theme.line());
            NiaRender.circle(g, c[0] + 11, c[1] + BTN / 2f, 6, onlyOn ? 0xFF4ADE80 : 0xFF5E6775);
            NiaRender.text(g, font, "On", c[0] + 18, c[1] + 7, onlyOn || hover ? TEXT : 0xFFC4CAD4);
            if (hover) tip(onlyOn ? "Showing only switched-on features - click to show all" : "Show only features that are switched on");
        }
        g.fill(cx, py + HEADER_H - 2, cx + cw, py + HEADER_H - 1, theme.line());
    }

    private void renderTabRow(GuiGraphicsExtractor g, int cx, int y, int cw, int mx, int my, NiaTheme theme) {
        tabRects.clear();
        chipRects.clear();
        int ty = y + 4, h = 18;
        int x = cx;
        if (slim() && page.tabs.size() > 1) {
            int cur = tabOf(page);
            for (int i = 0; i < page.tabs.size(); i++) {
                String name = page.tabs.get(i).name;
                int w = NiaRender.width(font, name) + 16;
                boolean hover = mx >= x && mx <= x + w && my >= ty && my <= ty + h;
                if (i == cur) NiaRender.roundedRect(g, x, ty, w, h, 6, 0xFFF2F4F7);
                else if (hover) NiaRender.roundedRect(g, x, ty, w, h, 6, 0x14FFFFFF);
                NiaRender.text(g, font, name, x + 8, ty + 5, i == cur ? 0xFF0E1117 : hover ? TEXT : TEXT_DIM);
                tabRects.add(new int[]{x, ty, w, h, i});
                x += w + 3;
            }
        }
        int right = cx + cw;
        NiaLayout.Tab tab = page.tabs.get(tabOf(page));
        for (int i = 0; i < tab.masters.size(); i++) {
            MapConfigScreen.ToggleEntry m = tab.masters.get(i);
            String name = tab.masterNames.get(i);
            int w = NiaRender.width(font, name) + 24;
            int rx = right - w;
            if (rx < x + 6) break;
            boolean on = m.value();
            boolean hover = mx >= rx && mx <= rx + w && my >= ty && my <= ty + h;
            NiaRender.surface(g, rx, ty, w, h, 9, hover ? 0x18FFFFFF : theme.card(), theme.line());
            NiaRender.circle(g, rx + 10, ty + h / 2f, 6, on ? 0xFF4ADE80 : 0xFF5E6775);
            NiaRender.text(g, font, name, rx + 17, ty + 5, on ? TEXT : TEXT_DIM);
            if (hover) tip((on ? "On" : "Off") + " - master switch for every " + name + " feature");
            chipRects.add(new int[]{rx, ty, w, h, i});
            right = rx - 5;
        }
    }

    private int totalHeight() {
        int total = 0;
        for (NiaSection s : activeComps) total += s.getHeight() + MODULE_GAP;
        return total;
    }

    // sidebar

    private int subCount(Side s) {
        if (slim() || searchMode || s.page == null || s.page.tabs.size() < 2 || !s.name.equals(selected)) return 0;
        return s.page.tabs.size();
    }

    private void selectTab(NiaLayout.Page p, int i) {
        if (tabOf(p) == i) return;
        GuiSounds.select();
        TAB.put(p.name, i);
        endEdit();
        scroll = scrollTarget = 0;
        rebuildActive();
    }

    private int sideListTop(int py) { return py + BRAND_H + 6; }

    private int sideListBottom(int py) { return py + panelH - 12; }

    private void renderSidebar(GuiGraphicsExtractor g, int px, int py, int mx, int my, NiaTheme theme) {
        boolean slim = slim();
        int bx = px + 11, bw = sideW() - 17;
        NiaRender.roundedRect(g, bx + 3, py + 15, 22, 22, 7, theme.accentColor());
        NiaRender.title(g, font, "T", bx + 14 - NiaRender.titleWidth(font, "T") / 2, py + 20, 0xFFFFFFFF);
        if (!slim) {
            NiaRender.text(g, font, "TeslaMaps", bx + 32, py + 17, TEXT);
            NiaRender.text(g, font, version.isEmpty() ? "SkyBlock" : "SkyBlock  •  v" + version, bx + 32, py + 28, TEXT_FAINT);
        }

        int listTop = sideListTop(py), listBottom = sideListBottom(py);
        NiaRender.pushClip(g, px + 5, listTop, px + sideW(), listBottom);
        int yy = listTop - (int) Math.round(sidebarScroll);
        boolean inside = my >= listTop && my < listBottom && mx >= bx && mx <= bx + bw;
        for (Side s : side) {
            if (s.caption != null) {
                if (slim) {
                    if (yy + 9 > listTop && yy < listBottom) g.fill(bx + 6, yy + 4, bx + bw - 6, yy + 5, theme.line());
                    yy += 9;
                    continue;
                }
                if (yy + CAPTION_H > listTop && yy < listBottom) NiaRender.text(g, font, s.caption, bx + 6, yy + 9, TEXT_FAINT);
                yy += CAPTION_H;
                continue;
            }
            if (yy + TAB_H > listTop && yy < listBottom) {
                boolean sel = !searchMode && s.name.equals(selected);
                boolean hover = inside && my >= yy && my < yy + TAB_H;
                if (sel) NiaRender.roundedRect(g, bx, yy, bw, TAB_H, 7, 0xFFF2F4F7);
                else if (hover) NiaRender.roundedRect(g, bx, yy, bw, TAB_H, 7, 0x12FFFFFF);
                int col = sel ? 0xFF0E1117 : hover ? TEXT : 0xFFB6BDC9;
                NiaIcons.draw(g, font, s.icon, slim ? bx + bw / 2f : bx + 13, yy + TAB_H / 2f, col, 0.85f);
                if (slim) {
                    if (hover) tip(s.name);
                } else {
                    NiaRender.text(g, font, NiaRender.ellipsize(font, s.name, bw - 32), bx + 25, yy + 6, col);
                }
            }
            yy += TAB_STRIDE;
            int subs = subCount(s);
            if (subs > 0) {
                int cur = tabOf(s.page);
                g.fill(bx + 13, yy + 1, bx + 14, yy + subs * SUB_H - 2, theme.line());
                for (int i = 0; i < subs; i++) {
                    if (yy + SUB_H > listTop && yy < listBottom) {
                        boolean hover = inside && my >= yy && my < yy + SUB_H;
                        if (hover) NiaRender.roundedRect(g, bx + 20, yy, bw - 20, SUB_H, 6, 0x12FFFFFF);
                        if (i == cur) g.fill(bx + 13, yy + 3, bx + 14, yy + SUB_H - 3, theme.accentColor());
                        NiaRender.text(g, font, NiaRender.ellipsize(font, s.page.tabs.get(i).name, bw - 32), bx + 25, yy + 4,
                                i == cur ? TEXT : hover ? 0xFFB6BDC9 : TEXT_DIM);
                    }
                    yy += SUB_H;
                }
                yy += 3;
            }
        }
        NiaRender.popClip(g);
        int contentH = yy + (int) Math.round(sidebarScroll) - listTop;
        sidebarMax = Math.max(0, contentH - (listBottom - listTop));
        if (sidebarScrollTarget > sidebarMax) sidebarScrollTarget = sidebarMax;
        if (sidebarMax > 0) {
            int trackH = listBottom - listTop;
            int thumbH = Math.max(15, Math.round(trackH * (float) trackH / contentH));
            int thumbY = listTop + Math.round((trackH - thumbH) * (float) (sidebarScroll / sidebarMax));
            NiaRender.roundedRect(g, px + sideW() - 4, thumbY, 2, thumbH, 1, 0x30FFFFFF);
        }

    }

    private int autoW() { return Math.min((int) (vw * 0.73f), 980); }

    private int autoH() { return Math.min((int) (vh * 0.9f), 700); }

    private void updateScroll(long frameDt) {
        double lerp = Math.min(1.0 - Math.pow(0.005, frameDt / 1000.0), 0.6);
        scroll += (scrollTarget - scroll) * lerp;
        if (Math.abs(scrollTarget - scroll) < 0.3) scroll = scrollTarget;
        sidebarScroll += (sidebarScrollTarget - sidebarScroll) * lerp;
        if (Math.abs(sidebarScrollTarget - sidebarScroll) < 0.3) sidebarScroll = sidebarScrollTarget;
    }

    private void setPanelSize(int w, int h) {
        int aw = Math.max(1, vw - SCREEN_MARGIN * 2), ah = Math.max(1, vh - SCREEN_MARGIN * 2);
        int minW = Math.min(MIN_PANEL_W, aw), minH = Math.min(MIN_PANEL_H, ah);
        panelW = Math.clamp(w, minW, Math.clamp(aw, minW, MAX_PANEL_W));
        panelH = Math.clamp(h, minH, Math.clamp(ah, minH, MAX_PANEL_H));
        moduleW = contentW();
    }

    // ---------------------------------------------------------------- input

    private MouseButtonEvent scaled(MouseButtonEvent e) {
        return ui == 1f ? e : new MouseButtonEvent(e.x() / ui, e.y() / ui, e.buttonInfo());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent real, boolean doubled) {
        if (closing) return true;
        MouseButtonEvent click = scaled(real);
        if (model.listeningAny()) {
            model.mouseClicked(click, doubled);
            return true;
        }
        double mx = click.x(), my = click.y();
        int btn = click.button();
        int px = Math.round(panelX), py = Math.round(panelY);

        if (editTarget != null && !editor.isMouseOver(mx, my)) endEdit();
        if (editTarget != null) return super.mouseClicked(click, doubled);

        int cx = contentX(px), cw = contentW();
        int sw = searchW(), sx = cx + cw - sw, sy = py + 12;
        if (mx >= sx && mx <= sx + sw && my >= sy && my <= sy + BTN) {
            if (btn == RIGHT) searchBox.setValue("");
            setFocused(searchBox);
            searchBox.setFocused(true);
            if (searchBox.isMouseOver(mx, my)) super.mouseClicked(click, doubled);
            return true;
        }
        if (searchBox.isFocused()) {
            searchBox.setFocused(false);
            setFocused(null);
        }

        if (startResizeIfNearEdge(mx, my, px, py)) return true;
        if (btn == LEFT && headerClick(mx, my, px, py)) return true;
        if (btn == LEFT && tabRowClick(mx, my)) return true;
        if (btn == LEFT && sidebarClick(mx, my, px, py)) return true;
        if (btn == LEFT && startPanelDrag(mx, my, px, py)) return true;

        if (btn == RIGHT && hoverRow != null && TeslaMapsConfig.get().configResetOptions
                && hoverRow.entry.readValue() != null && !(hoverRow instanceof NiaRow.Delegate)) {
            if (model.reset(List.of(hoverRow.entry)) > 0) GuiSounds.press();
            return true;
        }
        if (my >= listTop(py) && my < py + panelH - 8) {
            for (NiaSection sec : activeComps) {
                if (sec.mouseClicked(mx, my, btn)) return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    private boolean headerClick(double mx, double my, int px, int py) {
        int[] c = onChip(px, py);
        String title = searchMode ? "Search" : selected;
        if (chipFits(c, contentX(px), title) && mx >= c[0] && mx <= c[0] + c[2] && my >= c[1] && my <= c[1] + c[3]) {
            toggleOnlyOn();
            return true;
        }
        for (int i = 0; i < headerButtons(); i++) {
            int[] r = headerButton(i, px, py);
            if (mx < r[0] || mx > r[0] + r[2] || my < r[1] || my > r[1] + r[3]) continue;
            GuiSounds.press();
            switch (i) {
                case 0 -> minecraft.gui.setScreen(new HudEditScreen(this));
                default -> {
                    if (System.currentTimeMillis() - resetArmedAt < 3000) resetSelected();
                    else resetArmedAt = System.currentTimeMillis();
                }
            }
            return true;
        }
        return false;
    }

    private boolean tabRowClick(double mx, double my) {
        if (!hasTabRow()) return false;
        for (int[] r : tabRects) {
            if (mx < r[0] || mx > r[0] + r[2] || my < r[1] || my > r[1] + r[3]) continue;
            selectTab(page, r[4]);
            return true;
        }
        for (int[] r : chipRects) {
            if (mx < r[0] || mx > r[0] + r[2] || my < r[1] || my > r[1] + r[3]) continue;
            MapConfigScreen.ToggleEntry m = page.tabs.get(tabOf(page)).masters.get(r[4]);
            boolean v = !m.value();
            m.writeValue(v);
            TeslaMapsConfig.save();
            GuiSounds.toggle(v);
            return true;
        }
        return false;
    }

    private void resetSelected() {
        resetArmedAt = 0;
        if (page == null) return;
        int n = model.reset(page.entries());
        if (minecraft.player != null) {
            minecraft.player.sendSystemMessage(Component.literal("§b[TeslaMaps] §f" + selected + ": " + n + " option(s) reset"));
        }
    }

    private boolean sidebarClick(double mx, double my, int px, int py) {
        int bx = px + 11, bw = sideW() - 17;
        if (mx < bx || mx > bx + bw) return false;
        int listTop = sideListTop(py), listBottom = sideListBottom(py);
        if (my < listTop || my >= listBottom) return false;
        int yy = listTop - (int) Math.round(sidebarScroll);
        for (Side s : side) {
            if (s.caption != null) {
                yy += slim() ? 9 : CAPTION_H;
                continue;
            }
            if (my >= yy && my < yy + TAB_H) {
                if (searchMode || !s.name.equals(selected)) GuiSounds.select();
                if (searchMode) searchBox.setValue("");
                selectPage(s.name, true);
                return true;
            }
            yy += TAB_STRIDE;
            int subs = subCount(s);
            if (subs > 0) {
                if (my >= yy && my < yy + subs * SUB_H) {
                    selectTab(s.page, (int) ((my - yy) / SUB_H));
                    return true;
                }
                yy += subs * SUB_H + 3;
            }
        }
        return true;
    }

    private boolean startResizeIfNearEdge(double mx, double my, int left, int top) {
        int margin = 5;
        boolean right = mx >= left + panelW - margin && mx <= left + panelW + margin;
        boolean bottom = my >= top + panelH - margin && my <= top + panelH + margin;
        if ((!right && !bottom) || mx < left || my < top || mx > left + panelW + margin || my > top + panelH + margin) return false;
        resizeEdge = (right ? 1 : 0) | (bottom ? 2 : 0);
        dragging = false;
        resizeStartW = panelW;
        resizeStartH = panelH;
        dragOffX = mx;
        dragOffY = my;
        return true;
    }

    private boolean startPanelDrag(double mx, double my, int px, int py) {
        boolean top = mx >= px && mx <= px + panelW && my >= py && my <= py + 9;
        boolean brand = mx >= px && mx <= px + sideW() && my >= py && my <= py + BRAND_H;
        if (!top && !brand) return false;
        dragging = true;
        dragOffX = panelX - mx;
        dragOffY = panelY - my;
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent real, double dx, double dy) {
        if (closing) return true;
        MouseButtonEvent event = scaled(real);
        if (resizeEdge != 0) {
            int w = panelW, h = panelH;
            if ((resizeEdge & 1) != 0) w = (int) (resizeStartW + (event.x() - dragOffX));
            if ((resizeEdge & 2) != 0) h = (int) (resizeStartH + (event.y() - dragOffY));
            setPanelSize(w, h);
            return true;
        }
        if (dragging) {
            panelX = Math.clamp((float) (event.x() + dragOffX), -panelW + 60, vw - 60);
            panelY = Math.clamp((float) (event.y() + dragOffY), 0, vh - 30);
            return true;
        }
        for (NiaSection sec : activeComps) {
            if (sec.mouseDragged(event.x(), event.y())) return true;
        }
        return super.mouseDragged(event, dx / ui, dy / ui);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent real) {
        if (closing) return true;
        MouseButtonEvent event = scaled(real);
        if (resizeEdge != 0) {
            resizeEdge = 0;
            TeslaMapsConfig.get().cfgPanelW = panelW;
            TeslaMapsConfig.get().cfgPanelH = panelH;
            TeslaMapsConfig.save();
            return true;
        }
        if (dragging) {
            dragging = false;
            return true;
        }
        boolean any = false;
        for (NiaSection sec : activeComps) any |= sec.mouseReleased(event.x(), event.y());
        return any || super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double realX, double realY, double h, double v) {
        if (closing) return true;
        double mx = realX / ui, my = realY / ui;
        int px = Math.round(panelX), py = Math.round(panelY);
        if (mx >= px && mx < px + sideW() && my >= py && my <= py + panelH) {
            sidebarScrollTarget = Math.clamp(sidebarScrollTarget - v * 44, 0, sidebarMax);
            return true;
        }
        if (mx >= px + sideW() && mx <= px + panelW && my >= py && my <= py + panelH) {
            if (contentHovered && hoverRow != null && hoverRow.scroll(mx, my, v)) return true;
            scrollTarget += v * 44;
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (closing) return true;
        if (model.isBindingKey()) {
            model.keyPressed(event);
            return true;
        }
        int key = event.key();
        if (editTarget != null && (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER || key == InputConstants.KEY_ESCAPE)) {
            endEdit();
            return true;
        }
        if (key == InputConstants.KEY_ESCAPE) {
            if (!searchQuery.isEmpty()) {
                searchBox.setValue("");
                return true;
            }
            onClose();
            return true;
        }
        if (!searchBox.isFocused() && editTarget == null && key >= InputConstants.KEY_A && key <= InputConstants.KEY_Z
                && !event.hasControlDown() && !event.hasAltDown()) {
            setFocused(searchBox);
            searchBox.setFocused(true);
            // the key that moved the focus never produces a char on 26.3
            char c = (char) ('a' + key - InputConstants.KEY_A);
            searchBox.setValue(searchBox.getValue() + (event.hasShiftDown() ? Character.toUpperCase(c) : c));
            searchBox.moveCursorToEnd(false);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (model.isBindingKey()) {
            model.charTyped(event);
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public void onClose() {
        if (closing) return;
        dragging = false;
        resizeEdge = 0;
        endEdit();
        model.cancelEdits();
        NiaModel.finishNew();
        lastSearch = "";
        closing = true;
        GuiSounds.close();
    }

    @Override
    public void removed() {
        super.removed();
        TeslaMapsConfig.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void scrollSidebarTo(String name) {
        int py = Math.round(panelY);
        int visible = sideListBottom(py) - sideListTop(py);
        int yy = 0;
        for (Side s : side) {
            if (s.caption != null) { yy += slim() ? 9 : CAPTION_H; continue; }
            if (s.name.equals(name)) {
                if (yy < sidebarScrollTarget || yy + TAB_H > sidebarScrollTarget + visible) {
                    sidebarScrollTarget = Math.max(0, yy - visible / 2 + TAB_H / 2);
                }
                return;
            }
            yy += TAB_STRIDE;
            int subs = subCount(s);
            if (subs > 0) yy += subs * SUB_H + 3;
        }
    }
}
