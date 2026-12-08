package com.handicap.client;

import com.handicap.Handicap;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import net.minecraft.util.RandomSource;

public final class ScreenEpisodes {
	public static final List<Handicap> HANDICAPS = List.of(
		Handicap.INVERTED_VISION, Handicap.TUNNEL_VISION, Handicap.SCOLIOSIS,
		Handicap.DOUBLE_VISION, Handicap.MYOPIA, Handicap.DEREALIZATION);
	private static final Map<Handicap, Integer> TICKS = new EnumMap<>(Handicap.class);

	private ScreenEpisodes() {
	}

	public static void tick(RandomSource rnd) {
		for (Handicap d : HANDICAPS) {
			if (!ClientState.has(d) || ClientState.permanentEffects()) {
				TICKS.remove(d);
				continue;
			}
			int t = TICKS.getOrDefault(d, 200 + rnd.nextInt(201));
			if (t > 0) {
				t = t == 1 ? -(1200 + rnd.nextInt(2401)) : t - 1;
			} else {
				t = t == -1 ? 200 + rnd.nextInt(201) : t + 1;
			}
			TICKS.put(d, t);
		}
	}

	public static boolean shows(Handicap d) {
		if (!ClientState.has(d)) {
			return false;
		}
		if (ClientState.permanentEffects() || !HANDICAPS.contains(d)) {
			return true;
		}
		return TICKS.getOrDefault(d, 1) > 0;
	}

	public static void reset() {
		TICKS.clear();
	}
}
