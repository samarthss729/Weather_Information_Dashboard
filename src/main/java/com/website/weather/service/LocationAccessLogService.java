package com.website.weather.service;

import com.website.weather.model.LocationAccessLog;
import com.website.weather.repository.LocationAccessLogRepository;
import com.website.weather.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class LocationAccessLogService {

	private final LocationAccessLogRepository repository;
	private final UserRepository userRepository;

	public LocationAccessLogService(LocationAccessLogRepository repository, UserRepository userRepository) {
		this.repository = repository;
		this.userRepository = userRepository;
	}

	/**
	 * Persists using a managed {@code User} reference (required when JPA open-in-view is false).
	 */
	@Transactional
	public void record(long userId, String cityLabel) {
		LocationAccessLog row = new LocationAccessLog();
		row.setUser(userRepository.getReferenceById(userId));
		row.setCityLabel(cityLabel);
		repository.save(row);
	}

	@Transactional(readOnly = true)
	public List<LocationAccessLogRepository.CityCount> topCities(int n) {
		return repository.topCities(PageRequest.of(0, n));
	}

	@Transactional(readOnly = true)
	public List<LocationAccessLogRepository.UserCount> topUsers(int n) {
		return repository.topUsers(PageRequest.of(0, n));
	}
}
