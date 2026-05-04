package com.website.weather.repository;

import com.website.weather.model.LocationAccessLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface LocationAccessLogRepository extends JpaRepository<LocationAccessLog, Long> {

	void deleteByUser_Id(Long userId);

	@Query("select l.cityLabel as city, count(l) as cnt from LocationAccessLog l group by l.cityLabel order by count(l) desc")
	List<CityCount> topCities(org.springframework.data.domain.Pageable pageable);

	@Query("select u.username as username, count(l) as cnt from LocationAccessLog l join l.user u group by u.id, u.username order by count(l) desc")
	List<UserCount> topUsers(org.springframework.data.domain.Pageable pageable);

	interface CityCount {
		String getCity();

		long getCnt();
	}

	interface UserCount {
		String getUsername();

		long getCnt();
	}
}
