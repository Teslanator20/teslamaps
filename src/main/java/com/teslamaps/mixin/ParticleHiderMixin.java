package com.teslamaps.mixin;

import com.teslamaps.features.ParticleHider;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleEngine.class)
public class ParticleHiderMixin {
    @Inject(method = "createParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)Lnet/minecraft/client/particle/Particle;", at = @At("HEAD"), cancellable = true)
    private void teslamaps$particleHider(ParticleOptions options, double x, double y, double z, double vx, double vy, double vz, CallbackInfoReturnable<?> cir) {
        // firework sparks: vanilla calls setTrail on the result, a null here crashes the game
        if (options.getType() == net.minecraft.core.particles.ParticleTypes.FIREWORK) return;
        if (com.teslamaps.features.M4MapMode.focus() || ParticleHider.hide(options, x, y, z) || com.teslamaps.slayer.SlayerHiders.hideParticle(options, x, y, z)) cir.setReturnValue(null);
    }
}
