package com.website.weather.repository;

import com.website.weather.model.WeatherLocationOverride;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface WeatherLocationOverrideRepository extends JpaRepository<WeatherLocationOverride, Long> {

	Optional<WeatherLocationOverride> findByCityKey(String cityKey);
}
