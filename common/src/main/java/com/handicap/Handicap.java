package com.handicap;

import java.util.Locale;

import net.minecraft.network.chat.Component;

public enum Handicap {
	BLIND("blind"),
	MUTE("mute"),
	CANCER("cancer"),
	AMPUTATED_OFFHAND("amputated_offhand"),
	SHORT("short"),
	ASTHMA("asthma"),
	NARCOLEPSY("narcolepsy"),
	POLLEN_ALLERGY("pollen_allergy"),
	INSOMNIA("insomnia"),
	ARTHRITIS("arthritis"),
	BRITTLE_BONES("brittle_bones"),
	DEMENTIA("dementia"),
	TOURETTES("tourettes"),
	AMPUTATED_LEG("amputated_leg"),
	KLEPTOMANIA("kleptomania"),
	LACTOSE_INTOLERANCE("lactose_intolerance"),
	DIABETES("diabetes"),
	SEIZURES("seizures"),
	OCD("ocd"),
	CEREBRAL_PALSY("cerebral_palsy"),
	PARKINSONS("parkinsons"),
	ADHD("adhd"),
	VERTIGO("vertigo"),
	SCHIZOPHRENIA("schizophrenia"),
	ANOSOGNOSIA("anosognosia"),
	DEAF("deaf"),
	SCOLIOSIS("scoliosis"),
	COLOR_BLIND("color_blind"),
	DYSLEXIA("dyslexia"),
	PARAPLEGIA("paraplegia"),
	REDUCED_MOBILITY("reduced_mobility"),
	CELIAC("celiac"),
	TINNITUS("tinnitus"),
	MUSCLE_WEAKNESS("muscle_weakness"),
	RESPIRATORY_FAILURE("respiratory_failure"),
	HYPOTENSION("hypotension"),
	POOR_CIRCULATION("poor_circulation"),
	CLUMSINESS("clumsiness"),
	FISH_ALLERGY("fish_allergy"),
	CLAUSTROPHOBIA("claustrophobia"),
	SLOW_REFLEXES("slow_reflexes"),
	MONSTER_PHOBIA("monster_phobia"),
	PARTIAL_DEAFNESS("partial_deafness"),
	INVERTED_VISION("inverted_vision"),
	HICCUPS("hiccups"),
	SNEEZING("sneezing"),
	JUMP_CURSE("jump_curse"),
	MAGNET_FEET("magnet_feet"),
	SLEEPWALKING("sleepwalking"),
	STICKY_HAND("sticky_hand"),
	MYOPIA("myopia"),
	HYPEROPIA("hyperopia"),
	TUNNEL_VISION("tunnel_vision"),
	PHANTOM_LIGHT("phantom_light"),
	SPATIAL_DISORIENTATION("spatial_disorientation"),
	ARMOR_INTOLERANCE("armor_intolerance"),
	DRUNK("drunk"),
	SLEEP_APNEA("sleep_apnea"),
	HAND_TREMORS("hand_tremors"),
	VISUAL_AGNOSIA("visual_agnosia"),
	MIGRAINE("migraine"),
	BROKEN_ARM("broken_arm"),
	PROSOPAGNOSIA("prosopagnosia"),
	DEREALIZATION("derealization"),
	FLATULENCE("flatulence"),
	STIFF_NECK("stiff_neck"),
	DOUBLE_VISION("double_vision");

	public final String id;

	Handicap(String id) {
		this.id = id;
	}

	public Component displayName() {
		return Component.translatable("handicap.handicap." + id + ".name");
	}

	public Component description() {
		return Component.translatable("handicap.handicap." + id + ".desc");
	}

	static {
		if (values().length > 128) {
			throw new IllegalStateException("Handicap only supports 128 handicaps, found " + values().length);
		}
	}

	public long bit() {
		return 1L << (ordinal() & 63);
	}

	public boolean high() {
		return ordinal() >= 64;
	}

	public static Handicap byId(String id) {
		String wanted = id.toLowerCase(Locale.ROOT);
		for (Handicap d : values()) {
			if (d.id.equals(wanted)) {
				return d;
			}
		}
		return null;
	}
}
