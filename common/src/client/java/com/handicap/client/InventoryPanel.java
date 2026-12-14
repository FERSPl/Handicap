package com.handicap.client;

import com.handicap.Handicap;
import com.handicap.HandicapConfig;
import com.handicap.HandicapMod;

import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

public final class InventoryPanel {
	private static final int GAP = 4;
	private static final int PADDING = 4;
	private static final int CARD_PAD = 4;
	private static final int RADIUS = 4;
	private static final int LINE = 11;
	private static final int DOT = 7;
	private static final int GEAR = 7;
	private static final String SETTINGS = "Settings";
	private static final String[] GEAR_SHAPE = {
		"..#.#..",
		".#####.",
		"##...##",
		".#...#.",
		"##...##",
		".#####.",
		"..#.#.."
	};
	private static final int BUTTON_HEIGHT = 14;
	private static final int MIN_WIDTH = 96;

	private static final Identifier LOGO = HandicapMod.id("textures/gui/logo.png");
	static final int LOGO_SIZE = 9;
	static final int LOGO_GAP = 3;

	private static final int BACKGROUND = 0xE00C0C0E;
	static final int HUD_BACKGROUND = 0xB80C0C0E;
	static final int CARD = 0x16FFFFFF;
	private static final int ACCENT = 0xFF923F42;
	static final int TITLE = 0xFF923F42;
	static final int TEXT = 0xFFF2F0F3;
	static final int MUTED = 0xFF8C8890;
	private static final int TIME = 0xFF923F42;
	private static final int ROW_HOVER = 0x14FFFFFF;
	private static final int BUTTON = 0x99923F42;
	private static final int BUTTON_HOVER = 0xFFA8494D;

	private static final int[] COLORS = {
		0xFFFF5C5C, 0xFF5CFFAD, 0xFFFF5CFF, 0xFFADFF5C, 0xFF8484FF, 0xFFFFAD5C,
		0xFF5CFFFF, 0xFFFF5CAD, 0xFF5CFF5C, 0xFFB266FF, 0xFFFFFF5C, 0xFF5CADFF,
		0xFFEF6C34, 0xFF34EFC9, 0xFFF146BD, 0xFF59EF34, 0xFF9D76F6, 0xFFEFC934,
		0xFF34B7EF, 0xFFF35879, 0xFF34EF6C, 0xFFD358F3, 0xFFB7EF34, 0xFF6C89F5,
		0xFFFC9C92, 0xFF92FCD2, 0xFFFC92F2, 0xFFBCFC92, 0xFF9C92FC, 0xFFFCD292,
		0xFF92F2FC, 0xFFFC92BC, 0xFF92FC9C, 0xFFD292FC, 0xFFF2FC92, 0xFF92BCFC
	};

	private static boolean shown;
	private static int panelX;
	private static int panelY;
	private static int panelW;
	private static int panelH;
	private static int scroll;
	private static int maxScroll;
	private static boolean buttonShown;
	private static int buttonX;
	private static int buttonY;
	private static int buttonW;
	private static int gearX;
	private static int gearY;
	private static int gearLeft;

	private InventoryPanel() {
	}

	public static boolean supports(Screen screen) {
		return screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen;
	}

	public static void render(GuiGraphicsExtractor g, int left, int top, int imageWidth, int mouseX, int mouseY) {
		shown = false;
		buttonShown = false;
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null) {
			return;
		}
		Font font = mc.font;
		boolean hidden = ClientState.has(Handicap.ANOSOGNOSIA);

		List<Handicap> owned = new ArrayList<>();
		for (Handicap d : Handicap.values()) {
			if (ClientState.has(d)) {
				owned.add(d);
			}
		}

		String title = "Handicaps (" + owned.size() + ")";
		Component timer = timerLine();
		Component stacking = Component.literal("Stacking: ").append(
			Component.literal(ClientState.stacking()
				? "On (" + (ClientState.maxHandicaps == 0 ? "∞" : ClientState.maxHandicaps) + ")"
				: "Off").withColor(TIME & 0xFFFFFF));
		boolean canNext = canNext(player);
		if (!ClientEffects.serverHasMod()) {
			timer = Component.literal("Not on this server");
			stacking = Component.literal("Handicaps are off here");
		}

