package com.teslamaps.dungeon;

import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.map.DungeonRoom;
import com.teslamaps.registry.Feature;
import com.teslamaps.utils.StringUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

// Times each room with more than one secret from the first found secret (1/x) to x/x, or to the
// room's own checkpoints (Rails is done at 8/9, Mines gets a split at 7, 8, 9 and 10). A locked chest
// counts as a found secret. Chat line per checkpoint + personal best per "Room n/x".
public class RoomSecretTimer {

    // rooms that are never fully done, or worth splits on the way
    private static final Map<String, int[]> CHECKPOINTS = Map.of(
            "Rails", new int[]{8},
            "Mines", new int[]{7, 8, 9, 10},
            "Spider", new int[]{7},
            "Altar", new int[]{3, 5},
            "Well", new int[]{6},
            "Waterfall", new int[]{5});

    private static class Run {
        long start = -1;            // ms of the 1/x secret, -1 = not started
        boolean untimed;            // secrets were already found when we first saw the room
        int nextCheckpoint;         // index into the room's checkpoints
        final Set<BlockPos> locked = new HashSet<>();
        int lockedNoPos;            // locked chests without a block under the crosshair
    }

    private static final Map<String, Run> runs = new HashMap<>(); // room name -> run
    private static long lastLockedAt;

    private static TeslaMapsConfig cfg() { return TeslaMapsConfig.get(); }

    public static void register() {
        // always runs, only the chat line can be turned off
        Feature.of("RoomSecretTimer")
                .tickAlways(RoomSecretTimer::tick)
                .serverChat(RoomSecretTimer::onChat)
                .config("Score & Splits", b -> b.toggle("Room Secret Times in Chat", () -> cfg().roomSecretTimerChat, v -> cfg().roomSecretTimerChat = v)
                        .desc("Time from the first to the last secret of every room with 2+ secrets, with personal bests. "
                                + "Locked chests count as found. Rails stops at 8/9, Spider 7/9, Well 6/7, Waterfall 5/8, "
                                + "Altar splits at 3/6 and 5/6, Mines at 7-10/10."));
    }

    private static int[] checkpoints(DungeonRoom room) {
        int[] c = CHECKPOINTS.get(room.getName());
        return c != null ? c : new int[]{room.getSecrets()};
    }

    private static void tick() {
        if (!DungeonManager.isInDungeon()) {
            if (!runs.isEmpty()) runs.clear();
            return;
        }
        DungeonRoom room = DungeonManager.isInBossArea() ? null : DungeonManager.getCurrentRoom();
        if (room == null || room.getName() == null || room.getSecrets() <= 1) return;

        Run run = runs.computeIfAbsent(room.getName(), k -> new Run());
        if (run.untimed) return;
        int[] cps = checkpoints(room);
        if (run.nextCheckpoint >= cps.length) return;
        if (room.getFoundSecrets() < 0) return; // no action bar value for this room yet

        int found = Math.min(room.getSecrets(), room.getFoundSecrets() + run.locked.size() + run.lockedNoPos);
        long now = System.currentTimeMillis();
        if (run.start < 0) {
            if (found == 0) return;
            if (found > 1) { // someone else already did part of it: no fair time
                run.untimed = true;
                return;
            }
            run.start = now;
        }
        while (run.nextCheckpoint < cps.length && found >= cps[run.nextCheckpoint]) {
            report(room, cps[run.nextCheckpoint], now - run.start);
            run.nextCheckpoint++;
        }
    }

    private static void onChat(String raw) {
        if (!DungeonManager.isInDungeon() || !"That chest is locked!".equals(StringUtil.stripTrim(raw))) return;
        DungeonRoom room = DungeonManager.getCurrentRoom();
        if (room == null || room.getName() == null) return;
        Run run = runs.computeIfAbsent(room.getName(), k -> new Run());
        HitResult hit = Minecraft.getInstance().hitResult;
        if (hit instanceof BlockHitResult bhr && hit.getType() == HitResult.Type.BLOCK) {
            run.locked.add(bhr.getBlockPos()); // same chest clicked again counts once
        } else if (System.currentTimeMillis() - lastLockedAt > 2000) {
            run.lockedNoPos++;
        }
        lastLockedAt = System.currentTimeMillis();
    }

    private static void report(DungeonRoom room, int checkpoint, long ms) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        String key = room.getName() + " " + checkpoint + "/" + room.getSecrets();
        TeslaMapsConfig c = cfg();
        Long pb = c.roomSecretPbs.get(key);
        String suffix;
        if (com.teslamaps.adm.SimBridge.inSim()) {
            suffix = "";
        } else if (pb == null || ms < pb) {
            suffix = pb == null ? " §d§l(PB)" : " §d§l(PB) §7old: §f" + seconds(pb);
            c.roomSecretPbs.put(key, ms);
            TeslaMapsConfig.save();
        } else {
            suffix = " §7(PB §f" + seconds(pb) + "§7)";
        }
        if (!c.roomSecretTimerChat) return;
        mc.player.sendSystemMessage(Component.literal("§a[TeslaMaps] §f" + room.getName() + " §7" + checkpoint + "/"
                + room.getSecrets() + " in §f" + seconds(ms) + suffix));
    }

    private static String seconds(long ms) {
        return String.format(java.util.Locale.ROOT, "%.1fs", ms / 1000.0);
    }
}
