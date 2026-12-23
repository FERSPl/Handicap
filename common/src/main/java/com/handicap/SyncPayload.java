package com.handicap;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.EnumSet;

public record SyncPayload(EnumSet<Handicap> active, int flags, int timer, int interval, int maxHandicaps, int duration, EnumSet<Handicap> disabled) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<SyncPayload> TYPE = new CustomPacketPayload.Type<>(HandicapMod.id("sync2"));

	public static final StreamCodec<RegistryFriendlyByteBuf, SyncPayload> CODEC = CustomPacketPayload.codec(SyncPayload::write, SyncPayload::read);

	private void write(RegistryFriendlyByteBuf buf) {
		buf.writeEnumSet(active, Handicap.class);
		buf.writeVarInt(flags);
		buf.writeVarInt(timer);
		buf.writeVarInt(interval);
		buf.writeVarInt(maxHandicaps);
		buf.writeVarInt(duration);
		buf.writeEnumSet(disabled, Handicap.class);
	}

	private static SyncPayload read(RegistryFriendlyByteBuf buf) {
		return new SyncPayload(buf.readEnumSet(Handicap.class), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
			buf.readVarInt(), buf.readVarInt(), buf.readEnumSet(Handicap.class));
	}

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
