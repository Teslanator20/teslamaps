package com.teslamaps.screen.config;

import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.dungeon.puzzle.PuzzleDraw;
import com.teslamaps.render.gui.GuiSounds;
import com.teslamaps.render.gui.GuiStyle;
import com.teslamaps.screen.*;
import net.minecraft.client.Minecraft;

public final class PuzzlesTerminalsCategory {

    private PuzzlesTerminalsCategory() {}

    public static void build(ConfigBuilder b, TeslaMapsConfig config) {
        b.label("Terminals");
        b.toggle("Melody Message (/pc on open)", () -> config.melodyMessage, v -> config.melodyMessage = v)
                .desc("Party message when you open the melody terminal");
        b.toggle("Melody Progress (/pc 33/67%)", () -> config.melodyProgress, v -> config.melodyProgress = v)
                .desc("Sends melody progress to party chat");
        String[] progressFormats = {"33%", "1/3"};
        b.dropdown("  Progress Format", progressFormats,
                () -> progressFormats[config.melodyProgressFormat == 1 ? 1 : 0],
                v -> config.melodyProgressFormat = v.equals(progressFormats[1]) ? 1 : 0).fresh();
        b.button("  Edit Melody Messages",
                () -> Minecraft.getInstance().gui.setScreen(new MelodyMessageScreen(Minecraft.getInstance().gui.screen()))).fresh();
        b.toggle("Melody Display (party progress)", () -> config.melodyDisplay, v -> config.melodyDisplay = v).fresh()
                .desc("Shows party members' melody progress on screen");
        b.info("Shows \"<name> has 2/4 melody\" from party chat in P3 (/tmap gui)").fresh();
        b.slider("  Display Duration (s)", 0.5f, 5f,
                () -> config.melodyDisplayDuration, v -> config.melodyDisplayDuration = v, 1).fresh();
        b.toggle("  Display Sound", () -> config.melodyDisplaySound, v -> config.melodyDisplaySound = v).fresh();
        b.toggle("Terminal Solver", () -> config.terminalSolver, v -> config.terminalSolver = v)
                .desc("Highlights the answer in P3 terminals");
        String[] renderTypes = {"Odin", "Normal", "Custom GUI"};
        b.dropdown("Terminal Solver Style", renderTypes,
                () -> renderTypes[Math.max(0, Math.min(2, config.terminalRenderType))],
                v -> config.terminalRenderType = switch (v) {
                    case "Normal" -> 1;
                    case "Custom GUI" -> 2;
                    default -> 0;
                })
                .desc("Odin look, vanilla highlight or custom GUI");
        b.slider("Terminal GUI Scale", 1f, 6f,
                () -> (float) config.terminalNormalSize, v -> config.terminalNormalSize = Math.round(v), 0)
                .desc("GUI scale while a terminal is open");
        b.toggle("  Inventory Scale (all containers)", () -> config.inventoryScaleOverride, v -> config.inventoryScaleOverride = v).fresh()
                .desc("Own GUI scale for every chest menu and the inventory")
                .tags("gui scale", "inventory", "container", "chest");
        b.slider("    Inventory GUI Scale (0 = auto)", 0f, 5f,
                () -> (float) config.inventoryScale, v -> config.inventoryScale = Math.round(v), 0).fresh();
        b.slider("Custom GUI Size", 1f, 3f,
                () -> config.terminalCustomSize, v -> config.terminalCustomSize = v, 1)
                .desc("Size of the custom terminal GUI");
        b.slider("Custom GUI Roundness", 0f, 15f,
                () -> config.terminalRoundness, v -> config.terminalRoundness = v, 0)
                .desc("Corner rounding of the custom GUI");
        b.slider("Custom GUI Slot Gap", 0f, 8f,
                () -> (float) config.terminalSlotGap, v -> config.terminalSlotGap = Math.round(v), 0)
                .desc("Space between slots in the custom GUI");
        String[] slotStyles = {"Rounded", "Rect", "Bordered Rect", "Button"};
        b.dropdown("Custom GUI Slot Style", slotStyles,
                () -> slotStyles[Math.max(0, Math.min(3, config.terminalSlotStyle))],
                v -> config.terminalSlotStyle = Math.max(0, java.util.Arrays.asList(slotStyles).indexOf(v))).fresh()
                .desc("Slot shape in the custom GUI");
        b.keybind("  Terminal Click Key", () -> config.terminalDropKey, v -> config.terminalDropKey = v).fresh()
                .desc("Clicks the hovered terminal slot; mouse buttons work");
        b.toggle("Stop Melody Solver", () -> config.terminalCancelMelodySolver, v -> config.terminalCancelMelodySolver = v)
                .desc("Turns the melody solver off");
        b.toggle("  Stop Panes Solver", () -> config.terminalStopPanes, v -> config.terminalStopPanes = v).fresh();
        b.toggle("  Stop Rubix Solver", () -> config.terminalStopRubix, v -> config.terminalStopRubix = v).fresh();
        b.toggle("  Stop Click in Order Solver", () -> config.terminalStopNumbers, v -> config.terminalStopNumbers = v).fresh();
        b.toggle("  Stop Starts With Solver", () -> config.terminalStopStartsWith, v -> config.terminalStopStartsWith = v).fresh();
        b.toggle("  Stop Select All Solver", () -> config.terminalStopSelect, v -> config.terminalStopSelect = v).fresh();
        b.toggle("  Melody Keys (1-4)", () -> config.terminalMelodyKeys, v -> config.terminalMelodyKeys = v).fresh()
                .desc("Keys 1-4 click the button of that melody row");
        b.toggle("  Hide Chat & Boss Bar in Terminals", () -> config.terminalHideClutter, v -> config.terminalHideClutter = v).fresh()
                .desc("Also hides background, titles, carried item, slot highlights");
        b.slider("Melody GUI Size", 1f, 3f,
                () -> config.terminalMelodySize, v -> config.terminalMelodySize = v, 1)
                .desc("Size of the melody GUI");
        b.toggle("Show Numbers (Click in Order)", () -> config.terminalShowNumbers, v -> config.terminalShowNumbers = v)
                .desc("Click order numbers on the slots");
        String[] rubixModes = {"Fewest Clicks", "Left Clicks Only"};
        b.dropdown("Rubix Mode", rubixModes,
                () -> config.terminalRubixMode == 0 ? rubixModes[0] : rubixModes[1],
                v -> config.terminalRubixMode = v.equals(rubixModes[0]) ? 0 : 1)
                .desc("Rubix: fewest clicks or left clicks only");
        b.toggle("Client Prediction", () -> config.terminalHideClicked, v -> config.terminalHideClicked = v)
                .desc("Shows the click result before the server answers");
        b.slider("Resolve Timeout (ms)", 300f, 1200f,
                () -> (float) config.terminalReloadThreshold, v -> config.terminalReloadThreshold = Math.round(v), 0)
                .desc("Wait before an unregistered click is redone");
        b.slider("First Click Protection (ms)", 350f, 800f,
                () -> (float) config.terminalFirstClickProt, v -> config.terminalFirstClickProt = Math.round(v), 0)
                .desc("Blocks clicks right after the terminal opens");
        b.toggle("Account For Server Lag", () -> config.terminalLagProtection, v -> config.terminalLagProtection = v)
                .desc("Also blocks clicks until the server has ticked");
        b.slider("  Lag Protection Ticks", 7f, 16f,
                () -> (float) config.terminalLagProtectionTicks, v -> config.terminalLagProtectionTicks = Math.round(v), 0);
        b.toggle("Announce Solve Times", () -> config.terminalTimes, v -> config.terminalTimes = v)
                .desc("Prints your solve time to chat");
        b.button("  Reset Terminal PBs", com.teslamaps.features.TerminalSolver::resetPbs).fresh();
        b.toggle("Terminal Sounds", () -> config.terminalSounds, v -> config.terminalSounds = v).fresh()
                .desc("Your own click sound instead of Hypixel's pling");
        b.info("Replaces Hypixel's terminal pling with your own click sound").fresh();
        b.soundDropdown("  Click Sound", com.teslamaps.utils.SoundOptions.keys(),
                () -> config.terminalClickSound, v -> config.terminalClickSound = v).fresh();
        b.slider("  Click Volume", 0f, 4f, () -> config.terminalClickVolume, v -> config.terminalClickVolume = v, 2).fresh();
        b.slider("  Click Pitch", 0.5f, 2f, () -> config.terminalClickPitch, v -> config.terminalClickPitch = v, 2).fresh();
        b.toggle("  Completion Sound", () -> config.terminalCompleteSound, v -> config.terminalCompleteSound = v).fresh();
        b.soundDropdown("    Completion Sound Type", com.teslamaps.utils.SoundOptions.keys(),
                () -> config.terminalCompleteSoundId, v -> config.terminalCompleteSoundId = v).fresh();
        b.slider("    Completion Volume", 0f, 4f, () -> config.terminalCompleteVolume, v -> config.terminalCompleteVolume = v, 2).fresh();
        b.slider("    Completion Pitch", 0.5f, 2f, () -> config.terminalCompletePitch, v -> config.terminalCompletePitch = v, 2).fresh();
        b.toggle("    Skip Click Sound On Last Click", () -> config.terminalCancelLastClick, v -> config.terminalCancelLastClick = v).fresh();
        b.toggle("  Pling On Gate / Core Open", () -> config.terminalGateSound, v -> config.terminalGateSound = v).fresh();
        b.label("Terminal Simulator");
        b.slider("Simulated Ping (ms)", 0f, 500f,
                () -> (float) config.termSimPing, v -> config.termSimPing = Math.round(v), 0)
                .desc("Fake ping for /termsim");
        b.button("Open Terminal Simulator",
                () -> com.teslamaps.features.TerminalSimulator.open())
                .desc("Practice terminals offline, same as /termsim");
        b.label("Dungeon Puzzles");
        b.toggle("Blaze Solver", () -> config.solveBlaze, v -> config.solveBlaze = v)
                .desc("Shows which blaze to kill next");
        b.toggle("  Modern Blaze Solver", () -> config.modernBlazeSolver, v -> config.modernBlazeSolver = v);
        b.toggle("  Blaze Done Message", () -> config.blazeDoneMessage, v -> config.blazeDoneMessage = v);
        b.toggle("  Blaze Tracer", () -> config.blazeTracer, v -> config.blazeTracer = v);
        b.toggle("  Blaze Same HP Warning", () -> config.blazeSameHpWarning, v -> config.blazeSameHpWarning = v);
        b.slider("  Blaze Lines", 0f, 10f,
                () -> (float) config.blazeLineAmount, v -> config.blazeLineAmount = Math.round(v), 0);
        b.slider("  Blaze Line Width", 0.5f, 5f,
                () -> config.blazeLineWidth, v -> config.blazeLineWidth = v, 1);
        b.toggle("  Blaze Standing Spot + Etherwarp", () -> config.blazeSpots, v -> config.blazeSpots = v).fresh();
        b.color("    Spot Outline", () -> config.blazeSpotOutline, v -> config.blazeSpotOutline = v).fresh();
        b.color("    Spot Fill", () -> config.blazeSpotFill, v -> config.blazeSpotFill = v).fresh();
        b.color("    Etherwarp Outline", () -> config.blazeEtherOutline, v -> config.blazeEtherOutline = v).fresh();
        b.color("    Etherwarp Fill", () -> config.blazeEtherFill, v -> config.blazeEtherFill = v).fresh();
        b.toggle("Three Weirdos Solver", () -> config.solveThreeWeirdos, v -> config.solveThreeWeirdos = v)
                .desc("Marks the right chest");
        b.dropdown("  Weirdos Style", PuzzleDraw.STYLES, () -> config.weirdosStyle, v -> config.weirdosStyle = v).fresh();
        b.color("  Weirdos: Correct", () -> config.colorWeirdosCorrect, v -> config.colorWeirdosCorrect = v).fresh();
        b.color("  Weirdos: Wrong", () -> config.colorWeirdosWrong, v -> config.colorWeirdosWrong = v).fresh();
        b.toggle("  Weirdos Solved Sound", () -> config.weirdosSolvedSound, v -> config.weirdosSolvedSound = v).fresh();
        b.soundDropdown("  Weirdos Sound", com.teslamaps.utils.SoundOptions.keys(),
                () -> config.weirdosSound, v -> config.weirdosSound = v).fresh();
        b.toggle("  Weirdos: Block Wrong Chests", () -> config.weirdosBlockWrongClicks, v -> config.weirdosBlockWrongClicks = v).fresh()
                .legit().desc("Wrong chests ignore clicks once solved; sneak to override");
        b.toggle("Tic Tac Toe Solver", () -> config.solveTicTacToe, v -> config.solveTicTacToe = v)
                .desc("Marks the best move");
        b.toggle("  Show All Best Moves", () -> config.tttShowAllBest, v -> config.tttShowAllBest = v).fresh()
                .desc("Marks every equally good move instead of one");
        b.toggle("  Use Gamble Color", () -> config.tttGamble, v -> config.tttGamble = v).fresh()
                .desc("Uses the gamble color when no move is safe any more");
        b.toggle("  Predict Next Move", () -> config.tttPrediction, v -> config.tttPrediction = v).fresh()
                .desc("Marks your likely next move after the AI answers (may be off)");
        b.toggle("  Done Message (/pc)", () -> config.tttDoneMessage, v -> config.tttDoneMessage = v).fresh()
                .desc("Sends \"Tic Tac Toe done\" to party chat when you tie it");
        b.toggle("  Block Wrong Buttons", () -> config.tttBlockWrongClicks, v -> config.tttBlockWrongClicks = v).fresh()
                .legit().desc("Non-best buttons ignore clicks; sneak to override");
        b.dropdown("  Highlight Style", PuzzleDraw.STYLES, () -> config.tttStyle, v -> config.tttStyle = v).fresh();
        b.color("  Best Move Color", () -> config.colorTttBest, v -> config.colorTttBest = v).fresh();
        b.color("  Gamble Color", () -> config.colorTttGamble, v -> config.colorTttGamble = v).fresh();
        b.color("  Prediction Color", () -> config.colorTttPrediction, v -> config.colorTttPrediction = v).fresh();
        b.toggle("Creeper Beams Solver", () -> config.solveCreeperBeams, v -> config.solveCreeperBeams = v)
                .desc("Shows which lanterns to link");
        b.toggle("  Creeper Beams Tracers", () -> config.creeperBeamsTracers, v -> config.creeperBeamsTracers = v);
        b.dropdown("  Creeper Beams Style", PuzzleDraw.STYLES_WITH_DEFAULT, () -> config.creeperBeamsStyle, v -> config.creeperBeamsStyle = v).fresh();
        b.slider("  Creeper Beams Alpha", 0.05f, 1f,
                () -> config.creeperBeamsAlpha, v -> config.creeperBeamsAlpha = v, 2).fresh();
        b.toggle("Creeper Beams Ding", () -> config.creeperBeamsDing, v -> config.creeperBeamsDing = v)
                .desc("Sound when a beam pair is solved");
        b.soundDropdown("  Ding Sound", com.teslamaps.utils.SoundOptions.keys(),
                () -> config.creeperBeamsSound, v -> config.creeperBeamsSound = v).fresh();
        b.toggle("  Mute Creeper Hurt (room only)", () -> config.creeperBeamsMuteHurt, v -> config.creeperBeamsMuteHurt = v).fresh()
                .desc("Creeper hurt and primed sounds, only inside Creeper Beams");
        b.toggle("  Mute Explosion (room only)", () -> config.creeperBeamsMuteExplosion, v -> config.creeperBeamsMuteExplosion = v).fresh()
                .desc("The explosion when the puzzle is done, only inside Creeper Beams");
        b.toggle("Boulder Solver", () -> config.solveBoulder, v -> config.solveBoulder = v)
                .desc("Shows which boulders to click");
        b.toggle("  Show All Boulder Clicks", () -> config.showAllBoulderClicks, v -> config.showAllBoulderClicks = v);
        b.toggle("  Boulder: Highlight Button", () -> config.boulderClickBlock, v -> config.boulderClickBlock = v);
        b.toggle("Quiz (Trivia) Solver", () -> config.solveQuiz, v -> config.solveQuiz = v)
                .desc("Marks the correct trivia answer");
        b.toggle("  Quiz Beacon Beam", () -> config.quizBeacon, v -> config.quizBeacon = v);
        b.toggle("  Quiz Chat Highlight", () -> config.quizChatHighlight, v -> config.quizChatHighlight = v);
        b.toggle("  Quiz Hide Wrong Answers", () -> config.quizHideWrongAnswers, v -> config.quizHideWrongAnswers = v);
        b.toggle("  Quiz Question Timer", () -> config.quizTimer, v -> config.quizTimer = v).fresh();
        b.toggle("  Quiz Question Splits", () -> config.quizSplits, v -> config.quizSplits = v).fresh();
        b.dropdown("    Splits Time Format", com.teslamaps.dungeon.puzzle.QuizExtras.FORMATS,
                () -> config.quizSplitsFormat, v -> config.quizSplitsFormat = v).fresh();
        b.color("  Quiz Chat Color", () -> config.colorQuizChat, v -> config.colorQuizChat = v).fresh();
        b.dropdown("  Quiz Style", PuzzleDraw.STYLES_WITH_DEFAULT, () -> config.quizStyle, v -> config.quizStyle = v).fresh();
        b.toggle("  Quiz Depth Check", () -> config.quizDepthCheck, v -> config.quizDepthCheck = v).fresh()
                .desc("Hide the answer box behind walls");
        b.toggle("  Quiz: Block Wrong Answers", () -> config.quizBlockWrongClicks, v -> config.quizBlockWrongClicks = v).fresh()
                .legit().desc("Wrong answers ignore clicks once known; sneak to override");
        b.toggle("Teleport Maze Solver", () -> config.solveTPMaze, v -> config.solveTPMaze = v)
                .desc("Marks the portal to take next");
        b.toggle("  Next Portal Tracer", () -> config.tpMazeTracer, v -> config.tpMazeTracer = v);
        b.toggle("  Prioritize Diagonal Portals", () -> config.tpMazePrioritizeDiagonal, v -> config.tpMazePrioritizeDiagonal = v);
        b.toggle("Water Board Solver", () -> config.solveWaterBoard, v -> config.solveWaterBoard = v)
                .desc("Shows which levers to flip and when");
        b.toggle("  Water Board Tracers", () -> config.waterBoardTracers, v -> config.waterBoardTracers = v);
        b.toggle("  Water Board Colored Countdown", () -> config.waterBoardColorStages, v -> config.waterBoardColorStages = v);
        String[] waterSets = {"Standard", "Optimized (Odin)", "Efficient (Devonian)"};
        b.dropdown("  Water Board Solutions", waterSets,
                () -> waterSets[Math.max(0, Math.min(2, config.waterBoardSolutionSet))],
                v -> config.waterBoardSolutionSet = Math.max(0, java.util.Arrays.asList(waterSets).indexOf(v)));
        b.toggle("  Water Flow Preview", () -> config.waterBoardPreview, v -> config.waterBoardPreview = v).fresh();
        b.toggle("    Preview Lever You Look At", () -> config.waterBoardPreviewLevers, v -> config.waterBoardPreviewLevers = v).fresh();
        b.toggle("Ice Fill Solver", () -> config.solveIceFill, v -> config.solveIceFill = v)
                .desc("Draws the Ice Fill path");
        b.toggle("  Ice Fill Optimized", () -> config.iceFillOptimized, v -> config.iceFillOptimized = v);
        b.toggle("  Ice Fill: Solve From Blocks", () -> config.iceFillDynamic, v -> config.iceFillDynamic = v);
        b.toggle("  Ice Fill Color Gradient", () -> config.iceFillGradient, v -> config.iceFillGradient = v);
        b.slider("  Ice Fill Line Width", 1f, 8f,
                () -> config.iceFillLineWidth, v -> config.iceFillLineWidth = v, 1);
        b.toggle("Ice Path Solver", () -> config.icePathSolver, v -> config.icePathSolver = v)
                .desc("Draws the silverfish route");
        b.toggle("  Ice Path: Follow Silverfish", () -> config.icePathDynamic, v -> config.icePathDynamic = v);
        b.toggle("Arrow Align Solver", () -> config.solveArrowAlign, v -> config.solveArrowAlign = v)
                .desc("Shows how many clicks each frame needs");
        b.toggle("  Block Wrong Clicks", () -> config.arrowAlignBlockWrong, v -> config.arrowAlignBlockWrong = v).fresh()
                .desc("Correct frames ignore clicks; sneak or override key clicks");
        b.keybind("    Override Key (unbound = sneak)", () -> config.arrowAlignOverrideKey, v -> config.arrowAlignOverrideKey = v).fresh();
        b.toggle("    Invert (block only while held)", () -> config.arrowAlignInvertOverride, v -> config.arrowAlignInvertOverride = v).fresh();
        b.toggle("Puzzle Timers", () -> config.puzzleTimers, v -> config.puzzleTimers = v)
                .desc("Reports how long each puzzle took");
        b.toggle("Puzzle HUD", () -> config.puzzleHud, v -> config.puzzleHud = v).fresh()
                .desc("Puzzle list with status on the HUD");
        b.toggle("  Show Player Names", () -> config.puzzleHudPlayers, v -> config.puzzleHudPlayers = v).fresh();
        b.toggle("  Only Before Run Start", () -> config.puzzleHudPreRunOnly, v -> config.puzzleHudPreRunOnly = v).fresh();
        b.toggle("  Failed / Missing Count", () -> config.puzzleHudCounts, v -> config.puzzleHudCounts = v).fresh();
        b.toggle("  Only Failed / Missing", () -> config.puzzleHudCountsOnly, v -> config.puzzleHudCountsOnly = v).fresh();
        b.button("Reset Puzzle Solvers", () -> com.teslamaps.dungeon.puzzle.PuzzleReset.reset("all")).fresh()
                .desc("Restarts every solver, like /tmap puzzle reset");
        b.toggle("Terracotta Spawn Timers (F6/M6)", () -> config.terracottaTimer, v -> config.terracottaTimer = v)
                .desc("Spawn timers for the terracotta in F6/M6");
        b.label("Puzzle Colors");
        b.color("Boulder Click", () -> config.colorBoulder, v -> config.colorBoulder = v);
        b.color("Boulder Button", () -> config.colorBoulderClickBlock, v -> config.colorBoulderClickBlock = v);
        b.color("Blaze: First", () -> config.blazeColorFirst, v -> config.blazeColorFirst = v);
        b.color("Blaze: Second", () -> config.blazeColorSecond, v -> config.blazeColorSecond = v);
        b.color("Blaze: Third", () -> config.blazeColorThird, v -> config.blazeColorThird = v);
        b.color("Blaze: Wrong", () -> config.blazeColorRest, v -> config.blazeColorRest = v);
        b.color("Quiz Correct", () -> config.colorQuiz, v -> config.colorQuiz = v);
        b.color("Ice Fill Path", () -> config.colorIceFill, v -> config.colorIceFill = v);
        b.color("Ice Fill Path End", () -> config.colorIceFillEnd, v -> config.colorIceFillEnd = v);
        b.color("Ice Path: Next", () -> config.colorIcePathNext, v -> config.colorIcePathNext = v);
        b.color("Ice Path: Rest", () -> config.colorIcePathRest, v -> config.colorIcePathRest = v);
        b.color("Teleport Maze: Single", () -> config.colorTPMazeOne, v -> config.colorTPMazeOne = v);
        b.color("Teleport Maze: Multiple", () -> config.colorTPMazeMultiple, v -> config.colorTPMazeMultiple = v);
        b.color("Teleport Maze: Visited", () -> config.colorTPMazeVisited, v -> config.colorTPMazeVisited = v);
        b.color("Teleport Maze: Tracer", () -> config.colorTPMazeTracer, v -> config.colorTPMazeTracer = v);
        b.color("Puzzle Unexplored", () -> config.colorPuzzleUnexplored, v -> config.colorPuzzleUnexplored = v);
        b.color("Simon Says: First", () -> config.colorSimonSaysFirst, v -> config.colorSimonSaysFirst = v);
        b.color("Simon Says: Second", () -> config.colorSimonSaysSecond, v -> config.colorSimonSaysSecond = v);
        b.color("Simon Says: Third+", () -> config.colorSimonSaysThird, v -> config.colorSimonSaysThird = v);
        b.color("Water Board: First", () -> config.colorWaterFirst, v -> config.colorWaterFirst = v);
        b.color("Water Board: Second", () -> config.colorWaterSecond, v -> config.colorWaterSecond = v);
        b.label("Terminal Colors");
        b.color("Background", () -> config.terminalBackgroundColor, v -> config.terminalBackgroundColor = v);
        b.color("Panes", () -> config.terminalPanesColor, v -> config.terminalPanesColor = v);
        b.color("Rubix 1", () -> config.terminalRubixColor1, v -> config.terminalRubixColor1 = v);
        b.color("Rubix 2", () -> config.terminalRubixColor2, v -> config.terminalRubixColor2 = v);
        b.color("Rubix -1", () -> config.terminalRubixColorNeg1, v -> config.terminalRubixColorNeg1 = v);
        b.color("Rubix -2", () -> config.terminalRubixColorNeg2, v -> config.terminalRubixColorNeg2 = v);
        b.color("Order 1", () -> config.terminalOrderColor1, v -> config.terminalOrderColor1 = v);
        b.color("Order 2", () -> config.terminalOrderColor2, v -> config.terminalOrderColor2 = v);
        b.color("Order 3", () -> config.terminalOrderColor3, v -> config.terminalOrderColor3 = v);
        b.color("Order 4", () -> config.terminalOrderColor4, v -> config.terminalOrderColor4 = v).fresh();
        b.color("Starts With", () -> config.terminalStartsWithColor, v -> config.terminalStartsWithColor = v);
        b.color("Select", () -> config.terminalSelectColor, v -> config.terminalSelectColor = v);
        b.color("Melody Column", () -> config.terminalMelodyColumnColor, v -> config.terminalMelodyColumnColor = v);
        b.color("Melody Pointer", () -> config.terminalMelodyPointerColor, v -> config.terminalMelodyPointerColor = v);
        b.color("Melody Background", () -> config.terminalMelodyBackgroundColor, v -> config.terminalMelodyBackgroundColor = v);
    }
}
