package com.teslamaps.dungeon.puzzle;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.teslamaps.TeslaMaps;
import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.dungeon.DungeonManager;
import com.teslamaps.map.DungeonRoom;
import com.teslamaps.render.ESPRenderer;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class WaterBoardSolver {

    private static final String[] SOLUTION_FILES = {"watertimes", "watertimes_optimized", "watertimes_efficient"};
    private static final JsonObject[] SOLUTION_SETS = new JsonObject[SOLUTION_FILES.length];

    private static final int[] TOP_LEFT_BLOCK = {16, 26};
    private static final int[] TOP_RIGHT_BLOCK = {14, 26};

    public enum LeverType {
        QUARTZ("quartz", Blocks.QUARTZ_BLOCK, 20, 61, 20),
        GOLD("gold", Blocks.GOLD_BLOCK, 20, 61, 15),
        COAL("coal", Blocks.COAL_BLOCK, 20, 61, 10),
        DIAMOND("diamond", Blocks.DIAMOND_BLOCK, 10, 61, 20),
        EMERALD("emerald", Blocks.EMERALD_BLOCK, 10, 61, 15),
        TERRACOTTA("terracotta", Blocks.TERRACOTTA, 10, 61, 10),
        WATER("water", Blocks.LAVA, 15, 60, 5);

        public final String name;
        public final Block block;
        public final int x, y, z;

        LeverType(String name, Block block, int x, int y, int z) {
            this.name = name;
            this.block = block;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public static LeverType fromName(String name) {
            for (LeverType type : values()) {
                if (type.name.equalsIgnoreCase(name)) {
                    return type;
                }
            }
            return null;
        }
    }

    private static int variant = -1;
    private static String subvariant = null;
    private static Map<LeverType, List<Double>> solution = null;
    private static long waterStartTick = -1;
    private static final List<Label> labels = new ArrayList<>();
    private static BlockPos firstPos, secondPos;
    private static boolean inWaterBoard = false;
    private static DungeonRoom currentRoom = null;
    private static int cornerX = 0;
    private static int cornerZ = 0;
    private static int rotation = -1;
    private static int variantAttempts = 0;

    static {
        loadSolutions();
    }

    private static void loadSolutions() {
        for (int i = 0; i < SOLUTION_FILES.length; i++) {
            SOLUTION_SETS[i] = new JsonObject();
            try (InputStream is = WaterBoardSolver.class.getResourceAsStream("/assets/teslamaps/puzzles/" + SOLUTION_FILES[i] + ".json")) {
                if (is != null) SOLUTION_SETS[i] = JsonParser.parseReader(new InputStreamReader(is)).getAsJsonObject();
            } catch (Exception e) {
                TeslaMaps.LOGGER.error("[WaterBoardSolver] Failed to load " + SOLUTION_FILES[i], e);
            }
        }
    }

    public static void tick() {
        if (!TeslaMapsConfig.get().solveWaterBoard) {
            reset();
            return;
        }

        if (!DungeonManager.isInDungeon()) {
            reset();
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        DungeonRoom room = DungeonManager.getCurrentRoom();
        if (room == null || room.getName() == null || !room.getName().equals("Water Board")) {
            if (inWaterBoard) {
                reset();
            }
            return;
        }

        if (!inWaterBoard) {
            inWaterBoard = true;
            currentRoom = room;
            variant = -1;
            subvariant = null;
            solution = null;
            waterStartTick = -1;
            variantAttempts = 0;

            rotation = room.getRotation();
            cornerX = room.getCornerX();
            cornerZ = room.getCornerZ();

            TeslaMaps.debug("[WaterBoardSolver] Entered Water Board room, rotation={}, corner=({},{})",
                rotation, cornerX, cornerZ);
        }

        if (rotation < 0 && room.getRotation() >= 0) {
            rotation = room.getRotation();
            cornerX = room.getCornerX();
            cornerZ = room.getCornerZ();
        }

        // retry variant detection: the board blocks are often not loaded yet on the first tick after entering
        if (variant < 0 && rotation >= 0) {
            if (variantAttempts % 20 == 0) detectVariant(mc);
            variantAttempts++;
        }

        if (variant >= 0 && subvariant == null && rotation >= 0) {
            detectSubvariant(mc);
        }

        buildLabels();
    }

    private static int[] rotatePos(int x, int z, int degree) {
        return switch (degree % 360) {
            case 0 -> new int[]{x, z};
            case 90 -> new int[]{z, -x};
            case 180 -> new int[]{-x, -z};
            case 270 -> new int[]{-z, x};
            default -> new int[]{x, z};
        };
    }

    private static int[] fromComp(int x, int z) {
        if (rotation < 0) return null;
        int[] rotated = rotatePos(x, z, (360 - rotation) % 360);
        return new int[]{rotated[0] + cornerX, rotated[1] + cornerZ};
    }

    public static boolean roomKnown() {
        return inWaterBoard && rotation >= 0;
    }

    /** Room-relative x/z to world x/z, null while the rotation is unknown. */
    public static int[] toWorld(int x, int z) {
        return fromComp(x, z);
    }

    public static int[] toRelative(int worldX, int worldZ) {
        if (rotation < 0) return null;
        return rotatePos(worldX - cornerX, worldZ - cornerZ, rotation);
    }

    private static void detectVariant(Minecraft mc) {
        if (rotation < 0) {
            TeslaMaps.LOGGER.warn("[WaterBoardSolver] No rotation detected yet");
            return;
        }

        // Odin-style: a single identifying block per pattern is enough
        variant = readVariantSingle(mc, cornerX, cornerZ, rotation);
        if (variant >= 0) {
            TeslaMaps.debug("[WaterBoardSolver] Detected variant {} (corner=({},{}) rot={})",
                variant, cornerX, cornerZ, rotation);
            return;
        }

        // rare: multi-component room picked the wrong corner/rotation -> the normal read above stayed -1.
        // only then brute-force the other component corners x rotations with the stricter pair check.
        detectVariantFallback(mc);
    }

    private static int readVariantSingle(Minecraft mc, int cx, int cz, int rot) {
        if (blockAtComp(mc, 14, 27, rot, cx, cz, 77) == Blocks.TERRACOTTA) return 0;
        if (blockAtComp(mc, 16, 27, rot, cx, cz, 78) == Blocks.EMERALD_BLOCK) return 1;
        if (blockAtComp(mc, 14, 27, rot, cx, cz, 78) == Blocks.DIAMOND_BLOCK) return 2;
        if (blockAtComp(mc, 14, 27, rot, cx, cz, 78) == Blocks.QUARTZ_BLOCK) return 3;
        return -1;
    }

    private static void detectVariantFallback(Minecraft mc) {
        if (currentRoom == null) return;
        // blue terracotta corner per rotation, same offsets as RoomScanner
        int[][] offsets = {{-15, -15}, {15, -15}, {15, 15}, {-15, 15}};

        for (int[] comp : currentRoom.getComponents()) {
            int[] center = com.teslamaps.scanner.ComponentGrid.gridToWorld(comp[0], comp[1]);
            for (int i = 0; i < 4; i++) {
                if (tryDetect(mc, center[0] + offsets[i][0], center[1] + offsets[i][1], i * 90)) return;
            }
        }
    }

    private static boolean tryDetect(Minecraft mc, int cx, int cz, int rot) {
        for (int y : new int[]{77, 78}) {
            int v = readVariant(mc, cx, cz, rot, y);
            if (v < 0 && y == 78) v = readVariantSingle(mc, cx, cz, rot);
            if (v >= 0) {
                cornerX = cx;
                cornerZ = cz;
                rotation = rot;
                variant = v;
                TeslaMaps.debug("[WaterBoardSolver] Detected variant {} at corner=({},{}) rot={} Y={}", v, cx, cz, rot, y);
                return true;
            }
        }
        return false;
    }

    private static int readVariant(Minecraft mc, int cx, int cz, int rot, int y) {
        Block left = blockAtComp(mc, TOP_LEFT_BLOCK[0], TOP_LEFT_BLOCK[1], rot, cx, cz, y);
        Block right = blockAtComp(mc, TOP_RIGHT_BLOCK[0], TOP_RIGHT_BLOCK[1], rot, cx, cz, y);
        if (left == Blocks.AIR || left == Blocks.STONE)
            left = blockAtComp(mc, TOP_LEFT_BLOCK[0], TOP_LEFT_BLOCK[1] + 1, rot, cx, cz, y);
        if (right == Blocks.AIR || right == Blocks.STONE)
            right = blockAtComp(mc, TOP_RIGHT_BLOCK[0], TOP_RIGHT_BLOCK[1] + 1, rot, cx, cz, y);

        if (left == Blocks.GOLD_BLOCK && right == Blocks.TERRACOTTA) return 0;
        if (left == Blocks.EMERALD_BLOCK && right == Blocks.QUARTZ_BLOCK) return 1;
        if (left == Blocks.QUARTZ_BLOCK && right == Blocks.DIAMOND_BLOCK) return 2;
        if (left == Blocks.GOLD_BLOCK && right == Blocks.QUARTZ_BLOCK) return 3;
        return -1;
    }

    private static Block blockAtComp(Minecraft mc, int x, int z, int rot, int cx, int cz, int y) {
        int[] r = rotatePos(x, z, (360 - rot) % 360);
        return mc.level.getBlockState(new BlockPos(r[0] + cx, y, r[1] + cz)).getBlock();
    }

    private static void detectSubvariant(Minecraft mc) {
        StringBuilder sb = new StringBuilder();

        // doors 0-4 = wool columns at z 19..15; any block present = column extended (door closed).
        // color-agnostic on purpose - exact wool matching broke on some boards (like Odin does it)
        for (int idx = 0; idx < 5; idx++) {
            int[] pos = fromComp(15, 19 - idx);
            if (pos == null) continue;

            if (!mc.level.getBlockState(new BlockPos(pos[0], 56, pos[1])).isAir()) {
                sb.append(idx);
            }
        }

        String detected = sb.toString();

        if (detected.length() == 3) {
            subvariant = detected;
            TeslaMaps.debug("[WaterBoardSolver] Detected subvariant (doors): '{}'", subvariant);
            loadSolution();
        }
    }

    private static void loadSolution() {
        int set = Math.max(0, Math.min(SOLUTION_SETS.length - 1, TeslaMapsConfig.get().waterBoardSolutionSet));
        JsonObject SOLUTIONS = SOLUTION_SETS[set];
        if (SOLUTIONS == null || variant < 0 || subvariant == null) return;

        String variantKey = String.valueOf(variant + 1);

        TeslaMaps.debug("[WaterBoardSolver] Looking up solution for variant={} doors={}", variantKey, subvariant);

        JsonObject variantSolutions = SOLUTIONS.getAsJsonObject(variantKey);
        if (variantSolutions == null) {
            TeslaMaps.LOGGER.warn("[WaterBoardSolver] No solutions for variant {}", variantKey);
            return;
        }

        JsonObject doorSolution = variantSolutions.getAsJsonObject(subvariant);
        if (doorSolution == null) {
            TeslaMaps.LOGGER.warn("[WaterBoardSolver] No solution for variant {} doors {}", variantKey, subvariant);
            return;
        }

        solution = new EnumMap<>(LeverType.class);
        for (Map.Entry<String, JsonElement> entry : doorSolution.entrySet()) {
            LeverType leverType = LeverType.fromName(entry.getKey());
            if (leverType != null) {
                List<Double> times = new ArrayList<>();
                for (JsonElement elem : entry.getValue().getAsJsonArray()) {
                    times.add(elem.getAsDouble());
                }
                solution.put(leverType, times);
            }
        }

        TeslaMaps.debug("[WaterBoardSolver] Loaded solution with {} lever types", solution.size());
    }

    public static void onLeverClick(BlockPos pos) {
        if (!TeslaMapsConfig.get().solveWaterBoard || solution == null) return;

        for (LeverType leverType : LeverType.values()) {
            int[] leverPos = fromComp(leverType.x, leverType.z);
            if (leverPos == null) continue;

            if (Math.abs(pos.getX() - leverPos[0]) <= 1 &&
                Math.abs(pos.getY() - leverType.y) <= 1 &&
                Math.abs(pos.getZ() - leverPos[1]) <= 1) {

                List<Double> times = solution.get(leverType);
                if (times != null && !times.isEmpty()) {
                    times.remove(0);
                    TeslaMaps.debug("[WaterBoardSolver] {} clicked, {} times remaining",
                        leverType.name, times.size());

                    if (leverType == LeverType.WATER && waterStartTick < 0) {
                        waterStartTick = com.teslamaps.utils.ServerTickTimer.now();
                        TeslaMaps.debug("[WaterBoardSolver] Water lever clicked, timer started");
                    }
                }
                break;
            }
        }
    }

    private static void buildLabels() {
        labels.clear();
        firstPos = secondPos = null;
        if (solution == null) return;

        List<LeverTime> remaining = new ArrayList<>();
        for (Map.Entry<LeverType, List<Double>> entry : solution.entrySet()) {
            LeverType leverType = entry.getKey();
            List<Double> times = entry.getValue();

            int[] pos = fromComp(leverType.x, leverType.z);
            if (pos == null) continue;

            for (int i = 0; i < times.size(); i++) {
                remaining.add(new LeverTime(leverType.name, new BlockPos(pos[0], leverType.y, pos[1]), times.get(i), i));
            }
        }
        if (remaining.isEmpty()) return;

        remaining.sort((a, b) -> {
            if (a.time == 0.0 && b.time != 0.0) return -1;
            if (b.time == 0.0 && a.time != 0.0) return 1;
            return Double.compare(a.time, b.time);
        });

        firstPos = remaining.get(0).pos;
        if (remaining.size() > 1 && !remaining.get(1).pos.equals(firstPos)) secondPos = remaining.get(1).pos;

        boolean stages = TeslaMapsConfig.get().waterBoardColorStages;
        long now = com.teslamaps.utils.ServerTickTimer.now();
        for (LeverTime lt : remaining) {
            long ticks = Math.round(lt.time * 20);
            if (waterStartTick >= 0) ticks = waterStartTick + ticks - now;
            String text;
            if (ticks <= 0) {
                text = "\u00A7a\u00A7lCLICK!";
            } else {
                double sec = ticks / 20.0;
                String color = !stages ? "\u00A7e" : sec < 2 ? "\u00A7c" : sec < 6 ? "\u00A7e" : "\u00A7a";
                text = color + String.format(java.util.Locale.ROOT, "%.1fs", sec);
            }
            labels.add(new Label(Vec3.atCenterOf(lt.pos).add(0, lt.index * 0.5 + 1.5, 0), text));
        }
    }

    public static void render(PoseStack matrices, Vec3 cameraPos) {
        if (!TeslaMapsConfig.get().solveWaterBoard || solution == null || firstPos == null) return;

        int colorFirst = TeslaMapsConfig.parseColor(TeslaMapsConfig.get().colorWaterFirst);
        int colorSecond = TeslaMapsConfig.parseColor(TeslaMapsConfig.get().colorWaterSecond);

        Vec3 firstCenter = Vec3.atCenterOf(firstPos);
        ESPRenderer.drawBoxOutline(matrices, new AABB(firstPos), colorFirst, 3f, cameraPos);
        if (secondPos != null) {
            ESPRenderer.drawBoxOutline(matrices, new AABB(secondPos), colorSecond, 2f, cameraPos);
        }

        if (TeslaMapsConfig.get().waterBoardTracers) {
            ESPRenderer.drawTracerFromCamera(matrices, firstCenter, colorFirst, cameraPos);
            if (secondPos != null) {
                ESPRenderer.drawLine(matrices, firstCenter, Vec3.atCenterOf(secondPos), colorSecond, 2f, cameraPos);
            }
        }

        for (Label l : labels) {
            ESPRenderer.drawText(matrices, l.text, l.pos, 1.5f, cameraPos);
        }
    }

    public static void reset() {
        variant = -1;
        subvariant = null;
        solution = null;
        waterStartTick = -1;
        labels.clear();
        firstPos = secondPos = null;
        inWaterBoard = false;
        currentRoom = null;
        cornerX = 0;
        cornerZ = 0;
        rotation = -1;
        variantAttempts = 0;
    }

    private record LeverTime(String name, BlockPos pos, double time, int index) {}

    private record Label(Vec3 pos, String text) {}
}
