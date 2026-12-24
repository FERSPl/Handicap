package com.handicap.client;

import com.handicap.client.mixin.HudAccessor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

public final class ActionBar {
	private record Waiting(Component message, BooleanSupplier valid) {
	}

	private static final List<Waiting> WAITING = new ArrayList<>();

	private ActionBar() {
	}

	public static void queue(Component message, BooleanSupplier valid) {
		WAITING.add(new Waiting(message, valid));
	}

	public static void showIfFree(Minecraft mc, LocalPlayer p, Component message) {
		if (free(mc)) {
			p.displayClientMessage(message, true);
		}
	}

	public static void tick(Minecraft mc, LocalPlayer p) {
		WAITING.removeIf(w -> !w.valid().getAsBoolean());
		if (!WAITING.isEmpty() && free(mc)) {
			p.displayClientMessage(WAITING.remove(0).message(), true);
		}
	}

	public static void clear() {
		WAITING.clear();
	}

	private static boolean free(Minecraft mc) {
		return (ClientState.flags & 16) == 0 && ((HudAccessor) mc.gui).handicap$getOverlayMessageTime() <= 0;
	}
}
