package com.teslamaps.adm.misc.mixin;

import com.teslamaps.adm.misc.Witherborn;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.EntityTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// TAIL injects only run on the main thread (the netty pass bails out at ensureRunningOnSameThread)
@Mixin(ClientPacketListener.class)
public abstract class AdmPacketListenerMixin {
    @Inject(method = "handleAddEntity", at = @At("TAIL"))
    private void teslamaps$admWitherSpawn(ClientboundAddEntityPacket packet, CallbackInfo ci) {
        if (packet.getType() == EntityTypes.WITHER) Witherborn.onSpawn(packet.getId(), packet.getX(), packet.getY(), packet.getZ());
    }
}
