package com.teslamaps.screen.config;

import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.render.gui.GuiSounds;
import com.teslamaps.render.gui.GuiStyle;
import com.teslamaps.screen.*;
import net.minecraft.client.Minecraft;

public final class LegitModeCategory {

    private LegitModeCategory() {}

    public static void build(ConfigBuilder b, TeslaMapsConfig config) {
        b.label("Legit Mode");
        b.toggle("Legit Mode", () -> config.legitMode, v -> config.legitMode = v)
                .desc("Blocks ESP and automation, map shows explored rooms only");
        b.toggle("Map Legit Mode Only", () -> config.legitMapOnly, v -> config.legitMapOnly = v)
                .desc("Legit map only, cheat features stay on");
        b.toggle("Stream Proof", () -> config.streamProof, v -> config.streamProof = v)
                .desc("Stream/recording shows the legit map and no ESP, you still see everything (Windows, OpenGL)");
        b.toggle("Guess Room Types", () -> config.legitRoomGuess, v -> config.legitRoomGuess = v);
        b.keybind("Peek Key (hold to reveal map)", () -> config.legitPeekKey, v -> config.legitPeekKey = v)
                .desc("Hold to show the full map");
        b.toggle("  Peek Key Toggles (instead of hold)", () -> config.legitPeekToggle, v -> config.legitPeekToggle = v).fresh();
        b.info("Map: only explored rooms + doors (+ 1x1 guess).");
        b.info("Full mode also blocks all ESP, Auto Wish/GFS.");
        b.info("Map Only: just the map, cheats stay on.");
        b.info("Solvers, waypoints, timers always stay on.");
    }
}
