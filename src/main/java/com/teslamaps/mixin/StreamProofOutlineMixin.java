package com.teslamaps.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.teslamaps.features.StreamProof;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// glow outlines are composited into the stream proof layer instead of the game image
@Mixin(LevelRenderer.class)
public class StreamProofOutlineMixin {
    @WrapOperation(method = "blitEntityOutline", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;getColorTextureView()Lcom/mojang/renderpearl/api/textures/GpuTextureView;"))
    private GpuTextureView teslamaps$outlineToOverlay(RenderTarget target, Operation<GpuTextureView> original) {
        if (StreamProof.live()) return StreamProof.target().getColorTextureView();
        return original.call(target);
    }
}
