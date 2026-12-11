package com.teslamaps.mixin;

import com.teslamaps.dungeon.BloodCamp;
import com.teslamaps.dungeon.WitherDragons;
import com.teslamaps.features.ErrorManager;
import com.teslamaps.features.PingMeter;
import com.teslamaps.features.CustomTitles;
import com.teslamaps.features.ThornStunTimer;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundHurtAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.network.protocol.ping.ClientboundPongResponsePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// every feature call is caught here: a throw inside a packet handler disconnects
@Mixin(ClientPacketListener.class)
public class ClientPlayNetworkHandlerMixin {

    // The termsim's fake menu shares container id 0 with the real inventory, so
    // server slot updates are routed to the real inventory and kept out of the sim.
    @Inject(method = "handleContainerSetSlot", at = @At("HEAD"), cancellable = true)
    private void teslamaps$guardTermSimSlots(ClientboundContainerSetSlotPacket packet, CallbackInfo ci) {
        try {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (!(mc.gui.screen() instanceof com.teslamaps.dungeon.termsim.TermSimGUI sim)) return;
            int slot = packet.getSlot();
            if (slot < 0 || slot >= sim.size) return;
            mc.execute(() -> {
                if (mc.player != null) mc.player.inventoryMenu.setItem(slot, packet.getStateId(), packet.getItem());
            });
            ci.cancel();
        } catch (Throwable t) {
            ErrorManager.caught("packet.termSimSlots", t);
        }
    }

    @Inject(method = "handleContainerSetSlot", at = @At("TAIL"))
    private void onSlotUpdate(ClientboundContainerSetSlotPacket packet, CallbackInfo ci) {
        try {
            com.teslamaps.utils.ContainerState.onSetSlot(packet);
            com.teslamaps.features.MelodyMessage.onSlotUpdate(packet.getSlot(), packet.getItem());
        } catch (Throwable t) {
            ErrorManager.caught("packet.setSlot", t);
        }
    }

    @Inject(method = "handleOpenScreen", at = @At("TAIL"))
    private void teslamaps$onOpenScreen(net.minecraft.network.protocol.game.ClientboundOpenScreenPacket packet, CallbackInfo ci) {
        try {
            com.teslamaps.utils.ContainerState.onOpen(packet);
        } catch (Throwable t) {
            ErrorManager.caught("packet.openScreen", t);
        }
    }

    @Inject(method = "handleContainerContent", at = @At("TAIL"))
    private void teslamaps$onContainerContent(net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket packet, CallbackInfo ci) {
        try {
            com.teslamaps.utils.ContainerState.onContent(packet);
        } catch (Throwable t) {
            ErrorManager.caught("packet.containerContent", t);
        }
    }

    @Inject(method = "handleContainerClose", at = @At("TAIL"))
    private void teslamaps$onContainerClose(net.minecraft.network.protocol.game.ClientboundContainerClosePacket packet, CallbackInfo ci) {
        try {
            com.teslamaps.utils.ContainerState.onClose();
        } catch (Throwable t) {
            ErrorManager.caught("packet.containerClose", t);
        }
    }

    @Inject(method = "handlePongResponse", at = @At("HEAD"))
    private void onPongResponse(ClientboundPongResponsePacket packet, CallbackInfo ci) {
        try {
            PingMeter.onPong(packet.time());
        } catch (Throwable t) {
            ErrorManager.caught("packet.pong", t);
        }
    }

    @Inject(method = "handleSetTime", at = @At("HEAD"))
    private void onSetTime(net.minecraft.network.protocol.game.ClientboundSetTimePacket packet, CallbackInfo ci) {
        try {
            com.teslamaps.features.PerformanceHud.onTimePacket();
            com.teslamaps.utils.ServerTicks.onTimePacket(packet.gameTime());
        } catch (Throwable t) {
            ErrorManager.caught("packet.setTime", t);
        }
    }

