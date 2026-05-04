package com.website.weather.weather;

public record ForecastDayView(
		String dateLabel,
		double tempMinC,
		double tempMaxC,
		String conditionMain,
		String iconCode
) {
}
