package com.teslamaps.mixin;

import com.teslamaps.config.TeslaMapsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Ported from ADM's Hide Own Arrows Nearby
@Mixin(EntityRenderDispatcher.class)
public class OwnArrowsMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void teslamaps$hideOwnArrows(E entity, Frustum frustum, double x, double y, double z, float pt, CallbackInfoReturnable<Boolean> cir) {
        if (!(entity instanceof AbstractArrow arrow)) return;
        TeslaMapsConfig c = TeslaMapsConfig.get();
        if (!c.noArrows || !c.noArrowsOwnNearby || ((AbstractArrowInvoker) arrow).teslamaps$isInGround()) return;
        var me = Minecraft.getInstance().player;
        if (me != null && arrow.getOwner() == me && arrow.distanceToSqr(me) < 25.0) cir.setReturnValue(false);
    }
}
