package com.website.weather.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;

/**
 * Admin-maintained snapshot for a city key (normalized). Shown on dashboards when present.
 */
@Entity
@Table(name = "weather_location_overrides")
public class WeatherLocationOverride {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotBlank
	@Column(nullable = false, unique = true, length = 128)
	private String cityKey;

	@Column(nullable = false)
	private Double temperatureC;

	@NotBlank
	@Column(nullable = false, length = 64)
	private String conditionMain;

	@Column(nullable = false)
	private Double windSpeedMs;

	@Column(nullable = false)
	private Integer humidityPercent;

	@Column(nullable = false)
	private Double visibilityKm;

	@Column(length = 16)
	private String iconCode;

	@Column(nullable = false)
	private Instant updatedAt = Instant.now();

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getCityKey() {
		return cityKey;
	}

	public void setCityKey(String cityKey) {
		this.cityKey = cityKey;
	}

	public Double getTemperatureC() {
		return temperatureC;
	}

	public void setTemperatureC(Double temperatureC) {
		this.temperatureC = temperatureC;
	}

	public String getConditionMain() {
		return conditionMain;
	}

	public void setConditionMain(String conditionMain) {
		this.conditionMain = conditionMain;
	}

	public Double getWindSpeedMs() {
		return windSpeedMs;
	}

	public void setWindSpeedMs(Double windSpeedMs) {
		this.windSpeedMs = windSpeedMs;
	}

	public Integer getHumidityPercent() {
		return humidityPercent;
	}

	public void setHumidityPercent(Integer humidityPercent) {
		this.humidityPercent = humidityPercent;
	}

	public Double getVisibilityKm() {
		return visibilityKm;
	}

	public void setVisibilityKm(Double visibilityKm) {
		this.visibilityKm = visibilityKm;
	}

	public String getIconCode() {
		return iconCode;
	}

	public void setIconCode(String iconCode) {
		this.iconCode = iconCode;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(Instant updatedAt) {
		this.updatedAt = updatedAt;
	}
}
