package com.handicap;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.DoubleArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

public final class HandicapCommands {
	private static final SuggestionProvider<CommandSourceStack> HANDICAP_SUGGESTIONS = SuggestionProviders.serverOnly((server, ctx, builder) -> {
		List<String> options = new ArrayList<>(List.of("all", "random"));
		for (Handicap d : Handicap.values()) {
			options.add(d.id);
		}
		return SuggestionContext.suggest(options, builder);
	});

	private static final SuggestionProvider<CommandSourceStack> TOGGLE_SUGGESTIONS = SuggestionProviders.serverOnly((server, ctx, builder) -> {
		List<String> options = new ArrayList<>(List.of("all"));
		for (Handicap d : Handicap.values()) {
			options.add(d.id);
		}
		return SuggestionContext.suggest(options, builder);
	});

	private static final SuggestionProvider<CommandSourceStack> MINUTES_SUGGESTIONS = SuggestionProviders.serverOnly((server, ctx, builder) -> {
		for (String value : new String[] {"1", "5", "10", "30"}) {
			builder.suggest(value, Component.literal("minutes"));
		}
		return builder.buildFuture();
	});

	private static final SuggestionProvider<CommandSourceStack> NO_SUGGESTIONS =
		SuggestionProviders.serverOnly((server, ctx, builder) -> builder.buildFuture());

