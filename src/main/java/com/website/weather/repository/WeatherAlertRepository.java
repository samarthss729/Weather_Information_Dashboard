package com.website.weather.repository;

import com.website.weather.model.WeatherAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface WeatherAlertRepository extends JpaRepository<WeatherAlert, Long> {

	@Query("select a from WeatherAlert a where a.active = true and (a.cityKey is null or a.cityKey = :cityKey) order by a.createdAt desc")
	List<WeatherAlert> findActiveForCity(@Param("cityKey") String cityKey);
}
