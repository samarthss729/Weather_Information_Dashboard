package com.website.weather.weather;

public record CurrentWeatherView(
		String cityLabel,
		String query,
		double latitude,
		double longitude,
		double temperatureC,
		String conditionMain,
		String conditionDescription,
		String iconCode,
		double windSpeedMs,
		int humidityPercent,
		double visibilityKm,
		boolean fromAdminOverride,
		String dataSource
) {
}
