package com.website.weather.repository;

import com.website.weather.model.User;
import com.website.weather.model.UserLocation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserLocationRepository extends JpaRepository<UserLocation, Long> {

	List<UserLocation> findByUserOrderByDefaultLocationDescDisplayNameAsc(User user);

	Optional<UserLocation> findByIdAndUser(Long id, User user);

	long countByUser(User user);

	Optional<UserLocation> findByUserAndDefaultLocationIsTrue(User user);
}
