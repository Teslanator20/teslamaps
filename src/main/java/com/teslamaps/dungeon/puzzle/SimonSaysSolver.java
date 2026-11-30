package com.teslamaps.dungeon.puzzle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.teslamaps.TeslaMaps;
import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.dungeon.DungeonManager;
import com.teslamaps.render.ESPRenderer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class SimonSaysSolver {

    private static final BlockPos START_BUTTON = new BlockPos(110, 121, 91);

    private static final Set<BlockPos> GRID = Set.of(
        new BlockPos(110, 123, 92), new BlockPos(110, 123, 93), new BlockPos(110, 123, 94), new BlockPos(110, 123, 95),
        new BlockPos(110, 122, 92), new BlockPos(110, 122, 93), new BlockPos(110, 122, 94), new BlockPos(110, 122, 95),
        new BlockPos(110, 121, 92), new BlockPos(110, 121, 93), new BlockPos(110, 121, 94), new BlockPos(110, 121, 95),
        new BlockPos(110, 120, 92), new BlockPos(110, 120, 93), new BlockPos(110, 120, 94), new BlockPos(110, 120, 95)
    );

    private static final List<BlockPos> clickSequence = new ArrayList<>();
    private static int clickIndex = 0;

    public static int getClicked() { return clickIndex; }
    public static int getSequenceSize() { return clickSequence.size(); }
    private static boolean firstPhase = true;
    private static int lastLanternTick = -1;
    private static int startClickCount = 0;
    private static long lastTickTime = 0;

    // SS broke/restart alerts (Noamm port): watch the device while it isn't completed yet
    private static final java.util.regex.Pattern DEVICE_PATTERN =
            java.util.regex.Pattern.compile("(.+) (activated|completed) a (terminal|device|lever)! \\((\\d)/(\\d)\\)");
    private static final List<BlockPos> OBSIDIANS = new ArrayList<>();
    private static final List<BlockPos> BUTTONS = new ArrayList<>();
    static {
        for (int y = 120; y <= 123; y++)
            for (int z = 92; z <= 95; z++) {
                OBSIDIANS.add(new BlockPos(111, y, z));
                BUTTONS.add(new BlockPos(110, y, z));
            }
    }
    private static boolean monitoring = false;
    private static int thingsDone = 0;
    private static int breakTicks = 0;
    private static boolean canBreak = false;
    private static boolean wasBroken = false;
    private static long ssStartTick = 0;

    public static void tick() {
        if (!DungeonManager.isInDungeon()) {
            reset();
            return;
        }

        String floor = DungeonManager.getFloorName();
        if (floor == null || (!floor.contains("F7") && !floor.contains("M7"))) {
            reset();
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        BlockPos playerPos = mc.player.blockPosition();

        long now = System.currentTimeMillis();
        if (now - lastTickTime < 50) return;
        lastTickTime = now;

        // alerts work without the solver enabled
        tickAlerts(mc);

        if (!TeslaMapsConfig.get().solveSimonSays) {
            clearSolver();
            return;
        }

        if (playerPos.distToLowCornerSqr(110, 121, 91) > 400) {
            return;
        }

        if (firstPhase && lastLanternTick >= 0) {
            lastLanternTick++;
            if (lastLanternTick > 10) {
                int buttonCount = 0;
                for (BlockPos pos : GRID) {
                    if (mc.level.getBlockState(pos).getBlock() == Blocks.STONE_BUTTON) {
                        buttonCount++;
                    }
                }
                if (buttonCount > 8) {
                    TeslaMaps.debug("[SimonSays] Grid reset detected");
                    firstPhase = false;
                    startClickCount = 0;
                    lastLanternTick = -1;
                }
            }
        }
    }

    public static void onBlockUpdate(BlockPos pos, BlockState oldState, BlockState newState) {
        if (!TeslaMapsConfig.get().solveSimonSays) return;
        if (!DungeonManager.isInDungeon()) return;
        String floor = DungeonManager.getFloorName();
        if (floor == null || (!floor.contains("F7") && !floor.contains("M7"))) return; // device coords are F7/M7 boss only

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        if (pos.equals(START_BUTTON)) {
            if (newState.getBlock() == Blocks.STONE_BUTTON &&
                newState.hasProperty(BlockStateProperties.POWERED) && newState.getValue(BlockStateProperties.POWERED)) {
                clickSequence.clear();
                clickIndex = 0;
                firstPhase = true;
                lastLanternTick = -1;
                TeslaMaps.debug("[SimonSays] Start button pressed, resetting");
            }
            return;
        }

        if (pos.getX() == 111 && pos.getY() >= 120 && pos.getY() <= 123 && pos.getZ() >= 92 && pos.getZ() <= 95) {
            if (oldState.getBlock() == Blocks.SEA_LANTERN && newState.getBlock() == Blocks.OBSIDIAN) {
                if (!clickSequence.contains(pos)) {
                    clickSequence.add(pos.immutable());
                    lastLanternTick = 0;
                    TeslaMaps.debug("[SimonSays] Added to sequence: {} (total: {})", pos, clickSequence.size());

                    if (firstPhase) {
                        if (clickSequence.size() == 2) {
                            BlockPos first = clickSequence.get(0);
                            clickSequence.set(0, clickSequence.get(1));
                            clickSequence.set(1, first);
                        } else if (clickSequence.size() == 3) {
                            clickSequence.remove(1);
                        }
                    }
                }
            }
        }

        if (pos.getX() == 110 && pos.getY() >= 120 && pos.getY() <= 123 && pos.getZ() >= 92 && pos.getZ() <= 95) {
            if (oldState.getBlock() == Blocks.STONE_BUTTON &&
                newState.hasProperty(BlockStateProperties.POWERED) && newState.getValue(BlockStateProperties.POWERED)) {
                BlockPos lanternPos = pos.east(); // x+1 is the lantern position
                int index = clickSequence.indexOf(lanternPos);
                if (index >= 0) {
                    clickIndex = index + 1;
                    if (clickIndex >= clickSequence.size()) {
                        clickSequence.clear();
                        clickIndex = 0;
                        firstPhase = false;
                        TeslaMaps.debug("[SimonSays] Round complete!");
                    }
                }
            } else if (newState.isAir()) {
                int air = 0;
                for (BlockPos p : GRID) {
                    if (p.equals(pos) || mc.level.getBlockState(p).isAir()) air++;
                }
                if (air > 8) {
                    clickSequence.clear();
                    clickIndex = 0;
                }
            }
        }
    }

    public static void onChatMessage(String message) {
        message = message.replaceAll("(?i)§[0-9A-FK-OR]", "").trim();
        if (message.equals("[BOSS] Goldor: Who dares trespass into my domain?")) {
            startClickCount = 0;
            monitoring = true;
            thingsDone = 0;
            breakTicks = 0;
            canBreak = false;
            wasBroken = false;
            ssStartTick = com.teslamaps.utils.ServerTickTimer.now();
            return;
        }

        java.util.regex.Matcher m = DEVICE_PATTERN.matcher(message);
        if (!m.matches()) return;
        if (ssStartTick > 0 && m.group(3).equals("device")) checkSsTime(m.group(1));
        if (!monitoring) return;
        String type = m.group(3);
        int completed;
        try { completed = Integer.parseInt(m.group(4)); } catch (NumberFormatException e) { return; }
        if (type.equals("terminal") || type.equals("lever")) {
            thingsDone++;
        } else if (type.equals("device") && thingsDone + 1 >= completed) {
            monitoring = false; // SS completed -> stop watching for breaks
        }
    }

    // Ported from NoammAddons' SimonSays.kt: device done by a player at the SS device
    private static void checkSsTime(String name) {
        TeslaMapsConfig c = TeslaMapsConfig.get();
        Minecraft mc = Minecraft.getInstance();
        if (!c.simonSaysTime || mc.level == null || mc.player == null) return;
        net.minecraft.world.entity.player.Player p = null;
        for (net.minecraft.world.entity.player.Player pl : mc.level.players()) {
            if (pl.getName().getString().equals(name)) { p = pl; break; }
        }
        if (p == null || p.distanceToSqr(110.5, 121.5, 93.5) > 25) return;
        double secs = (com.teslamaps.utils.ServerTickTimer.now() - ssStartTick) / 20.0;
        ssStartTick = 0;
        double pb = c.simonSaysPb;
        String suffix;
        if (pb <= 0 || secs < pb) {
            suffix = pb <= 0 ? " §d§l(PB)" : String.format(java.util.Locale.ROOT, " §d§l(PB) §7old: %.2fs", pb);
            c.simonSaysPb = secs;
            TeslaMapsConfig.save();
        } else {
            suffix = String.format(java.util.Locale.ROOT, " §7(PB: %.2fs)", pb);
        }
        mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                String.format(java.util.Locale.ROOT, "§b[TeslaMaps] §bSimon Says took §e%.2fs", secs) + suffix));
    }

    // watches the device state: obsidians appearing = running, all buttons gone = broke
    private static void tickAlerts(Minecraft mc) {
        TeslaMapsConfig c = TeslaMapsConfig.get();
        if (!monitoring || !c.simonSaysAlerts) return;

        boolean deviceRunning = false;
        for (BlockPos p : OBSIDIANS) {
            if (!mc.level.getBlockState(p).is(Blocks.OBSIDIAN)) { deviceRunning = true; break; }
        }

        if (deviceRunning) {
            breakTicks = 12;
            canBreak = true;
            if (wasBroken) {
                wasBroken = false;
                if (c.simonSaysAlertChat && mc.getConnection() != null) com.teslamaps.features.ChatQueue.command("pc SS Started Again!");
                title(mc, "§a§l§nSS Started!");
            }
            return;
        }

        if (--breakTicks > 0 || !canBreak) return;
        for (BlockPos p : BUTTONS) {
            if (!mc.level.getBlockState(p).isAir()) return;
        }

        canBreak = false;
        wasBroken = true;
        if (c.simonSaysAlertChat && mc.getConnection() != null) com.teslamaps.features.ChatQueue.command("pc SS Broke!");
        if (mc.player != null) mc.player.playSound(net.minecraft.sounds.SoundEvents.ANVIL_LAND, 1.0f, 0f);
        title(mc, "§c§l§nSS BROKE!");
        clickSequence.clear();
        clickIndex = 0;
    }

    private static void title(Minecraft mc, String text) {
        if (mc.gui == null) return;
        mc.gui.hud.setTimes(0, 25, 5);
        mc.gui.hud.setTitle(net.minecraft.network.chat.Component.literal(text));
    }

    // true = swallow the click: it's a device button but not the next one in the sequence (sneak overrides)
    public static boolean blockClick(BlockPos pos) {
        TeslaMapsConfig c = TeslaMapsConfig.get();
        if (com.teslamaps.adm.practice.AdmSimonSays.overrides()) return c.simonSaysBlockWrongClicks && com.teslamaps.adm.practice.AdmSimonSays.blockClick(pos);
        if (!c.solveSimonSays || !c.simonSaysBlockWrongClicks) return false;
        if (pos.getX() != 110 || pos.getY() < 120 || pos.getY() > 123 || pos.getZ() < 92 || pos.getZ() > 95) return false;
        if (pos.equals(START_BUTTON)) return false;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.player.isCrouching()) return false;
        String floor = DungeonManager.getFloorName();
        if (floor == null || (!floor.contains("F7") && !floor.contains("M7"))) return false;
        if (mc.level.getBlockState(pos).getBlock() != Blocks.STONE_BUTTON) return false;
        if (clickSequence.isEmpty() || clickIndex >= clickSequence.size()) return false;

        BlockPos expectedButton = clickSequence.get(clickIndex).west();
        return !pos.equals(expectedButton);
    }

    public static void render(PoseStack matrices, Vec3 cameraPos) {
        if (com.teslamaps.adm.practice.AdmSimonSays.overrides()) return;
        if (!TeslaMapsConfig.get().solveSimonSays) return;
        if (clickSequence.isEmpty() || clickIndex >= clickSequence.size()) return;

        int firstColor = TeslaMapsConfig.parseColor(TeslaMapsConfig.get().colorSimonSaysFirst);
        int secondColor = TeslaMapsConfig.parseColor(TeslaMapsConfig.get().colorSimonSaysSecond);
        int thirdColor = TeslaMapsConfig.parseColor(TeslaMapsConfig.get().colorSimonSaysThird);

        for (int i = clickIndex; i < clickSequence.size(); i++) {
            BlockPos lanternPos = clickSequence.get(i);
            BlockPos buttonPos = lanternPos.west();

            int color = switch (i - clickIndex) {
                case 0 -> firstColor;
                case 1 -> secondColor;
                default -> thirdColor;
            };

            AABB box = new AABB(
                buttonPos.getX() + 0.05, buttonPos.getY() + 0.37, buttonPos.getZ() + 0.3,
                buttonPos.getX() - 0.15, buttonPos.getY() + 0.63, buttonPos.getZ() + 0.7
            );
            ESPRenderer.drawESPBox(matrices, box, color, cameraPos);
        }
    }

    private static void clearSolver() {
        clickSequence.clear();
        clickIndex = 0;
        firstPhase = true;
        lastLanternTick = -1;
        startClickCount = 0;
    }

    public static void reset() {
        clearSolver();
        monitoring = false;
        thingsDone = 0;
        breakTicks = 0;
        canBreak = false;
        wasBroken = false;
        ssStartTick = 0;
    }
}
