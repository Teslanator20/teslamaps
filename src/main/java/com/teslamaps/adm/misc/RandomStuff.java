package com.teslamaps.adm.misc;

import com.teslamaps.adm.Adm;
import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.dungeon.terminals.TerminalUtils;
import com.teslamaps.dungeon.termsim.TermSimGUI;
import com.teslamaps.registry.Feature;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlainTextButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

// Ported from ADM's misc/RandomStuff.kt (Hide Numbers' Numbers lives with the practice port)
public final class RandomStuff {
    private static final Pattern PARTY_LEAVE = Pattern.compile("^(?:\\[[^]]*?] ?)?\\w{1,16} has left the party\\.$");
    private static final long BLESS_COOLDOWN_MS = 10_000L;
    private static final Set<String> TITLE_ICON_KEYS = Set.of("options.language", "options.accessibility", "accessibility.onboarding.accessibility.button");
    public static final String[] PB_FLOORS = {"E", "F1", "F2", "F3", "F4", "F5", "F6", "F7", "M1", "M2", "M3", "M4", "M5", "M6", "M7"};

    private static volatile boolean on;
    private static long lastBless;
    private static Screen cursorScreen;
    private static int cursorTicks;

    /** Set while Gui.extractRenderState / GameRenderer.extractGui builds the frame's GUI. Render thread. */
    public static boolean buildingGui;

    private RandomStuff() {}

    private static TeslaMapsConfig cfg() {
        return TeslaMapsConfig.get();
    }

