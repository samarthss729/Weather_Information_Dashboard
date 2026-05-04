package com.website.weather.service;

import com.website.weather.model.Role;
import com.website.weather.model.User;
import com.website.weather.model.UserLocation;
import com.website.weather.repository.LocationAccessLogRepository;
import com.website.weather.repository.UserLocationRepository;
import com.website.weather.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class UserAccountService {

	private final UserRepository userRepository;
	private final UserLocationRepository userLocationRepository;
	private final LocationAccessLogRepository locationAccessLogRepository;
	private final PasswordEncoder passwordEncoder;

	public UserAccountService(UserRepository userRepository, UserLocationRepository userLocationRepository,
			LocationAccessLogRepository locationAccessLogRepository, PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.userLocationRepository = userLocationRepository;
		this.locationAccessLogRepository = locationAccessLogRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional(readOnly = true)
	public Optional<User> findByUsername(String username) {
		return userRepository.findByUsername(username);
	}

	@Transactional(readOnly = true)
	public Optional<User> findById(Long id) {
		return userRepository.findById(id);
	}

	@Transactional(readOnly = true)
	public List<User> findAllUsers() {
		return userRepository.findAll();
	}

	@Transactional
	public User registerUser(String username, String rawPassword, String email) {
		if (userRepository.existsByUsername(username)) {
			throw new IllegalArgumentException("Username is already taken");
		}
		if (userRepository.existsByEmail(email)) {
			throw new IllegalArgumentException("Email is already registered");
		}
		User u = new User();
		u.setUsername(username);
		u.setPassword(passwordEncoder.encode(rawPassword));
		u.setEmail(email);
		u.setRole(Role.USER);
		u.setEnabled(true);
		u = userRepository.save(u);
		UserLocation home = new UserLocation();
		home.setUser(u);
		home.setDisplayName("New York, US");
		home.setWeatherQuery("New York,US");
		home.setDefaultLocation(true);
		userLocationRepository.save(home);
		return u;
	}

	@Transactional
	public void updateUserProfile(Long userId, String email) {
		User u = userRepository.findById(userId).orElseThrow();
		if (!u.getEmail().equalsIgnoreCase(email) && userRepository.existsByEmail(email)) {
			throw new IllegalArgumentException("Email is already registered");
		}
		u.setEmail(email);
	}

	@Transactional
	public void adminUpdateUser(Long id, String email, Role role, boolean enabled, String newPasswordOrBlank) {
		User u = userRepository.findById(id).orElseThrow();
		if (!u.getEmail().equalsIgnoreCase(email) && userRepository.existsByEmail(email)) {
			throw new IllegalArgumentException("Email is already registered");
		}
		u.setEmail(email);
		u.setRole(role);
		u.setEnabled(enabled);
		if (newPasswordOrBlank != null && !newPasswordOrBlank.isBlank()) {
			u.setPassword(passwordEncoder.encode(newPasswordOrBlank));
		}
	}

	@Transactional
	public void deleteUser(Long id) {
		locationAccessLogRepository.deleteByUser_Id(id);
		userRepository.deleteById(id);
	}
}
