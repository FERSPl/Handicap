package com.handicap.client;

import com.handicap.HandicapConfig;

import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

public final class HandicapLanguage extends Language {
	private final Language base;
	private final Map<String, String> own;

	private HandicapLanguage(Language base, Map<String, String> own) {
		this.base = base;
		this.own = own;
	}

	public static Language wrap(Language language) {
		if (language instanceof HandicapLanguage wrapped) {
			language = wrapped.base;
		}
		String code = HandicapConfig.language();
		if (code.equals("auto")) {
			return language;
		}
		Map<String, String> own = new HashMap<>();
		try (InputStream in = HandicapLanguage.class.getResourceAsStream("/assets/handicap/lang/" + code + ".json")) {
			if (in != null) {
				Language.loadFromJson(in, own::put);
			}
		} catch (Exception e) {
			return language;
		}
		return own.isEmpty() ? language : new HandicapLanguage(language, own);
	}

	public static void apply() {
		Language.inject(Language.getInstance());
	}

	@Override
	public String getOrDefault(String key, String fallback) {
		String value = own.get(key);
		return value != null ? value : base.getOrDefault(key, fallback);
	}

	@Override
	public boolean has(String key) {
		return own.containsKey(key) || base.has(key);
	}

	@Override
	public boolean isDefaultRightToLeft() {
		return base.isDefaultRightToLeft();
	}

	@Override
	public FormattedCharSequence getVisualOrder(FormattedText text) {
		return base.getVisualOrder(text);
	}

	@Override
	public List<FormattedCharSequence> getVisualOrder(List<FormattedText> texts) {
		return base.getVisualOrder(texts);
	}
}
