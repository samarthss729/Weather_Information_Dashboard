package com.website.weather.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.website.weather.model.SystemEventLog;
import com.website.weather.model.WeatherLocationOverride;
import com.website.weather.repository.WeatherLocationOverrideRepository;
import com.website.weather.util.CityKeys;
import com.website.weather.weather.CurrentWeatherView;
import com.website.weather.weather.ForecastDayView;
import com.website.weather.weather.WeatherSearchResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Service
public class WeatherService {

	private static final String SOURCE_OPENWEATHER = "OpenWeatherMap";
	private static final String SOURCE_DEMO = "Demo (no API key or fallback)";

	private final WeatherLocationOverrideRepository overrideRepository;
	private final SystemLogService systemLogService;
	private final RestClient restClient;
	private final ObjectMapper objectMapper;

	@Value("${weather.openweathermap.api-key:}")
	private String apiKey;

	public WeatherService(WeatherLocationOverrideRepository overrideRepository,
			SystemLogService systemLogService,
			ObjectMapper objectMapper) {
		this.overrideRepository = overrideRepository;
		this.systemLogService = systemLogService;
		this.objectMapper = objectMapper;
		this.restClient = RestClient.builder().build();
	}

	@Transactional(readOnly = true)
	public CurrentWeatherView getCurrent(String weatherQuery) {
		String key = CityKeys.normalize(weatherQuery);
		Optional<WeatherLocationOverride> ov = overrideRepository.findByCityKey(key);
		if (ov.isPresent()) {
			WeatherLocationOverride o = ov.get();
			return new CurrentWeatherView(
					weatherQuery,
					weatherQuery,
					0,
					0,
					o.getTemperatureC(),
					o.getConditionMain(),
					o.getConditionMain(),
					o.getIconCode() != null ? o.getIconCode() : "01d",
					o.getWindSpeedMs(),
					o.getHumidityPercent(),
					o.getVisibilityKm(),
					true,
					"Admin override"
			);
		}
		if (apiKey != null && !apiKey.isBlank()) {
			try {
				return fetchOpenWeatherCurrent(weatherQuery);
			} catch (Exception e) {
				systemLogService.log(SystemEventLog.Level.WARN, "WeatherService",
						"OpenWeather current failed for '" + weatherQuery + "': " + e.getMessage());
			}
		}
		return buildDemoCurrent(weatherQuery);
	}

	private CurrentWeatherView fetchOpenWeatherCurrent(String query) throws Exception {
		String q = URLEncoder.encode(query, StandardCharsets.UTF_8);
		String url = "https://api.openweathermap.org/data/2.5/weather?q=" + q + "&appid=" + apiKey + "&units=metric";
		String body = restClient.get().uri(url).retrieve().body(String.class);
		JsonNode root = objectMapper.readTree(body);
		double lat = root.path("coord").path("lat").asDouble();
		double lon = root.path("coord").path("lon").asDouble();
		String name = root.path("name").asText(query);
		double temp = root.path("main").path("temp").asDouble();
		int humidity = root.path("main").path("humidity").asInt();
		double wind = root.path("wind").path("speed").asDouble();
		double visKm = root.path("visibility").asDouble(10000) / 1000.0;
		JsonNode w0 = root.path("weather").get(0);
		String main = w0.path("main").asText("—");
		String desc = w0.path("description").asText(main);
		String icon = w0.path("icon").asText("02d");
		return new CurrentWeatherView(name, query, lat, lon, temp, main, desc, icon, wind, humidity, visKm, false,
				SOURCE_OPENWEATHER);
	}

	private CurrentWeatherView buildDemoCurrent(String query) {
		int h = Math.max(0, CityKeys.normalize(query).hashCode());
		double temp = 8 + (h % 180) / 10.0;
		String[] mains = { "Clear", "Clouds", "Rain", "Drizzle", "Snow", "Mist" };
		String main = mains[Math.abs(h) % mains.length];
		double lat = 40.7 + (h % 50) / 100.0;
		double lon = -74.0 + (h % 50) / 100.0;
		String icon = switch (main) {
			case "Clear" -> "01d";
			case "Clouds" -> "03d";
			case "Rain", "Drizzle" -> "10d";
			case "Snow" -> "13d";
			default -> "50d";
		};
		return new CurrentWeatherView(query, query, lat, lon, temp, main, main.toLowerCase(Locale.ROOT), icon,
				1.5 + (h % 50) / 20.0, 40 + (h % 40), 8 + (h % 5), false, SOURCE_DEMO);
	}

