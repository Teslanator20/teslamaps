package com.teslamaps.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.teslamaps.features.StreamProof;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class StreamProofGameRendererMixin {
    @Shadow @Final private FeatureRenderDispatcher featureRenderDispatcher;

    @Inject(method = "mainRenderTarget", at = @At("HEAD"), cancellable = true)
    private void teslamaps$redirectTarget(CallbackInfoReturnable<RenderTarget> cir) {
        RenderTarget t = StreamProof.redirect();
        if (t != null) cir.setReturnValue(t);
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/render/GuiRenderer;render()V"))
    private void teslamaps$overlayGuiPass(GuiRenderer renderer, Operation<Void> original) {
        original.call(renderer);
        StreamProof.guiPass(featureRenderDispatcher);
    }
}
