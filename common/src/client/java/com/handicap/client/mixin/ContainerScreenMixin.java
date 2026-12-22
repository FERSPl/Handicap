package com.handicap.client.mixin;

import com.handicap.client.InventoryPanel;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class ContainerScreenMixin extends Screen {
	protected ContainerScreenMixin(Component title) {
		super(title);
	}

	@Shadow
	protected int leftPos;

	@Shadow
	protected int topPos;

	@Shadow
	@Final
	protected int imageWidth;

	@Inject(method = "extractContents", at = @At("TAIL"))
	private void handicap$panel(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (InventoryPanel.supports((Screen) (Object) this)) {
			InventoryPanel.render(graphics, leftPos, topPos, imageWidth, graphics.mouseX(), graphics.mouseY());
		}
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void handicap$click(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		if (InventoryPanel.supports((Screen) (Object) this) && InventoryPanel.click(event.x(), event.y(), event.button())) {
			cir.setReturnValue(true);
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (InventoryPanel.supports((Screen) (Object) this) && InventoryPanel.scroll(mouseX, mouseY, scrollY)) {
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}
}
