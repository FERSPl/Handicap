package com.handicap.client;

import com.handicap.HandicapConfig;
import com.handicap.SettingsPayload;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;

public class HandicapSettingsScreen extends Screen {
	private static final int[] TIMER = {0, 60, 120, 300, 600, 900, 1200, 1800, 3600};
	private static final int[] MAX = {0, 1, 2, 3, 4, 5, 6, 8, 10, 15, 20};
	private static final int[] DURATION = {0, 60, 120, 300, 600, 900, 1800, 3600};
	private static final int VALUE = 0xF2A0A3;

	private final Screen parent;
	private Button position;
	private Button background;
	private Button list;
	private Button hud;
	private Button scale;
	private Button language;
	private static int tab;
	private String note = "";
	private int noteY;
	private Button sync;
	private Button stacking;
	private Button death;
	private Button timer;
	private Button max;
	private Button duration;
	private Button descriptions;
	private Button permission;
	private boolean inWorld;
	private boolean editRules;
	private int left;

	public HandicapSettingsScreen(Screen parent) {
		super(Component.literal("Handicap Settings"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		left = this.width / 2 - 155;
		boolean inWorld = this.minecraft.player != null;
		boolean editRules = inWorld && InventoryPanel.canNext(this.minecraft.player);
		boolean admin = !inWorld || this.minecraft.hasSingleplayerServer()
			|| this.minecraft.player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
		boolean modOnServer = ClientEffects.serverHasMod();
		if (!modOnServer) {
			editRules = false;
			admin = false;
		}
		String locked = !inWorld ? "Join a world to change this."
			: !modOnServer ? "The server doesn't have the Handicap mod." : "You need operator permission to change this.";
		this.inWorld = inWorld;
		this.editRules = editRules;
		position = background = list = hud = scale = language = null;
		sync = stacking = death = timer = max = duration = permission = descriptions = null;
		int y = Math.max(32, this.height / 2 - 70);
		String[] tabs = {"Display", "Game rules", "Server"};
		for (int i = 0; i < tabs.length; i++) {
			int index = i;
			Button tabButton = addRenderableWidget(Button.builder(Component.literal(tabs[i]), b -> {
				tab = index;
				rebuildWidgets();
			}).bounds(left + i * 105, y, 100, 20).build());
			tabButton.active = tab != i;
		}
		y += 32;
		if (tab == 0) {
			position = addRenderableWidget(Button.builder(Component.empty(), b -> {
				HandicapConfig.cycleHudPosition(1);
				HandicapConfig.save();
			}).bounds(left, y, 150, 20).tooltip(tip("Where the handicap list is shown on your screen.")).build());
			background = addRenderableWidget(Button.builder(Component.empty(), b -> {
				HandicapConfig.setHudBackground(!HandicapConfig.hudBackground());
				HandicapConfig.save();
			}).bounds(left + 160, y, 150, 20).tooltip(tip("Show a dark background behind the on-screen handicap list.")).build());
			y += 24;
			list = addRenderableWidget(Button.builder(Component.empty(), b -> {
				HandicapConfig.setColoredNames(!HandicapConfig.coloredNames());
				HandicapConfig.save();
			}).bounds(left, y, 150, 20).tooltip(tip("Show handicap names in color, or with a colored dot.")).build());
			hud = addRenderableWidget(Button.builder(Component.empty(), b -> {
				HandicapConfig.setHudShown(!HandicapConfig.hudShown());
				HandicapConfig.save();
			}).bounds(left + 160, y, 150, 20).tooltip(tip("Show or hide the handicap list on your screen while playing.")).build());
			y += 24;
			scale = addRenderableWidget(Button.builder(Component.empty(), b -> {
				HandicapConfig.cycleHudScale(1);
				HandicapConfig.save();
			}).bounds(left, y, 150, 20).tooltip(tip("Size of the handicap list on your screen. Auto follows the Minecraft GUI scale.")).build());
			language = addRenderableWidget(Button.builder(Component.empty(), b -> {
				HandicapConfig.cycleLanguage(1);
				HandicapConfig.save();
				HandicapLanguage.apply();
			}).bounds(left + 160, y, 150, 20).tooltip(tip("Language of the handicap names and descriptions. Auto follows the Minecraft language.")).build());
			y += 24;
		} else if (tab == 1) {
			sync = rule(editRules, locked, left, y, "Everyone gets the same handicaps: when a player gets or loses one, all players do.",
				b -> send("sync", ClientState.sync() ? 0 : 1));
			stacking = rule(editRules, locked, left + 160, y, "On: handicaps add up. Off: a new handicap replaces the previous one.",
				b -> send("stacking", ClientState.stacking() ? 0 : 1));
			y += 22;
			timer = rule(editRules, locked, left, y, "How often everyone gets a new random handicap.",
				b -> send("timer", next(TIMER, ClientState.timer < 0 ? 0 : ClientState.interval)));
			max = rule(editRules, locked, left + 160, y, "The most handicaps a player can have. When a new one goes over it, the oldest is removed.",
				b -> send("max", next(MAX, ClientState.maxHandicaps)));
			y += 22;
			duration = rule(editRules, locked, left, y, "How long each handicap lasts before it wears off on its own.",
				b -> send("duration", next(DURATION, ClientState.duration)));
			death = rule(editRules, locked, left + 160, y, "On: players keep their handicaps when they die. Off: dying removes all of them.",
				b -> send("death", ClientState.keepOnDeath() ? 0 : 1));
			y += 22;
			Button disabled = addRenderableWidget(Button.builder(Component.literal("Disabled handicaps..."), b -> this.minecraft.gui.setScreen(new HandicapListScreen(this)))
				.bounds(left, y, 150, 20)
				.tooltip(tip(inWorld ? "Choose which handicaps can never be given in this world." : "Join a world to change this.")).build());
			disabled.active = inWorld;
			y += 24;
			if (!inWorld) {
				note = "Join a world to change the game rules.";
			} else if (!modOnServer) {
				note = "Install Handicap on the server to use the game rules.";
			} else if (!editRules) {
				note = "Only an operator can change the game rules.";
			} else {
				note = "These rules apply to everyone in this world.";
			}
		} else {
			permission = rule(admin, modOnServer ? "Only the host or an operator can change this." : locked, left, y,
				"Who can use /handicap and change the game rules: operators only, or every player. Saved in handicap.json.",
				b -> {
					if (inWorld) {
						send("permission", ClientState.permissionPlayer() ? 2 : 0);
					} else {
						HandicapConfig.setPermissionLevel(HandicapConfig.permissionLevel() == 0 ? 2 : 0);
						HandicapConfig.save();
					}
				});
			descriptions = rule(admin, modOnServer ? "Only the host or an operator can change this." : locked, left + 160, y,
				"Show what a handicap does when hovering it in the inventory. Saved in handicap.json.",
				b -> {
					if (inWorld) {
						send("descriptions", ClientState.showDescriptions() ? 0 : 1);
					} else {
						HandicapConfig.setShowDescriptions(!HandicapConfig.showDescriptions());
						HandicapConfig.save();
					}
				});
			y += 24;
			note = "Saved in handicap.json on the server.";
		}
		if (tab == 0) {
			note = "These settings only change what you see.";
		}
		noteY = y + 4;
		addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
			.bounds(this.width / 2 - 100, Math.min(this.height - 24, y + 24), 200, 20).build());
		refresh();
	}

	private Button rule(boolean edit, String locked, int x, int y, String help, Button.OnPress press) {
		Button.Builder builder = Button.builder(Component.empty(), press).bounds(x, y, 150, 20)
			.tooltip(tip(edit ? help : locked));
		Button button = addRenderableWidget(builder.build());
		button.active = edit;
		return button;
	}

	private void refresh() {
		String pos = HandicapConfig.hudPosition().replace('_', ' ');
		label(position, "Position", Character.toUpperCase(pos.charAt(0)) + pos.substring(1));
		label(background, "Background", HandicapConfig.hudBackground() ? "On" : "Off");
		label(hud, "HUD", HandicapConfig.hudShown() ? "Shown" : "Hidden");
		label(scale, "HUD scale", HandicapConfig.hudScale() == 0 ? "Auto" : String.valueOf(HandicapConfig.hudScale()));
		label(language, "Language", HandicapConfig.languageName());
		label(list, "List", HandicapConfig.coloredNames() ? "Colored text" : "Dots");
		label(sync, "Synchronization", ClientState.sync() ? "On" : "Off");
		label(stacking, "Stacking", ClientState.stacking() ? "On" : "Off");
		label(death, "Keep on death", ClientState.keepOnDeath() ? "On" : "Off");
		label(timer, "Timer", time(ClientState.timer < 0 ? 0 : ClientState.interval));
		if (max != null) {
			max.active = editRules && ClientState.stacking();
			if (editRules) {
				max.setTooltip(tip(ClientState.stacking()
					? "The most handicaps a player can have. When a new one goes over it, the oldest is removed."
					: "Only used when stacking is on: with stacking off, a player has one handicap at a time."));
			}
		}
		label(max, "Max", ClientState.maxHandicaps <= 0 ? "Off" : String.valueOf(ClientState.maxHandicaps));
		label(duration, "Duration", time(ClientState.duration));
		boolean player = inWorld ? ClientState.permissionPlayer() : HandicapConfig.permissionLevel() == 0;
		label(permission, "Permission", player ? "Player" : "Operator");
		boolean shown = inWorld ? ClientState.showDescriptions() : HandicapConfig.showDescriptions();
		label(descriptions, "Descriptions", shown ? "On" : "Off");
	}

	private static void label(Button button, String name, String value) {
		if (button == null) {
			return;
		}
		Component text = button.active ? Component.literal(value).withColor(VALUE) : Component.literal(value);
		button.setMessage(Component.literal(name + ": ").append(text));
	}

	@Override
	public void tick() {
		refresh();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.centeredText(this.font, this.title, this.width / 2, 12, 0xFFFFFFFF);
		graphics.centeredText(this.font, this.note, this.width / 2, noteY, 0xFFA0A0A0);
	}

	@Override
	public void onClose() {
		HandicapConfig.save();
		this.minecraft.gui.setScreen(parent);
	}

	private static Tooltip tip(String text) {
		return Tooltip.create(Component.literal(text));
	}

	public static void send(String key, int value) {
		if (ClientState.sender != null && ClientEffects.serverHasMod()) {
			ClientState.sender.accept(new SettingsPayload(key, value));
		}
	}

	private static int next(int[] steps, int current) {
		for (int step : steps) {
			if (step > current) {
				return step;
			}
		}
		return steps[0];
	}

	private static String time(int seconds) {
		if (seconds <= 0) {
			return "Off";
		}
		return seconds % 60 == 0 ? seconds / 60 + " min" : seconds + " s";
	}
}
