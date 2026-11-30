package com.teslamaps.screen.nia;

import com.teslamaps.TeslaMaps;
import com.teslamaps.screen.MapConfigScreen;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Sorts the category rows into sidebar pages, tabs and groups as listed in config_layout.txt. */
final class NiaLayout {

    static final class Node {
        final MapConfigScreen.SettingsEntry entry;
        String desc;

        Node(MapConfigScreen.SettingsEntry entry) {
            this.entry = entry;
            this.desc = entry.description();
        }

        void addDesc(String text) {
            if (text == null || text.isBlank()) return;
            desc = desc == null || desc.isBlank() ? text.trim() : desc + " " + text.trim();
        }
    }

    static final class Item {
        final Node main;
        final List<Node> kids = new ArrayList<>();
        /** Category the row was declared in: its master switch gates it. */
        String cat;

        Item(Node main) { this.main = main; }

        String label() { return main.entry.getLabel().trim(); }
    }

    static final class Group {
        final String title;
        final List<Item> items = new ArrayList<>();

        Group(String title) { this.title = title; }
    }

    static final class Tab {
        final String name;
        final List<Group> groups = new ArrayList<>();
        final List<MapConfigScreen.ToggleEntry> masters = new ArrayList<>();
        final List<String> masterNames = new ArrayList<>();

        Tab(String name) { this.name = name; }
    }

    static final class Page {
        final String section, name, icon;
        final List<String> cats;
        final List<Tab> tabs = new ArrayList<>();
        int count;

        Page(String section, String name, String icon, List<String> cats) {
            this.section = section;
            this.name = name;
            this.icon = icon;
            this.cats = cats;
        }

        List<MapConfigScreen.SettingsEntry> entries() {
            List<MapConfigScreen.SettingsEntry> out = new ArrayList<>();
            for (Tab t : tabs) for (Group g : t.groups) for (Item i : g.items) {
                out.add(i.main.entry);
                for (Node k : i.kids) out.add(k.entry);
            }
            return out;
        }
    }

    private record Source(String cat, String label, String row) {}

    private static final class GroupDef {
        String title;
        final List<Source> sources = new ArrayList<>();
    }

    private static final class TabDef {
        String name;
        final List<GroupDef> groups = new ArrayList<>();
    }

    private static final class PageDef {
        String section, name, icon;
        final List<String> cats = new ArrayList<>();
        final List<TabDef> tabs = new ArrayList<>();
    }

    private static List<PageDef> defs;

    private NiaLayout() {}

    private static List<PageDef> defs() {
        if (defs != null) return defs;
        List<PageDef> out = new ArrayList<>();
        try (InputStream in = NiaLayout.class.getResourceAsStream("/assets/teslamaps/config_layout.txt")) {
            if (in == null) throw new java.io.IOException("config_layout.txt missing");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String section = "Other";
            PageDef page = null;
            TabDef tab = null;
            for (String line; (line = r.readLine()) != null; ) {
                line = line.trim();
                if (line.isEmpty()) continue;
                char c = line.charAt(0);
                if (c == '#') {
                    if (!line.contains("|")) section = line.substring(1).trim();
                } else if (c == '@') {
                    String[] p = line.substring(1).split("\\|", -1);
                    page = new PageDef();
                    page.section = section;
                    page.name = p[0].trim();
                    page.icon = p.length > 1 ? p[1].trim() : "package";
                    if (p.length > 2) for (String cat : p[2].split(",")) if (!cat.isBlank()) page.cats.add(cat.trim());
                    out.add(page);
                    tab = null;
                } else if (c == '~') {
                    if (page == null) continue;
                    tab = new TabDef();
                    tab.name = line.substring(1).trim();
                    page.tabs.add(tab);
                } else {
                    int eq = line.indexOf(" = ");
                    if (eq < 0 || page == null) continue;
                    if (tab == null) {
                        tab = new TabDef();
                        tab.name = page.name;
                        page.tabs.add(tab);
                    }
                    GroupDef g = new GroupDef();
                    g.title = line.substring(0, eq).trim();
                    for (String s : line.substring(eq + 3).split(";")) {
                        String[] p = s.split(" > ", -1);
                        if (p.length < 2) continue;
                        g.sources.add(new Source(p[0].trim(), key(p[1]), p.length > 2 ? p[2].trim() : null));
                    }
                    tab.groups.add(g);
                }
            }
        } catch (java.io.IOException e) {
            TeslaMaps.LOGGER.error("config layout: {}", e.toString());
        }
        defs = out;
        return out;
    }

    private static String key(String label) {
        String l = label.trim();
        return l.equals("-") ? "" : l.toLowerCase(Locale.ROOT);
    }

    static int indent(String label) {
        int i = 0;
        while (i < label.length() && label.charAt(i) == ' ') i++;
        return i;
    }

    private static final class Block {
        final String label;
        final List<Item> items = new ArrayList<>();

        Block(String label) { this.label = label; }
    }

