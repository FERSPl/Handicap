package com.handicap.client.mixin;

import com.handicap.client.ClientEffects;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.PostChain;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class PostEffectFallbackMixin {
	@Unique
	private static boolean handicap$processed;

	@Inject(method = "render", at = @At("HEAD"))
	private void handicap$frameStart(float partialTick, long nanoTime, boolean renderLevel, CallbackInfo ci) {
		handicap$processed = false;
	}

	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/PostChain;process(F)V"))
	private void handicap$vanillaProcessed(float partialTick, long nanoTime, boolean renderLevel, CallbackInfo ci) {
		handicap$processed = true;
	}

	@Inject(method = "render", at = @At(value = "INVOKE",
		target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;bindWrite(Z)V", ordinal = 0))
	private void handicap$fallback(float partialTick, long nanoTime, boolean renderLevel, CallbackInfo ci) {
		if (handicap$processed || !ClientEffects.filterActive()) {
			return;
		}
		PostChain chain = ((GameRenderer) (Object) this).currentEffect();
		if (chain == null) {
			return;
		}
		RenderSystem.disableBlend();
		RenderSystem.disableDepthTest();
		RenderSystem.resetTextureMatrix();
		chain.process(partialTick);
		handicap$processed = true;
	}
}
