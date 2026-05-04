package com.website.weather.repository;

import com.website.weather.model.WeatherDataSource;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WeatherDataSourceRepository extends JpaRepository<WeatherDataSource, Long> {
}
