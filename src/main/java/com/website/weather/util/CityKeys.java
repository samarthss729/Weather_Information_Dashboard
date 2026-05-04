package com.website.weather.util;

import java.util.Locale;

public final class CityKeys {

	private CityKeys() {
	}

	public static String normalize(String raw) {
		if (raw == null) {
			return "";
		}
		return raw.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
	}
}
