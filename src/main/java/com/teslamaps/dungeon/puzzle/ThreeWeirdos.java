package com.teslamaps.dungeon.puzzle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.teslamaps.TeslaMaps;
import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.dungeon.DungeonManager;
import com.teslamaps.render.ESPRenderer;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class ThreeWeirdos {

    private static final Pattern PATTERN = Pattern.compile(
        "^\\[NPC] (\\w+): (?:" +
        "The reward is not in my chest|" +
        "The reward isn't in any of our chests|" +
        "My chest doesn't have the reward\\. We are all telling the truth|" +
        "My chest has the reward and I'm telling the truth|" +
        "At least one of them is lying, and the reward is not in .+'s chest|" +
        "Both of them are telling the truth\\. Also, .+ has the reward in their chest" +
        ")[.!]?$"
    );

    private static final Pattern NPC_LINE = Pattern.compile("^\\[NPC] (\\w+): ");

    private static BlockPos correctChestPos = null;
    private static AABB correctChestBox = null;
    private static String targetNpcName = null;
    private static boolean disabled = false;
    private static boolean roomDone = false;
    private static long lastSearchTime = 0;
    private static final java.util.Set<BlockPos> clickedChests = new java.util.HashSet<>();
    private static final java.util.Set<String> npcNames = new java.util.LinkedHashSet<>();
    private static final java.util.Map<String, AABB> npcBoxes = new java.util.HashMap<>();

    private static Object lastLevel;

    public static void tick() {
        Object level = Minecraft.getInstance().level;
        if (level != lastLevel) {
            lastLevel = level;
            reset();
        }
        if (!DungeonManager.isInDungeon()) {
            reset();
            return;
        }
        if (!TeslaMapsConfig.get().solveThreeWeirdos || disabled) {
            return;
        }
        roomDone = false;
        for (com.teslamaps.map.DungeonRoom r : DungeonManager.getGrid().getAllRooms()) {
            if (!"Three Weirdos".equalsIgnoreCase(r.getName())) continue;
            var st = r.getCheckmarkState();
            roomDone = st == com.teslamaps.map.CheckmarkState.WHITE || st == com.teslamaps.map.CheckmarkState.GREEN;
        }
        if (roomDone) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            reset();
            return;
        }

        if (targetNpcName != null && correctChestPos == null) {
            long now = System.currentTimeMillis();
            if (now - lastSearchTime > 500) {
                lastSearchTime = now;
                findNpcAndChest(targetNpcName);
            }
        }

        if (correctChestPos != null) {
            correctChestBox = new AABB(correctChestPos);
        }

        if (!npcNames.isEmpty()) {
            npcBoxes.clear();
            for (var entity : mc.level.entitiesForRendering()) {
                String name = cleanName(entity);
                if (name == null || !npcNames.contains(name) || npcBoxes.containsKey(name)) continue;
                npcBoxes.put(name, new AABB(entity.getX() - 0.4, entity.getY(), entity.getZ() - 0.4,
                        entity.getX() + 0.4, entity.getY() + 2.0, entity.getZ() + 0.4));
            }
        }
    }

    public static void render(PoseStack matrices, Vec3 cameraPos) {
        TeslaMapsConfig c = TeslaMapsConfig.get();
        if (!c.solveThreeWeirdos || roomDone || disabled) return;

        try {
            int correct = TeslaMapsConfig.parseColor(c.colorWeirdosCorrect);
            int wrong = TeslaMapsConfig.parseColor(c.colorWeirdosWrong);
            for (var e : npcBoxes.entrySet()) {
                boolean isTarget = e.getKey().equals(targetNpcName);
                int color = targetNpcName == null ? 0xFFFFFFFF : (isTarget ? correct : wrong) | 0xFF000000;
                PuzzleDraw.box(matrices, e.getValue(), color, c.weirdosStyle, 3.0f, cameraPos, true);
            }

            for (BlockPos pos : clickedChests) {
                AABB box = new AABB(pos);
                ESPRenderer.drawFilledBox(matrices, box, 0xB0000000, cameraPos);
                ESPRenderer.drawBoxOutline(matrices, box, 0xFF000000, 5.0f, cameraPos);
            }

            if (correctChestBox != null && !disabled && !clickedChests.contains(correctChestPos)) {
                PuzzleDraw.box(matrices, correctChestBox, correct, c.weirdosStyle, 5.0f, cameraPos, true);
                ESPRenderer.drawTracerFromCamera(matrices, correctChestBox.getCenter(), correct | 0xFF000000, cameraPos);
            }
        } catch (Exception e) {
            TeslaMaps.LOGGER.error("[ThreeWeirdos] Error rendering solution", e);
        }
    }

    public static void onChatMessage(String message) {
        if (!DungeonManager.isInDungeon() || !TeslaMapsConfig.get().solveThreeWeirdos || disabled) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        String stripped = ChatFormatting.stripFormatting(message);
        if (stripped == null) return;
        stripped = stripped.replaceAll("[-]", "").trim();

        if ((stripped.startsWith("PUZZLE SOLVED!") || stripped.startsWith("PUZZLE FAIL!")) && stripped.contains(" fooled by ")) {
            disabled = true;
            return;
        }

        Matcher speaker = NPC_LINE.matcher(stripped);
        com.teslamaps.map.DungeonRoom cur = DungeonManager.getCurrentRoom();
        if (speaker.find() && cur != null && "Three Weirdos".equals(cur.getName())) npcNames.add(speaker.group(1));

        Matcher matcher = PATTERN.matcher(stripped);
        if (!matcher.matches()) {
            return;
        }

        String npcName = matcher.group(1);
        TeslaMaps.debug("[ThreeWeirdos] Pattern matched! Message: {}", stripped);

        TeslaMaps.debug("[ThreeWeirdos] NPC='{}', message='{}'", npcName, stripped);

        if (targetNpcName == null && TeslaMapsConfig.get().weirdosSolvedSound) {
            mc.player.playSound(com.teslamaps.utils.SoundOptions.resolve(TeslaMapsConfig.get().weirdosSound), 2.0f, 1.0f);
        }
        targetNpcName = npcName;
        TeslaMaps.debug("[ThreeWeirdos] Pattern matched! NPC '{}' has the correct chest", targetNpcName);
        findNpcAndChest(targetNpcName);
    }

    private static void findNpcAndChest(String npcName) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        net.minecraft.world.entity.Entity targetNpc = null;
        for (var entity : mc.level.entitiesForRendering()) {
            if (npcName.equals(cleanName(entity))) {
                targetNpc = entity;
                if (entity instanceof ArmorStand) break;
            }
        }

        if (targetNpc == null) {
            if (!warnedMissing) {
                warnedMissing = true;
                StringBuilder near = new StringBuilder();
                for (var e : mc.level.entitiesForRendering()) {
                    if (e.distanceToSqr(mc.player) > 400) continue;
                    near.append(e.getType().toShortString()).append("='")
                            .append(e.getName().getString().replace("§", "&")).append("' ");
                }
                TeslaMaps.LOGGER.warn("[ThreeWeirdos] NPC '{}' not found, nearby: {}", npcName, near);
            }
            return;
        }

        BlockPos npcBlockPos = BlockPos.containing(targetNpc.getX(), targetNpc.getY(), targetNpc.getZ());

        TeslaMaps.debug("[ThreeWeirdos] Found NPC '{}' at entity pos ({}, {}, {}), block pos {}",
            npcName, targetNpc.getX(), targetNpc.getY(), targetNpc.getZ(), npcBlockPos);

        BlockPos closestChest = null;
        double closestDist = Double.MAX_VALUE;

        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int dy = -3; dy <= 1; dy++) {
                    BlockPos checkPos = npcBlockPos.offset(dx, dy, dz);
                    if (mc.level.getBlockState(checkPos).getBlock() == Blocks.CHEST) {
                        double dist = (dx*dx + dz*dz) * 10 + Math.abs(dy);
                        TeslaMaps.debug("[ThreeWeirdos] Found chest at {} distance {}", checkPos, dist);
                        if (dist < closestDist) {
                            closestDist = dist;
                            closestChest = checkPos;
                        }
                    }
                }
            }
        }

        if (closestChest != null) {
            correctChestPos = closestChest;
            StringBuilder others = new StringBuilder();
            for (var e : mc.level.entitiesForRendering()) {
                String n = cleanName(e);
                if (n != null && npcNames.contains(n)) others.append(n).append('@').append(e.blockPosition().toShortString()).append(' ');
            }
            TeslaMaps.LOGGER.info("[ThreeWeirdos] {} at {} ({}), chest {}, npcs: {}", npcName, npcBlockPos,
                    targetNpc.getType().toShortString(), correctChestPos.toShortString(), others);

            targetNpc.setCustomName(Component.literal(npcName).withStyle(ChatFormatting.GREEN));
            targetNpc.setCustomNameVisible(true);
        } else {
            TeslaMaps.LOGGER.warn("[ThreeWeirdos] No chest found near NPC '{}'", npcName);
        }
    }

    /** true = swallow the click: a chest next to a lying weirdo once the right one is known (sneak overrides). */
    public static boolean blockClick(BlockPos pos) {
        TeslaMapsConfig c = TeslaMapsConfig.get();
        if (!c.solveThreeWeirdos || !c.weirdosBlockWrongClicks || com.teslamaps.features.LegitMode.blocksCheats()) return false;
        if (!c.section("Puzzles & Terminals")) return false;
        if (correctChestPos == null || targetNpcName == null || disabled) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.player.isCrouching()) return false;
        if (!DungeonManager.isInDungeon() || DungeonManager.isInBossArea()) return false;
        com.teslamaps.map.DungeonRoom room = DungeonManager.getCurrentRoom();
        if (room == null || !"Three Weirdos".equals(room.getName())) return false;
        if (pos.equals(correctChestPos)) return false;
        if (mc.level.getBlockState(pos).getBlock() != Blocks.CHEST) return false;
        for (var e : npcBoxes.entrySet()) {
            if (e.getKey().equals(targetNpcName)) continue;
            Vec3 center = e.getValue().getCenter();
            double dx = pos.getX() + 0.5 - center.x, dz = pos.getZ() + 0.5 - center.z;
            if (dx * dx + dz * dz <= 2.25 && Math.abs(pos.getY() - e.getValue().minY) <= 2) return true;
        }
        return false;
    }

    public static void onChestClick(BlockPos pos) {
        if (targetNpcName == null && correctChestPos == null) return;
        clickedChests.add(pos.immutable());
        if (correctChestPos != null) {
            disabled = true;
            TeslaMaps.debug("[ThreeWeirdos] Chest clicked, solver disabled");
        }
    }

    private static boolean warnedMissing = false;

    private static String cleanName(net.minecraft.world.entity.Entity e) {
        String n = ChatFormatting.stripFormatting(e.getName().getString());
        if (n == null) return null;
        n = n.replaceAll("[\uE000-\uF8FF]", "").trim();
        return n.isEmpty() ? null : n;
    }

    public static void reset() {
        warnedMissing = false;
        correctChestPos = null;
        correctChestBox = null;
        targetNpcName = null;
        disabled = false;
        lastSearchTime = 0;
        clickedChests.clear();
        npcNames.clear();
        npcBoxes.clear();
    }
}
