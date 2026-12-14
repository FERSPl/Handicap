package com.handicap.mixin;

import com.handicap.HandicapManager;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerDeathMixin {
	@Inject(method = "die", at = @At("TAIL"))
	private void handicap$death(DamageSource source, CallbackInfo ci) {
		HandicapManager.onDeath((ServerPlayer) (Object) this);
	}
}
