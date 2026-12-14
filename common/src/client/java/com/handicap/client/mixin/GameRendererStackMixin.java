package com.handicap.client.mixin;

import com.handicap.client.StackedEffects;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.server.packs.resources.ResourceProvider;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererStackMixin {
	@Unique
	private static boolean handicap$processed;

	@Inject(method = "render", at = @At("HEAD"))
	private void handicap$frameStart(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
		handicap$processed = false;
	}

	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/PostChain;process(F)V", shift = At.Shift.AFTER))
	private void handicap$vanillaProcessed(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
		handicap$processed = true;
	}

	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;bindWrite(Z)V", ordinal = 0))
	private void handicap$stack(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
		if (handicap$processed) {
			StackedEffects.process(deltaTracker.getGameTimeDeltaTicks());
		}
	}

	@Inject(method = "reloadShaders", at = @At("TAIL"))
	private void handicap$reload(ResourceProvider provider, CallbackInfo ci) {
		StackedEffects.reset();
	}
}