		int contentW = Math.max(LOGO_SIZE + LOGO_GAP + font.width(title) + 8 + font.width(SETTINGS) + 3 + GEAR, Math.max(font.width(timer), font.width(stacking)));
		for (Handicap d : owned) {
			contentW = Math.max(contentW, font.width(hide(d.displayName(), hidden && d != Handicap.ANOSOGNOSIA)) + nameIndent());
		}
		if (owned.isEmpty()) {
			contentW = Math.max(contentW, font.width("None"));
		}
		int desired = Math.max(MIN_WIDTH, contentW + (PADDING + CARD_PAD) * 2 + 10);
		boolean recipeBookOpen = left > (g.guiWidth() - imageWidth) / 2 + 2;
		if (recipeBookOpen) {
			return;
		}
		int w = Math.min(desired, left - GAP - 2);
		if (w < 60) {
			return;
		}
		int x = left - GAP - w;
		int inset = PADDING + CARD_PAD;
		int header = LINE + 2;
		int footer = 4 + LINE * 2 + (canNext ? BUTTON_HEIGHT + 4 : 0);
		int chrome = PADDING * 2 + header + CARD_PAD * 2 - 2 + footer;
		int rows = Math.max(1, owned.size());
		int maxH = g.guiHeight() - 8;
		int h = Math.min(chrome + rows * LINE, maxH);
		int visible = Math.max(1, (h - chrome) / LINE);
		maxScroll = Math.max(0, rows - visible);
		scroll = Math.max(0, Math.min(scroll, maxScroll));
		int y = Math.max(4, Math.min(top, g.guiHeight() - 4 - h));
		int nameMax = w - inset * 2 - nameIndent() - (maxScroll > 0 ? 4 : 0);

		shown = true;
		panelX = x;
		panelY = y;
		panelW = w;
		panelH = h;

		roundedFill(g, x, y, w, h, RADIUS, BACKGROUND);

		int textX = x + inset;
		logo(g, textX, y + PADDING + 1);
		g.text(font, title, textX + LOGO_SIZE + LOGO_GAP, y + PADDING + 2, TITLE, false);
		gearX = x + w - inset - GEAR;
		gearY = y + PADDING + 2;
		int labelX = gearX - 3 - font.width(SETTINGS);
		boolean label = labelX >= textX + LOGO_SIZE + LOGO_GAP + font.width(title) + 6;
		gearLeft = label ? labelX : gearX;
		boolean gearHover = inside(mouseX, mouseY, gearLeft - 2, gearY - 2, gearX - gearLeft + GEAR + 4, GEAR + 4);
		gear(g, gearX, gearY, gearHover ? ACCENT : MUTED);
		if (label) {
			g.text(font, SETTINGS, labelX, gearY, gearHover ? ACCENT : MUTED, false);
		}
		if (gearHover && !label) {
			g.setTooltipForNextFrame(font, Component.literal("Settings"), mouseX, mouseY);
		}

		int cardX = x + PADDING;
		int cardY = y + PADDING + header;
		int cardW = w - PADDING * 2;
		int cardH = visible * LINE + CARD_PAD * 2 - 2;
		roundedFill(g, cardX, cardY, cardW, cardH, RADIUS, CARD);

		int listTop = cardY + CARD_PAD;
		if (owned.isEmpty()) {
			g.text(font, "None", textX, listTop, MUTED, false);
		} else {
			for (int i = scroll; i < owned.size() && i < scroll + visible; i++) {
				Handicap d = owned.get(i);
				int rowY = listTop + (i - scroll) * LINE;
				boolean hover = mouseX >= cardX && mouseX < cardX + cardW && mouseY >= rowY - 1 && mouseY < rowY + LINE - 1;
				if (hover) {
					roundedFill(g, cardX + 2, rowY - 2, cardW - 4, LINE + 1, 2, ROW_HOVER);
					tooltip(g, font, d, hidden, mouseX, mouseY);
				}
				entry(g, font, hide(fit(font, d.displayName(), nameMax), hidden && d != Handicap.ANOSOGNOSIA), textX, rowY, color(d));
			}
			if (maxScroll > 0) {
				int trackH = visible * LINE - 2;
				int thumbH = Math.max(6, trackH * visible / rows);
				int thumbY = listTop + (trackH - thumbH) * scroll / maxScroll;
				int barX = cardX + cardW - 5;
				roundedFill(g, barX, listTop, 2, trackH, 1, 0x20FFFFFF);
				roundedFill(g, barX, thumbY, 2, thumbH, 1, ACCENT);
			}
		}

		int textY = cardY + cardH + 4;
		g.text(font, timer, textX, textY, MUTED, false);
		textY += LINE;
		g.text(font, stacking, textX, textY, MUTED, false);
		if (mouseX >= x && mouseX < x + w && mouseY >= textY - 1 && mouseY < textY + LINE - 1) {
			g.setTooltipForNextFrame(font, font.split(Component.literal(!ClientEffects.serverHasMod()
				? "The server doesn't have the Handicap mod, so no handicaps can be given here."
				: ClientState.stacking()
				? "Stacking is on: handicaps add up."
				: "Stacking is off: a new handicap replaces the previous one."), 180), mouseX, mouseY);
		}
		textY += LINE;

