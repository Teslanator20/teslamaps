package com.teslamaps.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.SDLEventHandler;
import com.teslamaps.features.StreamProof;
import org.lwjgl.sdl.SDL_Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Window.handleEvent does not check the window id: drop the overlay window's events
@Mixin(SDLEventHandler.class)
public class StreamProofEventMixin {
    @WrapOperation(method = "pollEvents", at = @At(value = "INVOKE",
            target = "Lorg/lwjgl/sdl/SDLEvents;SDL_PollEvent(Lorg/lwjgl/sdl/SDL_Event;)Z"))
    private boolean teslamaps$skipOverlayEvents(SDL_Event e, Operation<Boolean> original) {
        while (original.call(e)) {
            if (!StreamProof.ownsEvent(e)) return true;
        }
        return false;
    }
}