    @Inject(method = "handleParticleEvent", at = @At("HEAD"))
    private void onParticle(ClientboundLevelParticlesPacket packet, CallbackInfo ci) {
        try {
            WitherDragons.onParticlePacket(packet);
            com.teslamaps.safari.SafariTracker.onParticlePacket(packet);
            com.teslamaps.safari.SparklingFocus.onParticlePacket(packet);
            com.teslamaps.features.HotspotRadar.onParticlePacket(packet);
            com.teslamaps.features.SecretTrackerLocator.onParticle(packet);
            com.teslamaps.features.HotspotWatcher.onParticlePacket(packet);
            com.teslamaps.features.foraging.FloorDrops.onParticle(packet);
            com.teslamaps.features.GlowingMushrooms.onParticle(packet);
            com.teslamaps.features.EventTracker.onParticle(packet);
            com.teslamaps.features.mobvisuals.MobVisuals.onParticle(packet);
            com.teslamaps.features.mining.TreasureChestHelper.onParticle(packet);
            com.teslamaps.features.garden.PestGuess.onParticle(packet);
            com.teslamaps.features.mining.WishingCompassSolver.onParticle(packet);
            com.teslamaps.features.mining.PrecisionMiningHighlight.onParticle(packet);
            com.teslamaps.features.theend.EnderNodeFinder.onParticle(packet);
            com.teslamaps.features.GeyserBox.onParticle(packet);
            com.teslamaps.features.diana.DianaBurrows.onParticle(packet);
            com.teslamaps.features.crimson.DojoHelper.onParticle(packet);
            com.teslamaps.features.HoppityEggLocator.onParticle(packet);
            com.teslamaps.features.rift.WiltedBerberisHelper.onParticle(packet);
            com.teslamaps.features.ArachneTimers.onParticle(packet);
            com.teslamaps.features.GyroWandRange.onParticle(packet);
        } catch (Throwable t) {
            ErrorManager.caught("packet.particle", t);
        }
    }

    @Inject(method = "handleDamageEvent", at = @At("TAIL"))
    private void teslamaps$onDamageEvent(net.minecraft.network.protocol.game.ClientboundDamageEventPacket packet, CallbackInfo ci) {
        try {
            com.teslamaps.features.rift.BacteHelper.onDamage(packet);
        } catch (Throwable t) {
            ErrorManager.caught("packet.damageEvent", t);
        }
    }

    @org.spongepowered.asm.mixin.injection.ModifyArg(method = "tryAddParticle", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;addParticle(Lnet/minecraft/core/particles/ParticleOptions;ZZDDDDDD)V"))
    private net.minecraft.core.particles.ParticleOptions teslamaps$colorParticleFix(net.minecraft.core.particles.ParticleOptions opt,
            @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) ClientboundLevelParticlesPacket packet) {
        try {
            return com.teslamaps.features.ColorParticleFix.fix(opt, packet);
        } catch (Throwable t) {
            ErrorManager.caught("packet.colorParticleFix", t);
            return opt;
        }
    }

    @Inject(method = "handleParticleEvent", at = @At("HEAD"), cancellable = true)
    private void onParticleHide(ClientboundLevelParticlesPacket packet, CallbackInfo ci) {
        try {
            if (net.minecraft.client.Minecraft.getInstance().isSameThread()
                    && (com.teslamaps.features.SoulweaverHider.hideParticle(packet)
                        || com.teslamaps.features.Deployables.hideParticle(packet)
                        || com.teslamaps.features.SadanFeatures.hideParticle()
                        || com.teslamaps.features.HideWitherKing.hideParticle(packet)
                        || com.teslamaps.features.DungeonCleanEnd.hideParticle()
                        || com.teslamaps.features.MageBeam.onParticle(packet)
                        || com.teslamaps.features.ParticleHiders.hideParticle(packet)
                        || com.teslamaps.features.AbilityRadius.hideParticle(packet)
                        || com.teslamaps.features.foraging.ThrowingAxeParticles.hideParticle(packet)
                        || com.teslamaps.features.garden.PestGuess.hideParticle(packet)
                        || com.teslamaps.slayer.InfernoHelper.hideParticle()
                        || com.teslamaps.slayer.SlayerSpawnHiders.hideParticle(packet)
                        || com.teslamaps.features.fishing.FishingTweaks.hideParticle(packet)
                        || com.teslamaps.features.fishing.Wormholes.onParticle(packet)
                        || com.teslamaps.features.fishing.HotspotCircles.onParticle(packet)
                        || com.teslamaps.features.GeyserBox.hideParticle(packet)
                        || com.teslamaps.features.rift.MotesOrbHighlight.onParticle(packet)
                        || com.teslamaps.features.rift.LivingMetalHelper.hideParticle(packet)
                        || com.teslamaps.features.FireFreezeVisual.hideParticle(packet)
                        || com.teslamaps.features.crimson.AshfangHider.hideParticle())) ci.cancel();
        } catch (Throwable t) {
            ErrorManager.caught("packet.particleHide", t);
        }
    }