		if (canNext) {
			buttonShown = true;
			buttonX = x + PADDING;
			buttonY = textY + 2;
			buttonW = w - PADDING * 2;
			boolean hover = mouseX >= buttonX && mouseX < buttonX + buttonW && mouseY >= buttonY && mouseY < buttonY + BUTTON_HEIGHT;
			roundedFill(g, buttonX, buttonY, buttonW, BUTTON_HEIGHT, RADIUS, hover ? BUTTON_HOVER : BUTTON);
			g.centeredText(font, "Next handicap", buttonX + buttonW / 2, buttonY + 3, TEXT);
		}

	}

	private static void gear(GuiGraphicsExtractor g, int x, int y, int color) {
		for (int row = 0; row < GEAR_SHAPE.length; row++) {
			for (int col = 0; col < GEAR; col++) {
				if (GEAR_SHAPE[row].charAt(col) == '#') {
					g.fill(x + col, y + row, x + col + 1, y + row + 1, color);
				}
			}
		}
	}

	static void roundedFill(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int color) {
		int r = Math.min(radius, Math.min(w, h) / 2);
		for (int i = 0; i < r; i++) {
			double dy = r - i - 0.5;
			int inset = r - (int) Math.round(Math.sqrt(r * r - dy * dy));
			g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
			g.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
		}
		g.fill(x, y + r, x + w, y + h - r, color);
	}

	static void logo(GuiGraphicsExtractor g, int x, int y) {
		g.blit(GuiPipeline.TEXTURED, LOGO, x, y, 0, 0, LOGO_SIZE, LOGO_SIZE, 32, 32, 32, 32);
	}

	static int nameIndent() {
		return HandicapConfig.coloredNames() ? 0 : DOT;
	}

	static void entry(GuiGraphicsExtractor g, Font font, Component name, int x, int y, int color) {
		entry(g, font, name, x, y, color, false);
	}

	static void entry(GuiGraphicsExtractor g, Font font, Component name, int x, int y, int color, boolean shadow) {
		if (HandicapConfig.coloredNames()) {
			g.text(font, name, x, y, color, shadow);
		} else {
			dot(g, x, y, color);
			g.text(font, name, x + DOT, y, TEXT, shadow);
		}
	}

	static void dot(GuiGraphicsExtractor g, int x, int y, int color) {
		g.fill(x + 1, y + 2, x + 3, y + 6, color);
		g.fill(x, y + 3, x + 4, y + 5, color);
	}

	public static boolean click(double mouseX, double mouseY, int button) {
		if (!shown || !inside(mouseX, mouseY, panelX, panelY, panelW, panelH)) {
			return false;
		}
		if (inside(mouseX, mouseY, gearLeft - 2, gearY - 2, gearX - gearLeft + GEAR + 4, GEAR + 4)) {
			clickSound();
			Minecraft mc = Minecraft.getInstance();
			mc.gui.setScreen(new HandicapSettingsScreen(mc.gui.screen()));
			return true;
		}
		if (button == InputConstants.MOUSE_BUTTON_LEFT && buttonShown && inside(mouseX, mouseY, buttonX, buttonY, buttonW, BUTTON_HEIGHT)) {
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null) {
				clickSound();
				mc.player.connection.sendCommand("handicap next " + mc.player.getGameProfile().name());
			}
		}
		return true;
	}

	public static boolean scroll(double mouseX, double mouseY, double amount) {
		if (!shown || maxScroll == 0 || !inside(mouseX, mouseY, panelX, panelY, panelW, panelH)) {
			return false;
		}
		scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.signum(amount)));
		return true;
	}

	private static void clickSound() {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
	}

	private static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private static Component fit(Font font, Component text, int maxWidth) {
		if (font.width(text) <= maxWidth) {
			return text;
		}
		return Component.literal(font.plainSubstrByWidth(text.getString(), maxWidth - font.width("…")) + "…");
	}

	static MutableComponent hide(Component text, boolean hidden) {
		return hidden ? text.copy().withStyle(ChatFormatting.OBFUSCATED) : text.copy();
	}

	static int color(Handicap d) {
		return COLORS[d.ordinal() % COLORS.length];
	}

	private static void tooltip(GuiGraphicsExtractor g, Font font, Handicap d, boolean hidden, int mouseX, int mouseY) {
		if (!ClientState.showDescriptions()) {
			return;
		}
		List<FormattedCharSequence> lines = new ArrayList<>();
		lines.add(hide(d.displayName(), hidden && d != Handicap.ANOSOGNOSIA).withColor(color(d) & 0xFFFFFF).getVisualOrderText());
		lines.addAll(font.split(hide(d.description(), hidden && d != Handicap.ANOSOGNOSIA).withStyle(ChatFormatting.GRAY), 180));
		g.setTooltipForNextFrame(font, lines, mouseX, mouseY);
	}

	static Component timerLine() {
		int ticks = ClientState.timer;
		if (ticks < 0) {
			return Component.literal("Timer off");
		}
		int seconds = (ticks + 19) / 20;
		String time = seconds >= 3600
			? String.format("%d:%02d:%02d", seconds / 3600, (seconds % 3600) / 60, seconds % 60)
			: String.format("%d:%02d", seconds / 60, seconds % 60);
		return Component.literal("Next in ").append(Component.literal(time).withColor(TIME & 0xFFFFFF));
	}

	static boolean canNext(LocalPlayer player) {
		return Minecraft.getInstance().hasSingleplayerServer() || ClientState.permissionPlayer()
			|| player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
	}
}
