package com.website.weather.service;

import com.website.weather.model.User;
import com.website.weather.model.UserLocation;
import com.website.weather.repository.UserLocationRepository;
import com.website.weather.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserLocationService {

	private final UserLocationRepository userLocationRepository;
	private final UserRepository userRepository;

	public UserLocationService(UserLocationRepository userLocationRepository, UserRepository userRepository) {
		this.userLocationRepository = userLocationRepository;
		this.userRepository = userRepository;
	}

	private User managedUser(User detachedOrRef) {
		return userRepository.findById(detachedOrRef.getId()).orElseThrow();
	}

	@Transactional(readOnly = true)
	public List<UserLocation> listFor(User user) {
		return userLocationRepository.findByUserOrderByDefaultLocationDescDisplayNameAsc(user);
	}

	@Transactional(readOnly = true)
	public UserLocation requireOwnedLocation(User user, Long locationId) {
		return userLocationRepository.findByIdAndUser(locationId, user)
				.orElseThrow(() -> new IllegalArgumentException("Location not found"));
	}

	@Transactional
	public UserLocation addLocation(User user, String displayName, String weatherQuery, boolean makeDefault) {
		User u = managedUser(user);
		UserLocation loc = new UserLocation();
		loc.setUser(u);
		loc.setDisplayName(displayName);
		loc.setWeatherQuery(weatherQuery);
		loc.setDefaultLocation(false);
		if (makeDefault || userLocationRepository.countByUser(u) == 0) {
			clearDefault(u);
			loc.setDefaultLocation(true);
		}
		return userLocationRepository.save(loc);
	}

	@Transactional
	public void setDefault(User user, Long locationId) {
		UserLocation loc = requireOwnedLocation(user, locationId);
		clearDefault(user);
		loc.setDefaultLocation(true);
	}

	@Transactional
	public void removeLocation(User user, Long locationId) {
		UserLocation loc = requireOwnedLocation(user, locationId);
		boolean wasDefault = loc.isDefaultLocation();
		userLocationRepository.delete(loc);
		if (wasDefault) {
			List<UserLocation> rest = userLocationRepository.findByUserOrderByDefaultLocationDescDisplayNameAsc(user);
			if (!rest.isEmpty()) {
				UserLocation first = rest.get(0);
				first.setDefaultLocation(true);
			}
		}
	}

	private void clearDefault(User user) {
		userLocationRepository.findByUserAndDefaultLocationIsTrue(user).ifPresent(l -> l.setDefaultLocation(false));
	}
}