    @Inject(method = "handleInitializeBorder", at = @At("HEAD"))
    private void teslamaps$onInitBorder(net.minecraft.network.protocol.game.ClientboundInitializeBorderPacket packet, CallbackInfo ci) {
        try {
            if (net.minecraft.client.Minecraft.getInstance().isSameThread()) {
                com.teslamaps.features.ShadowAssassinAlert.onBorder(packet.getWarningTime());
            }
        } catch (Throwable t) {
            ErrorManager.caught("packet.initBorder", t);
        }
    }

    @Inject(method = "handleTabListCustomisation", at = @At("TAIL"))
    private void onTabList(ClientboundTabListPacket packet, CallbackInfo ci) {
        try {
            WitherDragons.onTabFooter(packet.footer().getString());
            com.teslamaps.dungeon.DungeonInfoHud.onTabFooter(packet.footer().getString());
        } catch (Throwable t) {
            ErrorManager.caught("packet.tabList", t);
        }
    }

    @Inject(method = "handleMoveEntity", at = @At("HEAD"))
    private void onMoveEntity(ClientboundMoveEntityPacket packet, CallbackInfo ci) {
        try {
            BloodCamp.onMoveEntityPacket(packet);
        } catch (Throwable t) {
            ErrorManager.caught("packet.moveEntity", t);
        }
    }

    @Inject(method = "handleMovePlayer", at = @At("HEAD"))
    private void onMovePlayer(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
        try {
            com.teslamaps.dungeon.puzzle.TPMazeSolver.onPositionPacket(
                packet.change().position(), packet.change().yRot(), packet.change().xRot());
            com.teslamaps.dungeon.DungeonWaypoints.onTeleport(packet.change().position());
            com.teslamaps.features.mining.MineshaftWaypoints.onPositionPacket(packet);
        } catch (Throwable t) {
            ErrorManager.caught("packet.movePlayer", t);
        }
    }

    @Inject(method = "handleSetEquipment", at = @At("HEAD"))
    private void onSetEquipment(ClientboundSetEquipmentPacket packet, CallbackInfo ci) {
        try {
            BloodCamp.onSetEquipmentPacket(packet);
            com.teslamaps.features.DeadMobHider.onSetEquipment(packet);
            com.teslamaps.debug.DeathProbe.onSetEquipment(packet);
            if (net.minecraft.client.Minecraft.getInstance().isSameThread()) com.teslamaps.features.KingRelics.onSetEquipment(packet);
            if (com.teslamaps.config.TeslaMapsConfig.get().witherDragons) com.teslamaps.dungeon.WitherDragons.onSetEquipment(packet);
        } catch (Throwable t) {
            ErrorManager.caught("packet.setEquipment", t);
        }
    }

    @Inject(method = "handleAddEntity", at = @At("HEAD"), cancellable = true)
    private void onAddEntity(net.minecraft.network.protocol.game.ClientboundAddEntityPacket packet, CallbackInfo ci) {
        try {
            // dropping the spawn outright, so the entity is never created or ticked
            if (com.teslamaps.features.PacketHiders.shouldCancelSpawn(packet.getType())
                    || com.teslamaps.features.HideWitherKing.shouldCancelSpawn(packet)) {
                ci.cancel();
                return;
            }
            if (com.teslamaps.config.TeslaMapsConfig.get().witherDragons) com.teslamaps.dungeon.WitherDragons.onAddEntity(packet);
            com.teslamaps.features.DragonRecolor.onAddEntity(packet);
        } catch (Throwable t) {
            ErrorManager.caught("packet.addEntity", t);
        }
    }

    @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method = "handleSetEntityData", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/protocol/game/ClientboundSetEntityDataPacket;packedItems()Ljava/util/List;"))
    private java.util.List<net.minecraft.network.syncher.SynchedEntityData.DataValue<?>> teslamaps$doubleSneakFix(
            java.util.List<net.minecraft.network.syncher.SynchedEntityData.DataValue<?>> values,
            @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket packet) {
        try {
            return com.teslamaps.features.CameraTweaks.filterEntityData(values, packet);
        } catch (Throwable t) {
            ErrorManager.caught("packet.doubleSneakFix", t);
            return values;
        }
    }

