package com.handicap.client;

import com.handicap.Handicap;

import java.util.EnumSet;
import java.util.Set;

public final class ClientState {
	public static volatile Set<Handicap> active = EnumSet.noneOf(Handicap.class);
	public static volatile int interval = 600;
	public static volatile int duration = 0;
	public static volatile Set<Handicap> disabled = EnumSet.noneOf(Handicap.class);
	public static volatile java.util.function.Consumer<net.minecraft.network.protocol.common.custom.CustomPacketPayload> sender;
	public static volatile int flags = 0;
	public static volatile int timer = -1;
	public static volatile int maxHandicaps = 0;

	private ClientState() {
	}

	public static boolean has(Handicap d) {
		return active.contains(d);
	}

	public static boolean disabled(Handicap d) {
		return disabled.contains(d);
	}

	public static boolean permissionPlayer() {
		return (flags & 64) != 0;
	}

	public static boolean sync() {
		return (flags & 32) != 0;
	}

	public static final int OPEN_SETTINGS = 128;
	private static boolean openSettings;
	private static volatile boolean synced;

	public static boolean takeOpenSettings() {
		boolean value = openSettings;
		openSettings = false;
		return value;
	}

	public static void apply(com.handicap.SyncPayload payload) {
		synced = true;
		active = payload.active();
		flags = payload.flags() & ~OPEN_SETTINGS;
		if ((payload.flags() & OPEN_SETTINGS) != 0) {
			openSettings = true;
		}
		timer = payload.timer();
		interval = payload.interval();
		maxHandicaps = payload.maxHandicaps();
		duration = payload.duration();
		disabled = payload.disabled();
	}

	public static boolean seizing() {
		return (flags & 1) != 0;
	}

	public static boolean asleep() {
		return (flags & 2) != 0;
	}

	public static boolean showDescriptions() {
		return (flags & 4) != 0;
	}

	public static boolean keepOnDeath() {
		return (flags & 256) != 0;
	}

	public static boolean easy() {
		return (flags & 512) != 0;
	}

	public static boolean episodesPaused() {
		return (flags & 1024) != 0;
	}

	public static boolean stacking() {
		return (flags & 8) != 0;
	}

	public static boolean synced() {
		return synced;
	}

	public static void reset() {
		synced = false;
		active = EnumSet.noneOf(Handicap.class);
		disabled = EnumSet.noneOf(Handicap.class);
		flags = 0;
		timer = -1;
		maxHandicaps = 0;
	}
}
