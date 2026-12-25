package com.handicap;

import java.util.EnumSet;
import java.util.Set;

import net.minecraft.util.RandomSource;

public final class Episodes {
	public static final Set<Handicap> HANDICAPS = EnumSet.of(Handicap.BLIND, Handicap.INVERTED_VISION, Handicap.DEREALIZATION,
		Handicap.DOUBLE_VISION, Handicap.VISUAL_AGNOSIA, Handicap.MYOPIA, Handicap.HYPEROPIA, Handicap.TUNNEL_VISION,
		Handicap.SPATIAL_DISORIENTATION, Handicap.PARKINSONS);

	private Episodes() {
	}

	public static int next(int seconds, RandomSource rnd) {
		if (seconds == 0 || seconds == -1) {
			return 30;
		}
		if (seconds == 1) {
			return -(60 + rnd.nextInt(61));
		}
		return seconds > 0 ? seconds - 1 : seconds + 1;
	}
}