    public static void register() {
        Feature.of("AdmRandomStuff.flags").tickAlways(RandomStuff::tick);
        Feature.of("AdmRandomStuff").section(Adm.SECTION).when(() -> cfg().admRandomStuff)
                .serverChat(RandomStuff::onChat)
                .config(Adm.SECTION, RandomStuff::config);
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof TitleScreen t && cleansMenus()) cleanTitleScreen(t);
        });
        AdmCore.onWorldLoad(() -> ScoreboardLines.hideLines = false);
    }

    private static void config(com.teslamaps.screen.config.ConfigBuilder b) {
        TeslaMapsConfig c = cfg();
        b.label("Random Stuff");
        b.toggle("Random Stuff", () -> c.admRandomStuff, v -> c.admRandomStuff = v)
                .desc("Small QoL toggles; also shows the i4 Complete title");
        b.toggle("  Force Cursor Reset", () -> c.admForceCursorReset, v -> c.admForceCursorReset = v)
                .desc("Centers the cursor when a terminal opens (Linux/Xwayland fix)");
        b.toggle("  Bless On Party Leave", () -> c.admBlessOnLeave, v -> c.admBlessOnLeave = v)
                .desc("Sends \"bless\" in party chat whenever someone leaves the party");
        b.toggle("  Black Sky", () -> c.admBlackSky, v -> c.admBlackSky = v)
                .desc("Black sky and distant fog instead of blue");
        b.toggle("  Blur In GUI", () -> c.admBlurInGui, v -> c.admBlurInGui = v)
                .desc("Blurs the world behind any open menu, the menu stays sharp");
        b.slider("    Blur Strength", 1f, 10f, () -> (float) c.admBlurStrength, v -> c.admBlurStrength = Math.round(v), 0)
                .desc("Blur radius in pixels, 10 is the vanilla maximum");
        b.toggle("  Hub Nametag Stats", () -> c.admHubNametags, v -> c.admHubNametags = v)
                .desc("Dungeon Hub: Cata level, secrets and S+ PB over nametags");
        b.dropdown("    PB Floor", PB_FLOORS, () -> c.admPbFloor, v -> c.admPbFloor = v)
                .desc("Which floor's S+ PB the nametag stats show");
        b.slider("    Gap", 0f, 1f, () -> c.admNametagGap, v -> c.admNametagGap = Math.round(v * 20f) / 20f, 2)
                .desc("Extra space between a player's nametag and the stat line, in blocks");
        b.toggle("  Clean Menus", () -> c.admCleanMenus, v -> c.admCleanMenus = v)
                .desc("Removes extra buttons from the title and Esc menus, adds Mods");
        b.toggle("  Clean Scoreboard", () -> c.admCleanScoreboard, v -> c.admCleanScoreboard = v)
                .desc("Hides noisy sidebar lines, keeps Purse, Bits and teammates");
        b.toggle("    Scoreboard: Hide Catacombs Location", () -> c.admSbHideCatacombs, v -> c.admSbHideCatacombs = v)
                .desc("Hides the location line in dungeons: The Catacombs (F1-F7, M1-M7, E)");
        b.toggle("    Scoreboard: Hide Time Elapsed", () -> c.admSbHideElapsed, v -> c.admSbHideElapsed = v)
                .desc("Hides the dungeon's Time Elapsed line");
        b.toggle("    Scoreboard: Hide Cleared %", () -> c.admSbHideCleared, v -> c.admSbHideCleared = v)
                .desc("Hides the dungeon's Cleared: #% (#) line");
        b.toggle("  Clean Chat", () -> c.admCleanChat, v -> c.admCleanChat = v)
                .desc("Hides chat lines matching Block rules in adm/chat-hider.json");
        b.toggle("    Log Hidden Lines", () -> c.admLogHiddenLines, v -> c.admLogHiddenLines = v)
                .desc("Logs each hidden line and its rule to the ADM session log");
        b.button("    Reload Rules", ChatHider::reload)
                .desc("Reloads the chat-hider.json rules");
    }

    private static void tick() {
        TeslaMapsConfig c = cfg();
        on = c.admRandomStuff && Adm.on();
        ScoreboardLines.hideLines = on && c.admCleanScoreboard;
        ScoreboardLines.hideCatacombsLocation = c.admSbHideCatacombs;
        ScoreboardLines.hideTimeElapsed = c.admSbHideElapsed;
        ScoreboardLines.hideCleared = c.admSbHideCleared;
        tickCursorReset();
    }

    public static boolean on() {
        return on;
    }

    private static void onChat(String raw) {
        if (!cfg().admBlessOnLeave) return;
        String msg = AdmMisc.strip(raw);
        if (!PARTY_LEAVE.matcher(msg).matches()) return;
        long now = System.currentTimeMillis();
        if (now - lastBless < BLESS_COOLDOWN_MS) return;
        lastBless = now;
        com.teslamaps.features.ChatQueue.command("pc bless");
    }

    // --- Force Cursor Reset ---

    private static void tickCursorReset() {
        Minecraft mc = Minecraft.getInstance();
        Screen s = mc.gui.screen();
        if (s == null || !termCursorResetNow()) { cursorScreen = null; return; }
        if (s != cursorScreen) { cursorScreen = s; cursorTicks = 0; }
        if (cursorTicks++ >= 2) return;
        var w = mc.getWindow();
        ((com.teslamaps.utils.CursorAccess) mc.mouseHandler).teslamaps$setCursor(w.getScreenWidth() / 2.0, w.getScreenHeight() / 2.0);
    }

    public static boolean forcesTermCursorReset() {
        return on && cfg().admForceCursorReset;
    }

    public static boolean termCursorResetNow() {
        return forcesTermCursorReset() && inTerminal();
    }

    private static boolean inTerminal() {
        return TerminalUtils.getCurrentTerm() != null || Minecraft.getInstance().gui.screen() instanceof TermSimGUI;
    }

    // --- read by the mixins ---

    public static boolean cleansMenus() {
        return on && cfg().admCleanMenus;
    }

    public static boolean cleansChat() {
        return on && cfg().admCleanChat;
    }

    public static boolean logsHiddenChat() {
        return cfg().admLogHiddenLines;
    }

    public static boolean showsHubNametags() {
        return on && cfg().admHubNametags;
    }

    public static boolean blackSkyActive() {
        return on && cfg().admBlackSky;
    }

    public static boolean blursGui() {
        Minecraft mc = Minecraft.getInstance();
        return on && cfg().admBlurInGui && mc.gui.screen() != null && mc.level != null;
    }

    public static boolean blursAfterReset() {
        return buildingGui && blursGui();
    }

    public static int blurRadius() {
        return Math.max(1, Math.min(10, cfg().admBlurStrength));
    }

    /** Mod Menu's mod list over {@code parent}, or null without Mod Menu. */
    public static Screen modsScreen(Screen parent) {
        try {
            return (Screen) Class.forName("com.terraformersmc.modmenu.gui.ModsScreen").getConstructor(Screen.class).newInstance(parent);
        } catch (Throwable t) {
            return null;
        }
    }

    private static void cleanTitleScreen(TitleScreen screen) {
        List<AbstractWidget> widgets = Screens.getWidgets(screen);
        List<AbstractWidget> icons = new ArrayList<>();
        for (AbstractWidget w : widgets) {
            if (w instanceof Button b && b.getMessage().getContents() instanceof TranslatableContents t
                    && TITLE_ICON_KEYS.contains(t.getKey())) icons.add(w);
        }
        if (icons.isEmpty()) return;
        int row = icons.get(0).getY();
        widgets.removeAll(icons);
        for (AbstractWidget w : widgets) if (w.getY() > row && !(w instanceof PlainTextButton)) w.setY(w.getY() - 24);
    }
}
