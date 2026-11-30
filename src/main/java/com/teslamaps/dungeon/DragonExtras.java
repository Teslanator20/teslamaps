package com.teslamaps.dungeon;

// Ported from NoammAddons' WitherDragons.kt (highlight glow)
import com.teslamaps.config.TeslaMapsConfig;
import com.teslamaps.features.LegitMode;
import com.teslamaps.registry.Feature;
import com.teslamaps.render.EntityGlow;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;

public final class DragonExtras {

    private DragonExtras() {}

    private static TeslaMapsConfig cfg() { return TeslaMapsConfig.get(); }

    public static void register() {
        Feature.of("DragonGlow").legit().when(() -> cfg().dragonGlow).tick(DragonExtras::tickGlow);
    }

    private static boolean p5() {
        Minecraft mc = Minecraft.getInstance();
        DungeonFloor f = DungeonManager.getCurrentFloor();
        return mc.player != null && f != null && f.getLevel() == 7 && DungeonManager.isInDungeon() && mc.player.getY() <= 45;
    }

    private static final Entity[] glowCache = new Entity[WitherDragons.Dragon.values().length];

    private static void tickGlow() {
        if (LegitMode.blocksCheats() || !p5()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        for (WitherDragons.Dragon dragon : WitherDragons.Dragon.values()) {
            if (dragon.state != WitherDragons.State.ALIVE || dragon.entityUUID == null) continue;
            DragonCheck.HealthEntry entry = DragonCheck.dragonHealthMap.get(dragon.entityUUID);
            Entity e = entry != null ? entry.dragon() : null;
            if (e == null) {
                Entity cached = glowCache[dragon.ordinal()];
                if (cached != null && cached.isAlive() && dragon.entityUUID.equals(cached.getUUID())) e = cached;
                else if (mc.level.getGameTime() % 10 == 0) {
                    for (EnderDragon d : mc.level.getEntitiesOfClass(EnderDragon.class, mc.player.getBoundingBox().inflate(200))) {
                        if (dragon.entityUUID.equals(d.getUUID())) { e = d; break; }
                    }
                    glowCache[dragon.ordinal()] = e;
                }
            }
            if (e != null && e.isAlive()) EntityGlow.mark(e, dragon.colorArgb & 0xFFFFFF);
        }
    }
}