    /** One list of rows into items: sub-options under their feature, info lines as descriptions. */
    static Map<String, List<Item>> blocks(List<MapConfigScreen.SettingsEntry> entries, int start, Map<String, String> titles) {
        Map<String, List<Item>> out = new LinkedHashMap<>();
        List<Item> cur = out.computeIfAbsent("", k -> new ArrayList<>());
        Item top = null;
        Node prev = null;
        for (int i = start; i < entries.size(); i++) {
            MapConfigScreen.SettingsEntry e = entries.get(i);
            String label = e.getLabel();
            int ind = indent(label);
            if (e.isLabel() && ind == 0) {
                String k = label.trim().toLowerCase(Locale.ROOT);
                cur = out.computeIfAbsent(k, x -> new ArrayList<>());
                if (titles != null) titles.putIfAbsent(k, label.trim());
                top = null;
                prev = null;
                continue;
            }
            if (e instanceof MapConfigScreen.InfoEntry && prev != null) {
                prev.addDesc(label);
                continue;
            }
            Node n = new Node(e);
            boolean reset = e instanceof MapConfigScreen.ButtonRowEntry && top != null
                    && (top.main.entry instanceof MapConfigScreen.ToggleEntry || label.startsWith("Reset Session"));
            if (top != null && (ind > 0 || reset)) {
                top.kids.add(n);
            } else {
                top = new Item(n);
                cur.add(top);
            }
            prev = e instanceof MapConfigScreen.InfoEntry || e.isLabel() ? null : n;
        }
        return out;
    }

    private static boolean isMaster(List<MapConfigScreen.SettingsEntry> entries, String cat) {
        return !entries.isEmpty() && entries.getFirst() instanceof MapConfigScreen.ToggleEntry t && t.getLabel().equals("Enable " + cat);
    }

    static List<Page> build(Map<String, List<MapConfigScreen.SettingsEntry>> categories, Map<String, List<String>> sections) {
        Map<String, Map<String, List<Item>>> cats = new LinkedHashMap<>();
        Map<String, Map<String, String>> titles = new LinkedHashMap<>();
        for (Map.Entry<String, List<MapConfigScreen.SettingsEntry>> c : categories.entrySet()) {
            Map<String, String> t = new LinkedHashMap<>();
            Map<String, List<Item>> b = blocks(c.getValue(), isMaster(c.getValue(), c.getKey()) ? 1 : 0, t);
            for (List<Item> l : b.values()) for (Item it : l) it.cat = c.getKey();
            cats.put(c.getKey(), b);
            titles.put(c.getKey(), t);
        }

        boolean dev = net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment();
        Map<Source, Item> picked = new IdentityHashMap<>();
        for (PageDef pd : defs()) for (TabDef td : pd.tabs) for (GroupDef gd : td.groups) for (Source s : gd.sources) {
            if (s.row == null) continue;
            List<Item> block = cats.getOrDefault(s.cat, Map.of()).get(s.label);
            Item hit = null;
            if (block != null) for (Item it : block) if (it.label().equals(s.row)) { hit = it; break; }
            if (hit != null) {
                block.remove(hit);
                picked.put(s, hit);
            } else if (dev && categories.containsKey(s.cat)) {
                TeslaMaps.LOGGER.warn("config layout: no row {} > {} > {}", s.cat, s.label, s.row);
            }
        }

        List<Page> pages = new ArrayList<>();
        Map<String, Page> home = new LinkedHashMap<>();
        for (PageDef pd : defs()) {
            Page page = new Page(pd.section, pd.name, pd.icon, pd.cats);
            for (TabDef td : pd.tabs) {
                Tab tab = new Tab(td.name);
                for (GroupDef gd : td.groups) {
                    Group g = new Group(gd.title);
                    for (Source s : gd.sources) {
                        if (s.row != null) {
                            Item it = picked.get(s);
                            if (it != null) g.items.add(it);
                            continue;
                        }
                        List<Item> block = cats.getOrDefault(s.cat, Map.of()).get(s.label);
                        if (block == null) {
                            if (dev && categories.containsKey(s.cat)) TeslaMaps.LOGGER.warn("config layout: no label {} > {}", s.cat, s.label);
                            continue;
                        }
                        g.items.addAll(block);
                        block.clear();
                    }
                    tab.groups.add(g);
                }
                page.tabs.add(tab);
            }
            for (String cat : pd.cats) home.put(cat, page);
            pages.add(page);
        }

        // rows the table does not mention: onto the page of their category, one group per label
        for (Map.Entry<String, Map<String, List<Item>>> c : cats.entrySet()) {
            Page page = home.get(c.getKey());
            for (Map.Entry<String, List<Item>> b : c.getValue().entrySet()) {
                if (b.getValue().isEmpty()) continue;
                if (page == null) {
                    String section = "Other";
                    for (Map.Entry<String, List<String>> s : sections.entrySet()) if (s.getValue().contains(c.getKey())) section = s.getKey();
                    page = new Page(section, c.getKey(), "package", List.of(c.getKey()));
                    page.tabs.add(new Tab(c.getKey()));
                    pages.add(page);
                    home.put(c.getKey(), page);
                }
                if (page.tabs.isEmpty()) page.tabs.add(new Tab(page.name));
                String title = b.getKey().isEmpty() ? "General" : titles.get(c.getKey()).getOrDefault(b.getKey(), b.getKey());
                Group g = new Group(title);
                g.items.addAll(b.getValue());
                page.tabs.getLast().groups.add(g);
            }
        }

        for (Page p : pages) {
            for (Tab t : p.tabs) t.groups.removeIf(g -> g.items.isEmpty());
            p.tabs.removeIf(t -> t.groups.isEmpty());
            for (MapConfigScreen.SettingsEntry e : p.entries()) {
                if (!(e instanceof MapConfigScreen.InfoEntry) && !e.isLabel()) p.count++;
            }
            for (Tab t : p.tabs) {
                for (Group g : t.groups) for (Item it : g.items) {
                    List<MapConfigScreen.SettingsEntry> l = it.cat == null ? null : categories.get(it.cat);
                    if (l == null || !isMaster(l, it.cat) || t.masterNames.contains(it.cat)) continue;
                    t.masters.add((MapConfigScreen.ToggleEntry) l.getFirst());
                    t.masterNames.add(it.cat);
                }
            }
        }
        pages.removeIf(p -> p.tabs.isEmpty());
        return pages;
    }
}