	@Transactional(readOnly = true)
	public List<ForecastDayView> getForecast7(String weatherQuery) {
		if (apiKey != null && !apiKey.isBlank()) {
			try {
				return fetchOpenWeatherForecast(weatherQuery);
			} catch (Exception e) {
				systemLogService.log(SystemEventLog.Level.WARN, "WeatherService",
						"OpenWeather forecast failed for '" + weatherQuery + "': " + e.getMessage());
			}
		}
		return buildDemoForecast(weatherQuery);
	}

	private List<ForecastDayView> fetchOpenWeatherForecast(String query) throws Exception {
		String q = URLEncoder.encode(query, StandardCharsets.UTF_8);
		String url = "https://api.openweathermap.org/data/2.5/forecast?q=" + q + "&appid=" + apiKey + "&units=metric";
		String body = restClient.get().uri(url).retrieve().body(String.class);
		JsonNode root = objectMapper.readTree(body);
		JsonNode list = root.path("list");
		Map<LocalDate, List<JsonNode>> byDay = new HashMap<>();
		for (JsonNode item : list) {
			long ts = item.path("dt").asLong(0) * 1000;
			LocalDate day = Instant.ofEpochMilli(ts).atZone(ZoneOffset.UTC).toLocalDate();
			byDay.computeIfAbsent(day, d -> new ArrayList<>()).add(item);
		}
		List<LocalDate> days = byDay.keySet().stream().sorted().limit(7).toList();
		List<ForecastDayView> out = new ArrayList<>();
		DateTimeFormatter fmt = DateTimeFormatter.ofPattern("EEE MMM d");
		for (LocalDate d : days) {
			List<JsonNode> pts = byDay.get(d);
			double min = pts.stream().mapToDouble(p -> {
				JsonNode m = p.path("main");
				double t = m.path("temp").asDouble();
				return m.path("temp_min").asDouble(t);
			}).min().orElse(0);
			double max = pts.stream().mapToDouble(p -> {
				JsonNode m = p.path("main");
				double t = m.path("temp").asDouble();
				return m.path("temp_max").asDouble(t);
			}).max().orElse(0);
			JsonNode mid = pts.get(pts.size() / 2);
			JsonNode w0 = mid.path("weather").get(0);
			String main = w0.path("main").asText("—");
			String icon = w0.path("icon").asText("02d");
			out.add(new ForecastDayView(d.format(fmt), min, max, main, icon));
		}
		return out;
	}

	private List<ForecastDayView> buildDemoForecast(String query) {
		int h = Math.max(0, CityKeys.normalize(query).hashCode());
		List<ForecastDayView> out = new ArrayList<>();
		LocalDate today = LocalDate.now(ZoneOffset.UTC);
		DateTimeFormatter fmt = DateTimeFormatter.ofPattern("EEE MMM d");
		String[] mains = { "Clear", "Clouds", "Rain", "Clouds", "Clear", "Drizzle", "Clouds" };
		for (int i = 0; i < 7; i++) {
			LocalDate d = today.plusDays(i);
			String main = mains[(h + i) % mains.length];
			double base = 8 + ((h + i * 3) % 150) / 10.0;
			String icon = main.equals("Rain") || main.equals("Drizzle") ? "10d" : main.equals("Clear") ? "01d" : "03d";
			out.add(new ForecastDayView(d.format(fmt), base - 2, base + 4, main, icon));
		}
		return out;
	}

	public WeatherSearchResult searchCity(String term) {
		String trimmed = term == null ? "" : term.trim();
		if (trimmed.isEmpty()) {
			throw new IllegalArgumentException("Search text is required");
		}
		if (apiKey != null && !apiKey.isBlank()) {
			try {
				String q = URLEncoder.encode(trimmed, StandardCharsets.UTF_8);
				String url = "https://api.openweathermap.org/data/2.5/weather?q=" + q + "&appid=" + apiKey
						+ "&units=metric";
				String body = restClient.get().uri(url).retrieve().body(String.class);
				JsonNode root = objectMapper.readTree(body);
				String name = root.path("name").asText(trimmed);
				String country = root.path("sys").path("country").asText("");
				String display = country.isEmpty() ? name : name + ", " + country;
				double lat = root.path("coord").path("lat").asDouble();
				double lon = root.path("coord").path("lon").asDouble();
				String weatherQuery = country.isEmpty() ? name : name + "," + country;
				return new WeatherSearchResult(display, weatherQuery, lat, lon);
			} catch (RestClientException | java.io.IOException e) {
				systemLogService.log(SystemEventLog.Level.WARN, "WeatherService", "City search failed: " + e.getMessage());
			}
		}
		CurrentWeatherView demo = buildDemoCurrent(trimmed);
		return new WeatherSearchResult(demo.cityLabel(), demo.query(), demo.latitude(), demo.longitude());
	}
}
