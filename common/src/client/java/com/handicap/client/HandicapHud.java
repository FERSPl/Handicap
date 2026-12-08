package com.handicap.client;

import com.handicap.Handicap;
import com.handicap.HandicapConfig;

import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;

public final class HandicapHud {
	private static final int SDL_SCANCODE_GRAVE = 53;

	private static final int PADDING = 4;
	private static final int CARD_PAD = 4;
	private static final int RADIUS = 4;
	private static final int MAX_LINES = 12;
	private static final float SCALE = 0.75f;
	private static final int LINE_HEIGHT = 10;
	private static final int EFFECT_ROW = 26;

	private static KeyMapping toggleKey;

	private HandicapHud() {
	}

	public static KeyMapping createKey(KeyMapping.Category category) {
		toggleKey = new KeyMapping(
			"key.handicap.toggle_list",
			InputConstants.Type.KEYBOARD,
			SDL_SCANCODE_GRAVE,
			category);
		return toggleKey;
	}

	public static void render(GuiGraphicsExtractor graphics) {
		Minecraft mc = Minecraft.getInstance();
		if (!HandicapConfig.hudShown() || mc.player == null || InventoryPanel.supports(mc.gui.screen())) {
			return;
		}
		if (ClientState.has(Handicap.ANOSOGNOSIA)) {
			return;
		}
		List<Handicap> owned = new ArrayList<>();
		for (Handicap d : Handicap.values()) {
			if (ClientState.has(d)) {
				owned.add(d);
			}
		}
		boolean timerOn = ClientState.timer >= 0;
		Font font = mc.font;
		float scale = scale(mc);
		int screenWidth = (int) (graphics.guiWidth() / scale);
		int screenHeight = (int) (graphics.guiHeight() / scale);
		int footer = timerOn ? LINE_HEIGHT + 4 : 0;
		int maxLines = Math.max(1, Math.min(MAX_LINES, (screenHeight - 24 - PADDING * 2 - LINE_HEIGHT - 2 - CARD_PAD * 2 - footer) / LINE_HEIGHT));
		int more = 0;
		if (owned.size() > maxLines) {
			more = owned.size() - (maxLines - 1);
			owned = new ArrayList<>(owned.subList(0, maxLines - 1));
		}

		boolean background = HandicapConfig.hudBackground();
		Component title = bold(Component.literal("Handicaps (" + (owned.size() + more) + ")"), !background);
		Component timer = bold(InventoryPanel.timerLine(), !background);
		int width = InventoryPanel.LOGO_SIZE + InventoryPanel.LOGO_GAP + font.width(title);
		for (Handicap d : owned) {
			width = Math.max(width, font.width(bold(d.displayName(), !background)) + InventoryPanel.nameIndent());
		}
		if (more > 0) {
			width = Math.max(width, font.width(bold(Component.literal("+" + more + " more"), !background)));
		}
		if (owned.isEmpty()) {
			width = Math.max(width, font.width(bold(Component.literal("None"), !background)));
		}
		if (timerOn) {
			width = Math.max(width, font.width(timer));
		}
		int lines = Math.max(1, owned.size() + (more > 0 ? 1 : 0));
		int inset = PADDING + CARD_PAD;
		int cardH = CARD_PAD * 2 + lines * LINE_HEIGHT - 1;
		int boxWidth = width + inset * 2;
		int boxHeight = PADDING * 2 + LINE_HEIGHT + 2 + cardH + footer;
		String position = HandicapConfig.hudPosition();
		boolean right = position.endsWith("right");
		int x = right ? screenWidth - boxWidth - 4 : 4;
		int y;
		if (position.startsWith("top")) {
			y = right ? (int) (effectIconsHeight(mc) / scale) + 4 : 4;
		} else if (position.startsWith("bottom")) {
			y = screenHeight - boxHeight - 4;
		} else {
			y = (screenHeight - boxHeight) / 2;
		}
		y = Math.max(4, y);

		graphics.pose().pushMatrix();
		graphics.pose().scale(scale, scale);
		if (background) {
			InventoryPanel.roundedFill(graphics, x, y, boxWidth, boxHeight, RADIUS, InventoryPanel.HUD_BACKGROUND);
		}
		int textX = x + inset;
		InventoryPanel.logo(graphics, textX, y + PADDING);
		graphics.text(font, title, textX + InventoryPanel.LOGO_SIZE + InventoryPanel.LOGO_GAP, y + PADDING + 1, InventoryPanel.TITLE, !background);
		int cardY = y + PADDING + LINE_HEIGHT + 2;
		if (background) {
			InventoryPanel.roundedFill(graphics, x + PADDING, cardY, boxWidth - PADDING * 2, cardH, RADIUS, InventoryPanel.CARD);
		}
		int textY = cardY + CARD_PAD;
		if (owned.isEmpty()) {
			graphics.text(font, bold(Component.literal("None"), !background), textX, textY, InventoryPanel.MUTED, !background);
		}
		for (Handicap d : owned) {
			InventoryPanel.entry(graphics, font, bold(d.displayName(), !background), textX, textY, InventoryPanel.color(d), !background);
			textY += LINE_HEIGHT;
		}
		if (more > 0) {
			graphics.text(font, bold(Component.literal("+" + more + " more"), !background), textX, textY, InventoryPanel.MUTED, !background);
		}
		if (timerOn) {
			graphics.text(font, timer, textX, cardY + cardH + 4, InventoryPanel.MUTED, !background);
		}
		graphics.pose().popMatrix();
	}

	private static Component bold(Component text, boolean on) {
		return on ? text.copy().withStyle(ChatFormatting.BOLD) : text;
	}

	private static float scale(Minecraft mc) {
		int chosen = HandicapConfig.hudScale();
		return chosen == 0 ? SCALE : chosen / (float) mc.getWindow().getGuiScale();
	}

	private static int effectIconsHeight(Minecraft mc) {
		boolean beneficial = false;
		boolean harmful = false;
		for (MobEffectInstance effect : mc.player.getActiveEffects()) {
			if (!effect.showIcon()) {
				continue;
			}
			if (effect.getEffect().value().isBeneficial()) {
				beneficial = true;
			} else {
				harmful = true;
			}
		}
		return harmful ? EFFECT_ROW * 2 : beneficial ? EFFECT_ROW : 0;
	}

	public static void tick() {
		if (ClientState.timer > 0 && !Minecraft.getInstance().isPaused()) {
			ClientState.timer--;
		}
		if (ClientState.takeOpenSettings()) {
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null) {
				mc.gui.setScreen(new HandicapSettingsScreen(null));
			}
		}
		if (toggleKey == null) {
			return;
		}
		while (toggleKey.consumeClick()) {
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null && mc.gui.screen() == null) {
				mc.gui.setScreen(new HandicapSettingsScreen(null));
			}
		}
	}
}
