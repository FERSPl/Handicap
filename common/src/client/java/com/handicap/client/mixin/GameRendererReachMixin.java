package com.handicap.client.mixin;

import com.handicap.HandicapRules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererReachMixin {
	@Shadow
	@Final
	Minecraft minecraft;

	@Inject(method = "pick", at = @At("TAIL"))
	private void handicap$shortAttackReach(float partialTick, CallbackInfo ci) {
		if (minecraft.player == null || minecraft.gameMode == null || !HandicapRules.isShort(minecraft.player)
			|| !(minecraft.hitResult instanceof EntityHitResult hit)) {
			return;
		}
		double reach = (minecraft.gameMode.hasFarPickRange() ? 6.0 : 3.0) - 0.75;
		Vec3 target = hit.getLocation();
		if (minecraft.player.getEyePosition(partialTick).distanceToSqr(target) > reach * reach) {
			Vec3 view = minecraft.player.getViewVector(partialTick);
			minecraft.hitResult = BlockHitResult.miss(target, Direction.getNearest(view.x, view.y, view.z), BlockPos.containing(target));
			minecraft.crosshairPickEntity = null;
		}
	}
}