    @Inject(method = "handleSetEntityData", at = @At("HEAD"))
    private void onSetEntityData(net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket packet, CallbackInfo ci) {
        try {
            if (com.teslamaps.config.TeslaMapsConfig.get().witherDragons) com.teslamaps.dungeon.WitherDragons.onSetEntityData(packet);
            com.teslamaps.features.DeadMobHider.onSetEntityData(packet);
            com.teslamaps.debug.DeathProbe.onSetEntityData(packet);
        } catch (Throwable t) {
            ErrorManager.caught("packet.setEntityData", t);
        }
    }

    @Inject(method = "handleRemoveEntities", at = @At("HEAD"))
    private void onRemoveEntities(ClientboundRemoveEntitiesPacket packet, CallbackInfo ci) {
        try {
            if (net.minecraft.client.Minecraft.getInstance().isSameThread()) {
                for (int id : packet.entityIds()) com.teslamaps.features.SecretItemPickup.onPacketItem(id, true);
            }
            BloodCamp.onRemoveEntitiesPacket(packet);
            for (int id : packet.entityIds()) com.teslamaps.features.SecretClickHighlight.onItemGone(id);
            com.teslamaps.features.DeadMobHider.onRemoveEntities(packet);
            com.teslamaps.debug.DeathProbe.onRemoveEntities(packet);
        } catch (Throwable t) {
            ErrorManager.caught("packet.removeEntities", t);
        }
    }

    @Inject(method = "handleTakeItemEntity", at = @At("HEAD"))
    private void onTakeItemEntityHead(ClientboundTakeItemEntityPacket packet, CallbackInfo ci) {
        try {
            if (net.minecraft.client.Minecraft.getInstance().isSameThread()) {
                com.teslamaps.features.SecretItemPickup.onPacketItem(packet.getItemId(), false);
            }
        } catch (Throwable t) {
            ErrorManager.caught("packet.takeItemHead", t);
        }
    }

    @Inject(method = "handleSoundEvent", at = @At("HEAD"), cancellable = true)
    private void onSoundEventSecrets(net.minecraft.network.protocol.game.ClientboundSoundPacket packet, CallbackInfo ci) {
        try {
            if (net.minecraft.client.Minecraft.getInstance().isSameThread()) {
                if (com.teslamaps.features.kuudra.KuudraSounds.onSoundPacket(packet)) { ci.cancel(); return; }
                com.teslamaps.features.SecretWaypoints.onSound(packet);
                com.teslamaps.features.mining.TreasureChestHelper.onSound(packet);
                com.teslamaps.features.GaiaConstructHits.onSound(packet);
                com.teslamaps.features.FireFreezeVisual.onSound(packet);
                if (com.teslamaps.features.HoppityHelpers.onSoundPacket(packet)) { ci.cancel(); return; }
                if (com.teslamaps.features.SecretSounds.onSoundPacket(packet)
                        | com.teslamaps.features.SecretChime.onSoundPacket(packet)) ci.cancel();
            }
        } catch (Throwable t) {
            ErrorManager.caught("packet.soundSecrets", t);
        }
    }

    @Inject(method = "handleTakeItemEntity", at = @At("TAIL"))
    private void onTakeItemEntity(ClientboundTakeItemEntityPacket packet, CallbackInfo ci) {
        try {
            com.teslamaps.features.SecretItemPickup.onTakeItem(packet.getItemId());
            com.teslamaps.features.SecretClickHighlight.onItemGone(packet.getItemId());
        } catch (Throwable t) {
            ErrorManager.caught("packet.takeItem", t);
        }
    }

    @Inject(method = "handleHurtAnimation", at = @At("HEAD"))
    private void onHurtAnimation(ClientboundHurtAnimationPacket packet, CallbackInfo ci) {
        try {
            ThornStunTimer.onHurtAnimation(packet.id());
            com.teslamaps.features.M4Highlight.onHurtAnimation(packet.id());
        } catch (Throwable t) {
            ErrorManager.caught("packet.hurtAnimation", t);
        }
    }

