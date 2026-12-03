package com.teslamaps.mixin;

import com.mojang.renderpearl.backend.opengl.GlSurface;
import com.teslamaps.features.StreamProof;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GlSurface.class)
public class StreamProofPresentMixin {
    @Inject(method = "present", at = @At("HEAD"))
    private void teslamaps$overlayFrame(CallbackInfo ci) {
        try {
            StreamProof.frame();
        } catch (Throwable t) {
            com.teslamaps.TeslaMaps.LOGGER.error("[StreamProof] frame failed", t);
        }
    }

    @Inject(method = "present", at = @At("RETURN"))
    private void teslamaps$afterPresent(CallbackInfo ci) {
        StreamProof.afterPresent();
    }
}
