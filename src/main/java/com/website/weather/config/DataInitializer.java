package com.website.weather.config;

import com.website.weather.model.Role;
import com.website.weather.model.SystemEventLog;
import com.website.weather.model.User;
import com.website.weather.model.UserLocation;
import com.website.weather.model.WeatherAlert;
import com.website.weather.model.WeatherDataSource;
import com.website.weather.repository.UserLocationRepository;
import com.website.weather.repository.UserRepository;
import com.website.weather.repository.WeatherAlertRepository;
import com.website.weather.repository.WeatherDataSourceRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {

	@Bean
	CommandLineRunner seedUsers(UserRepository userRepository, UserLocationRepository userLocationRepository,
			PasswordEncoder passwordEncoder, WeatherDataSourceRepository weatherDataSourceRepository,
			WeatherAlertRepository weatherAlertRepository,
			com.website.weather.repository.SystemEventLogRepository systemEventLogRepository) {
		return args -> {
			if (userRepository.findByUsername("admin").isEmpty()) {
				User admin = new User();
				admin.setUsername("admin");
				admin.setPassword(passwordEncoder.encode("123456789"));
				admin.setEmail("admin@example.com");
				admin.setRole(Role.ADMIN);
				admin.setEnabled(true);
				admin = userRepository.save(admin);
				UserLocation home = new UserLocation();
				home.setUser(admin);
				home.setDisplayName("London, UK");
				home.setWeatherQuery("London,UK");
				home.setDefaultLocation(true);
				userLocationRepository.save(home);
			}
			if (weatherDataSourceRepository.count() == 0) {
				WeatherDataSource owm = new WeatherDataSource();
				owm.setName("OpenWeatherMap");
				owm.setBaseUrl("https://api.openweathermap.org/data/2.5/");
				owm.setDescription("Current weather and 5-day / 3-hour forecast API");
				owm.setActive(true);
				weatherDataSourceRepository.save(owm);
				WeatherDataSource demo = new WeatherDataSource();
				demo.setName("Built-in demo");
				demo.setBaseUrl("n/a");
				demo.setDescription("Deterministic demo data when no API key is configured");
				demo.setActive(true);
				weatherDataSourceRepository.save(demo);
			}
			if (weatherAlertRepository.count() == 0) {
				WeatherAlert a = new WeatherAlert();
				a.setCityKey(null);
				a.setTitle("Welcome to the Weather Dashboard");
				a.setDescription(
						"This is a sample advisory stored in the database. Admins can add location-specific alerts from the admin panel.");
				a.setSeverity(WeatherAlert.Severity.INFO);
				a.setActive(true);
				weatherAlertRepository.save(a);
			}
			if (systemEventLogRepository.count() == 0) {
				SystemEventLog boot = new SystemEventLog();
				boot.setLevel(SystemEventLog.Level.INFO);
				boot.setSource("Bootstrap");
				boot.setMessage("Application data store initialized.");
				systemEventLogRepository.save(boot);
			}
		};
	}
}