	private HandicapCommands() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(build());
	}

	private static LiteralArgumentBuilder<CommandSourceStack> build() {
		return Commands.literal("handicap")
			.then(Commands.literal("give")
				.then(Commands.argument("targets", EntityArgument.players())
					.then(Commands.argument("handicap", StringArgument.word())
						.suggests(HANDICAP_SUGGESTIONS)
						.executes(guard(ctx -> modify(ctx, true))))))
			.then(Commands.literal("clear")
				.executes(guard(ctx -> removeAll(ctx, List.of(ctx.getSource().getPlayerOrException()))))
				.then(Commands.argument("targets", EntityArgument.players())
					.executes(guard(ctx -> removeAll(ctx, targets(ctx))))
					.then(Commands.argument("handicap", StringArgument.word())
						.suggests(HANDICAP_SUGGESTIONS)
						.executes(guard(ctx -> modify(ctx, false))))))
			.then(Commands.literal("list")
				.then(Commands.argument("targets", EntityArgument.players())
					.executes(guard(HandicapCommands::list))))
			.then(Commands.literal("next")
				.then(Commands.argument("targets", EntityArgument.players())
					.executes(guard(HandicapCommands::next))))
			.then(Commands.literal("settings")
				.executes(guard(HandicapCommands::settingsStatus))
				.then(Commands.literal("stacking")
					.executes(guard(HandicapCommands::stackingStatus))
					.then(Commands.literal("off")
						.executes(guard(ctx -> stackingSet(ctx, 1))))
					.then(Commands.literal("on")
						.executes(guard(ctx -> stackingSet(ctx, 0))))
					.then(Commands.argument("count", IntegerArgument.integer(2, Handicap.values().length))
						.executes(guard(ctx -> stackingSet(ctx, IntegerArgument.getInteger(ctx, "count")))))
					.then(Commands.argument("enabled", BooleanArgument.bool())
						.suggests(NO_SUGGESTIONS)
						.executes(guard(ctx -> stackingSet(ctx, BooleanArgument.getBool(ctx, "enabled") ? 0 : 1)))))
				.then(Commands.literal("disable")
					.then(Commands.argument("handicap", StringArgument.word())
						.suggests(TOGGLE_SUGGESTIONS)
						.executes(guard(ctx -> toggle(ctx, true)))))
				.then(Commands.literal("enable")
					.then(Commands.argument("handicap", StringArgument.word())
						.suggests(TOGGLE_SUGGESTIONS)
						.executes(guard(ctx -> toggle(ctx, false)))))
				.then(Commands.literal("disabled")
					.executes(guard(HandicapCommands::disabledList)))
				.then(Commands.literal("death")
					.executes(guard(HandicapCommands::deathStatus))
					.then(Commands.argument("keep", BooleanArgument.bool())
						.executes(guard(HandicapCommands::deathSet))))
				.then(Commands.literal("easy")
					.executes(guard(HandicapCommands::easyStatus))
					.then(Commands.argument("easy", BooleanArgument.bool())
						.executes(guard(HandicapCommands::easySet))))
				.then(Commands.literal("timer")
					.executes(guard(HandicapCommands::timerStatus))
					.then(Commands.literal("off")
						.executes(guard(HandicapCommands::timerOff)))
					.then(Commands.argument("minutes", DoubleArgument.doubleArg(0.1, 10000.0))
						.suggests(MINUTES_SUGGESTIONS)
						.executes(guard(HandicapCommands::timerSet))))
				.then(Commands.literal("duration")
					.executes(guard(HandicapCommands::durationStatus))
					.then(Commands.literal("off")
						.executes(guard(ctx -> durationSet(ctx, 0))))
					.then(Commands.argument("minutes", DoubleArgument.doubleArg(0.1, 10000.0))
						.suggests(MINUTES_SUGGESTIONS)
						.executes(guard(ctx -> durationSet(ctx,
							(int) Math.round(DoubleArgument.getDouble(ctx, "minutes") * 60.0)))))));
	}

	private static Command<CommandSourceStack> guard(Command<CommandSourceStack> command) {
		return ctx -> {
			if (!HandicapConfig.allows(ctx.getSource())) {
				throw new SimpleCommandExceptionType(Component.literal("You need operator permission to use this command.")).create();
			}
			return command.run(ctx);
		};
	}

	private static Collection<ServerPlayer> targets(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		Collection<ServerPlayer> found = EntityArgument.getPlayers(ctx, "targets");
		CommandSourceStack source = ctx.getSource();
		if (!Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS).test(source)) {
			ServerPlayer self = source.getPlayer();
			for (ServerPlayer p : found) {
				if (self == null || !p.getUUID().equals(self.getUUID())) {
					throw new SimpleCommandExceptionType(
						Component.literal("Without operator permission you can only target yourself (use your own name).")).create();
				}
			}
		}
		return found;
	}

	private static boolean ready(CommandContext<CommandSourceStack> ctx) {
		if (HandicapManager.state() == null) {
			ctx.getSource().sendFailure(Component.literal("The mod is not ready yet."));
			return false;
		}
		return true;
	}

	private static int modify(CommandContext<CommandSourceStack> ctx, boolean give) throws CommandSyntaxException {
		if (!ready(ctx)) {
			return 0;
		}
		Collection<ServerPlayer> targets = targets(ctx);
		String value = StringArgument.getString(ctx, "handicap").toLowerCase(Locale.ROOT);
		boolean all = value.equals("all");
		boolean random = value.equals("random");
		Handicap single = null;
		if (!all && !random) {
			single = Handicap.byId(value);
			if (single == null) {
				ctx.getSource().sendFailure(Component.literal("Unknown handicap: " + value));
				return 0;
			}
			if (give && HandicapManager.state().isDisabled(single)) {
				ctx.getSource().sendFailure(single.displayName().copy().append(" is disabled in this world."));
				return 0;
			}
		}

		int changed = 0;
		for (ServerPlayer p : targets) {
			if (all) {
				for (Handicap d : Handicap.values()) {
					boolean ok = give ? HandicapManager.give(p, d, false) : HandicapManager.remove(p, d, false);
					if (ok) {
						changed++;
					}
				}
				p.sendSystemMessage(Component.literal(give ? "You received every handicap." : "All your handicaps have been removed."));
			} else if (random) {
				Handicap d = give ? HandicapManager.giveRandom(p) : HandicapManager.removeRandom(p);
				if (d != null) {
					changed++;
				}
			} else {
				boolean ok = give ? HandicapManager.give(p, single, true) : HandicapManager.remove(p, single, true);
				if (ok) {
					changed++;
				}
			}
		}

		HandicapManager.state().save();
		final int count = changed;
		final int players = targets.size();
		ctx.getSource().sendSuccess(() -> Component.literal(
			(give ? "Handicaps given: " : "Handicaps removed: ") + count + " (players targeted: " + players + ")"), true);
		return count;
	}

	private static int list(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		if (!ready(ctx)) {
			return 0;
		}
		Collection<ServerPlayer> targets = targets(ctx);
		ServerPlayer self = ctx.getSource().getPlayer();
		for (ServerPlayer p : targets) {
			if (p == self && HandicapManager.state().has(p.getUUID(), Handicap.ANOSOGNOSIA)) {
				ctx.getSource().sendSuccess(() -> Component.literal("You can't see your handicaps."), false);
				continue;
			}
			MutableComponent line = Component.literal(p.getName().getString() + ": ");
			boolean any = false;
			for (Handicap d : HandicapManager.state().get(p.getUUID())) {
				if (any) {
					line.append(", ");
				}
				line.append(d.displayName());
				any = true;
			}
			if (!any) {
				line.append("no handicap");
			}
			ctx.getSource().sendSuccess(() -> line, false);
		}
		return targets.size();
	}

	private static int next(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		if (!ready(ctx)) {
			return 0;
		}
		Collection<ServerPlayer> targets = targets(ctx);
		int count = 0;
		for (ServerPlayer p : targets) {
			if (HandicapManager.giveRandom(p) != null) {
				count++;
			}
		}
		HandicapManager.state().resetTimer();
		HandicapManager.state().save();
		final int c = count;
		ctx.getSource().sendSuccess(() -> Component.literal("Next handicap given to " + c + " player(s). Timer restarted."), true);
		return count;
	}

	private static int removeAll(CommandContext<CommandSourceStack> ctx, Collection<ServerPlayer> targets) {
		if (!ready(ctx)) {
			return 0;
		}
		int removed = 0;
		for (ServerPlayer p : targets) {
			for (Handicap d : Handicap.values()) {
				if (HandicapManager.remove(p, d, false)) {
					removed++;
				}
			}
			p.sendSystemMessage(Component.literal("All your handicaps have been removed."));
		}
		HandicapManager.state().save();
		final int count = removed;
		final int players = targets.size();
		ctx.getSource().sendSuccess(() -> Component.literal(
			"Handicaps removed: " + count + " (players targeted: " + players + ")"), true);
		return count;
	}

	private static int settingsStatus(CommandContext<CommandSourceStack> ctx) {
		if (!ready(ctx)) {
			return 0;
		}
		ServerPlayer player = ctx.getSource().getPlayer();
		if (player != null && HandicapManager.openSettings(player)) {
			return 1;
		}
		HandicapState s = HandicapManager.state();
		String timer = s.timerEnabled() ? "every " + formatDuration(s.timerSeconds()) : "off";
		String duration = s.durationSeconds() > 0 ? formatDuration(s.durationSeconds()) : "off";
		final String text = "Timer: " + timer + " | Stacking: " + stackingName(s) + " | Duration: " + duration
			+ " | Keep on death: " + s.keepOnDeath() + " | Easy mode: " + s.easy();
		ctx.getSource().sendSuccess(() -> Component.literal(text), false);
		ctx.getSource().sendSuccess(() -> Component.literal("Usage: /handicap settings <timer|stacking|duration|death|easy|disable|enable|disabled>"), false);
		return 1;
	}

	private static int durationStatus(CommandContext<CommandSourceStack> ctx) {
		if (!ready(ctx)) {
			return 0;
		}
		int seconds = HandicapManager.state().durationSeconds();
		final String text = seconds > 0
			? "Duration: each handicap wears off after " + formatDuration(seconds) + "."
			: "Duration is off: handicaps never wear off.";
		ctx.getSource().sendSuccess(() -> Component.literal(text), false);
		ctx.getSource().sendSuccess(() -> Component.literal("Usage: /handicap settings duration <minutes|off>"), false);
		return 1;
	}

	private static int durationSet(CommandContext<CommandSourceStack> ctx, int seconds) {
		if (!ready(ctx)) {
			return 0;
		}
		if (seconds != 0 && seconds < 5) {
			ctx.getSource().sendFailure(Component.literal("Invalid duration: enter a number of minutes (minimum 0.1), or off."));
			return 0;
		}
		HandicapManager.state().setDurationSeconds(seconds);
		HandicapManager.state().save();
		final String text = seconds > 0
			? "Each handicap now wears off after " + formatDuration(seconds) + "."
			: "Duration turned off: handicaps never wear off.";
		ctx.getSource().sendSuccess(() -> Component.literal(text), true);
		return 1;
	}

	private static int deathStatus(CommandContext<CommandSourceStack> ctx) {
		if (!ready(ctx)) {
			return 0;
		}
		final String text = HandicapManager.state().keepOnDeath()
			? "Keep on death is on: players keep their handicaps when they die."
			: "Keep on death is off: players lose all their handicaps when they die.";
		ctx.getSource().sendSuccess(() -> Component.literal(text), false);
		ctx.getSource().sendSuccess(() -> Component.literal("Usage: /handicap settings death <true|false>"), false);
		return 1;
	}

	private static int deathSet(CommandContext<CommandSourceStack> ctx) {
		if (!ready(ctx)) {
			return 0;
		}
		boolean keep = BooleanArgument.getBool(ctx, "keep");
		HandicapManager.state().setKeepOnDeath(keep);
		HandicapManager.state().save();
		for (ServerPlayer p : ctx.getSource().getServer().getPlayerList().getPlayers()) {
			HandicapManager.refresh(p);
		}
		final String text = keep
			? "Keep on death turned on: players now keep their handicaps when they die."
			: "Keep on death turned off: players now lose all their handicaps when they die.";
		ctx.getSource().sendSuccess(() -> Component.literal(text), true);
		return 1;
	}

	private static int easyStatus(CommandContext<CommandSourceStack> ctx) {
		if (!ready(ctx)) {
			return 0;
		}
		final String text = HandicapManager.state().easy()
			? "Easy mode is on: the toughest permanent handicaps come in short episodes."
			: "Easy mode is off: permanent handicaps never pause.";
		ctx.getSource().sendSuccess(() -> Component.literal(text), false);
		ctx.getSource().sendSuccess(() -> Component.literal("Usage: /handicap settings easy <true|false>"), false);
		return 1;
	}

	private static int easySet(CommandContext<CommandSourceStack> ctx) {
		if (!ready(ctx)) {
			return 0;
		}
		boolean easy = BooleanArgument.getBool(ctx, "easy");
		HandicapManager.state().setEasy(easy);
		HandicapManager.state().save();
		for (ServerPlayer p : ctx.getSource().getServer().getPlayerList().getPlayers()) {
			HandicapManager.refresh(p);
		}
		final String text = easy
			? "Easy mode turned on: the toughest permanent handicaps now come in short episodes."
			: "Easy mode turned off: permanent handicaps never pause.";
		ctx.getSource().sendSuccess(() -> Component.literal(text), true);
		return 1;
	}

	private static String stackingName(HandicapState s) {
		return !s.stacking() ? "off" : s.maxHandicaps() > 0 ? String.valueOf(s.maxHandicaps()) : "on";
	}

	private static String stackingRule(int max) {
		return max == 1 ? "a new handicap replaces the previous one."
			: max > 0 ? "handicaps add up to " + max + ", then the oldest is removed."
			: "handicaps add up without limit.";
	}

	private static int stackingStatus(CommandContext<CommandSourceStack> ctx) {
		if (!ready(ctx)) {
			return 0;
		}
		HandicapState s = HandicapManager.state();
		final String text = "Stacking is " + (s.stacking() ? "on: " : "off: ") + stackingRule(s.maxHandicaps());
		ctx.getSource().sendSuccess(() -> Component.literal(text), false);
		ctx.getSource().sendSuccess(() -> Component.literal("Usage: /handicap settings stacking <off|on|count>"), false);
		return 1;
	}

	private static int stackingSet(CommandContext<CommandSourceStack> ctx, int max) {
		if (!ready(ctx)) {
			return 0;
		}
		HandicapManager.state().setMaxHandicaps(max);
		HandicapManager.state().save();
		final String text = "Stacking turned " + (max == 1 ? "off: " : "on: ") + stackingRule(max);
		ctx.getSource().sendSuccess(() -> Component.literal(text), true);
		return 1;
	}

	private static int timerStatus(CommandContext<CommandSourceStack> ctx) {
		if (!ready(ctx)) {
			return 0;
		}
		HandicapState s = HandicapManager.state();
		final String text = s.timerEnabled()
			? "Next handicap in " + formatDuration(s.secondsRemaining()) + " (interval: " + formatDuration(s.timerSeconds()) + ")."
			: "The timer is off.";
		final String usage = "Usage: /handicap settings timer <minutes|off>";
		ctx.getSource().sendSuccess(() -> Component.literal(text), false);
		ctx.getSource().sendSuccess(() -> Component.literal(usage), false);
		return 1;
	}

	private static int timerOff(CommandContext<CommandSourceStack> ctx) {
		if (!ready(ctx)) {
			return 0;
		}
		HandicapState s = HandicapManager.state();
		s.setTimerEnabled(false);
		s.save();
		ctx.getSource().sendSuccess(() -> Component.literal("Timer turned off."), true);
		return 1;
	}

	private static int timerSet(CommandContext<CommandSourceStack> ctx) {
		if (!ready(ctx)) {
			return 0;
		}
		HandicapState s = HandicapManager.state();
		double minutes = DoubleArgument.getDouble(ctx, "minutes");
		int seconds = (int) Math.round(minutes * 60.0);
		if (seconds < 5) {
			ctx.getSource().sendFailure(Component.literal("Invalid duration: enter a number of minutes (minimum 0.1), or off."));
			return 0;
		}
		s.setTimerSeconds(seconds);
		s.save();
		ctx.getSource().sendSuccess(() -> Component.literal("A handicap will be given every " + formatDuration(seconds) + "."), true);
		return 1;
	}

	private static String formatDuration(int totalSeconds) {
		int h = totalSeconds / 3600;
		int m = (totalSeconds % 3600) / 60;
		int sec = totalSeconds % 60;
		StringBuilder sb = new StringBuilder();
		if (h > 0) {
			sb.append(h).append(" h ");
		}
		if (m > 0) {
			sb.append(m).append(" min ");
		}
		if (sec > 0 || sb.length() == 0) {
			sb.append(sec).append(" s");
		}
		return sb.toString().trim();
	}

	private static int toggle(CommandContext<CommandSourceStack> ctx, boolean disable) {
		if (!ready(ctx)) {
			return 0;
		}
		String value = StringArgument.getString(ctx, "handicap").toLowerCase(Locale.ROOT);
		List<Handicap> chosen = new ArrayList<>();
		if (value.equals("all")) {
			chosen.addAll(List.of(Handicap.values()));
		} else {
			Handicap d = Handicap.byId(value);
			if (d == null) {
				ctx.getSource().sendFailure(Component.literal("Unknown handicap: " + value));
				return 0;
			}
			chosen.add(d);
		}
		HandicapState state = HandicapManager.state();
		List<ServerPlayer> players = ctx.getSource().getServer().getPlayerList().getPlayers();
		int changed = 0;
		for (Handicap d : chosen) {
			if (state.isDisabled(d) == disable) {
				continue;
			}
			if (disable) {
				for (ServerPlayer p : players) {
					HandicapManager.remove(p, d, true);
				}
			}
			state.setDisabled(d, disable);
			changed++;
		}
		state.save();
		for (ServerPlayer p : players) {
			HandicapManager.refresh(p);
		}
		final int count = changed;
		final Component text = chosen.size() == 1
			? chosen.get(0).displayName().copy().append(count == 0
				? (disable ? " is already disabled." : " is already enabled.")
				: (disable ? " is now disabled: nobody can get it." : " is now enabled again."))
			: Component.literal((disable ? "Handicaps disabled: " : "Handicaps enabled: ") + count);
		ctx.getSource().sendSuccess(() -> text, count > 0);
		return count;
	}

	private static int disabledList(CommandContext<CommandSourceStack> ctx) {
		if (!ready(ctx)) {
			return 0;
		}
		HandicapState state = HandicapManager.state();
		MutableComponent text = Component.literal("Disabled handicaps: ");
		int count = 0;
		for (Handicap d : Handicap.values()) {
			if (state.isDisabled(d)) {
				if (count > 0) {
					text.append(", ");
				}
				text.append(d.displayName());
				count++;
			}
		}
		if (count == 0) {
			text = Component.literal("No handicap is disabled.");
		}
		final Component result = text;
		ctx.getSource().sendSuccess(() -> result, false);
		return count;
	}
}