    @Inject(method = "handleEntityEvent", at = @At("HEAD"))
    private void onEntityEvent(net.minecraft.network.protocol.game.ClientboundEntityEventPacket packet, CallbackInfo ci) {
        try {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.level == null) return;
            if (mc.isSameThread()) com.teslamaps.features.OverkillCounter.onEntityEvent(packet.getEntity(mc.level), packet.getEventId());
            net.minecraft.world.entity.Entity target = packet.getEntity(mc.level);
            if (target != null) com.teslamaps.features.DeadMobHider.onEntityEvent(target.getId(), packet.getEventId());
            if (target != null && mc.isSameThread()) com.teslamaps.dungeon.MimicDetector.onEntityEvent(target, packet.getEventId());
            if (target != null && mc.isSameThread()) com.teslamaps.features.SadanFeatures.onEntityEvent(target, packet.getEventId());
            com.teslamaps.debug.DeathProbe.onEntityEvent(packet, packet.getEventId());
        } catch (Throwable t) {
            ErrorManager.caught("packet.entityEvent", t);
        }
    }

    @Inject(method = "setTitleText", at = @At("HEAD"), cancellable = true)
    private void onSetTitle(ClientboundSetTitleTextPacket packet, CallbackInfo ci) {
        try {
            com.teslamaps.features.kuudra.KuudraPearls.onTitle(packet.text());
            if (CustomTitles.shouldHideDefaultTitle()) { ci.cancel(); return; }
            if (!net.minecraft.client.Minecraft.getInstance().isSameThread()) return;
            if (com.teslamaps.features.FarmingRngTitles.hideTitle(packet.text().getString())
                    || com.teslamaps.features.kuudra.KuudraMisc.hideTitle(packet.text().getString())) { ci.cancel(); return; }
            if (com.teslamaps.features.kuudra.KuudraSupplyProgress.onText(packet.text().getString())) { ci.cancel(); return; }
            if (com.teslamaps.slayer.BlazeSlayerHelper.onTitle(packet.text().getString())) { ci.cancel(); return; }
            if (com.teslamaps.features.TerminalTitles.onTitle(packet.text().getString(), false)) { ci.cancel(); return; }
            if (com.teslamaps.features.TimerTriggers.onTitle(packet.text().getString())) ci.cancel();
        } catch (Throwable t) {
            ErrorManager.caught("packet.title", t);
        }
    }

    @Inject(method = "setSubtitleText", at = @At("HEAD"), cancellable = true)
    private void onSetSubtitle(ClientboundSetSubtitleTextPacket packet, CallbackInfo ci) {
        try {
            com.teslamaps.features.kuudra.KuudraPearls.onTitle(packet.text());
            if (CustomTitles.shouldHideDefaultTitle()) { ci.cancel(); return; }
            if (net.minecraft.client.Minecraft.getInstance().isSameThread()
                    && (com.teslamaps.features.FarmingRngTitles.hideSubtitle(packet.text().getString())
                        || com.teslamaps.features.kuudra.KuudraMisc.hideTitle(packet.text().getString())
                        || com.teslamaps.features.kuudra.KuudraSupplyProgress.onText(packet.text().getString())
                        || com.teslamaps.features.TerminalTitles.onTitle(packet.text().getString(), true)
                        || com.teslamaps.features.F7Titles.onSubtitle(packet.text().getString()))) ci.cancel();
        } catch (Throwable t) {
            ErrorManager.caught("packet.subtitle", t);
        }
    }

    @Inject(method = "setTitlesAnimation", at = @At("HEAD"), cancellable = true)
    private void onSetTitlesAnimation(ClientboundSetTitlesAnimationPacket packet, CallbackInfo ci) {
        try {
            if (CustomTitles.shouldHideDefaultTitle()) { ci.cancel(); return; }
            if (net.minecraft.client.Minecraft.getInstance().isSameThread()) CustomTitles.serverTimes = true;
        } catch (Throwable t) {
            ErrorManager.caught("packet.titlesAnimation", t);
        }
    }

    @Inject(method = "setTitlesAnimation", at = @At("RETURN"))
    private void teslamaps$titlesAnimationDone(ClientboundSetTitlesAnimationPacket packet, CallbackInfo ci) {
        CustomTitles.serverTimes = false;
    }

    @Inject(method = "handleBlockEvent", at = @At("TAIL"))
    private void teslamaps$onBlockEvent(net.minecraft.network.protocol.game.ClientboundBlockEventPacket packet, CallbackInfo ci) {
        try {
            com.teslamaps.dungeon.puzzle.PuzzleTimers.onBlockEvent(packet.getPos(), packet.getBlock());
        } catch (Throwable t) {
            ErrorManager.caught("packet.blockEvent", t);
        }
    }
}
