package com.website.weather.weather;

public record WeatherSearchResult(
		String displayName,
		String weatherQuery,
		double latitude,
		double longitude
) {
}
