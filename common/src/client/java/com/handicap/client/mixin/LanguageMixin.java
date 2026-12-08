package com.handicap.client.mixin;

import com.handicap.client.HandicapLanguage;

import net.minecraft.locale.Language;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Language.class)
public abstract class LanguageMixin {
	@ModifyVariable(method = "inject", at = @At("HEAD"), argsOnly = true)
	private static Language handicap$wrap(Language language) {
		return HandicapLanguage.wrap(language);
	}
}
