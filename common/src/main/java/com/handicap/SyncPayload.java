package com.handicap;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.EnumSet;

public record SyncPayload(EnumSet<Handicap> active, int flags, int timer, int interval, int maxHandicaps, int duration, EnumSet<Handicap> disabled) implements HandicapPayload {
	public static final ResourceLocation ID = HandicapMod.id("sync2");

	@Override
	public void write(FriendlyByteBuf buf) {
		buf.writeEnumSet(active, Handicap.class);
		buf.writeVarInt(flags);
		buf.writeVarInt(timer);
		buf.writeVarInt(interval);
		buf.writeVarInt(maxHandicaps);
		buf.writeVarInt(duration);
		buf.writeEnumSet(disabled, Handicap.class);
	}

	public static SyncPayload read(FriendlyByteBuf buf) {
		return new SyncPayload(buf.readEnumSet(Handicap.class), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
			buf.readVarInt(), buf.readVarInt(), buf.readEnumSet(Handicap.class));
	}

	@Override
	public ResourceLocation id() {
		return ID;
	}
}
