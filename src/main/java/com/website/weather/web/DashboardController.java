package com.website.weather.web;

import com.website.weather.model.User;
import com.website.weather.model.UserLocation;
import com.website.weather.model.WeatherAlert;
import com.website.weather.repository.WeatherAlertRepository;
import com.website.weather.security.CustomUserDetails;
import com.website.weather.service.LocationAccessLogService;
import com.website.weather.service.UserAccountService;
import com.website.weather.service.UserLocationService;
import com.website.weather.service.WeatherService;
import com.website.weather.util.CityKeys;
import com.website.weather.weather.CurrentWeatherView;
import com.website.weather.weather.ForecastDayView;
import com.website.weather.weather.WeatherSearchResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/dashboard")
public class DashboardController {

	private final UserAccountService userAccountService;
	private final UserLocationService userLocationService;
	private final WeatherService weatherService;
	private final WeatherAlertRepository weatherAlertRepository;
	private final LocationAccessLogService locationAccessLogService;

	@Value("${weather.openweathermap.api-key:}")
	private String openWeatherApiKey;

	public DashboardController(UserAccountService userAccountService, UserLocationService userLocationService,
			WeatherService weatherService, WeatherAlertRepository weatherAlertRepository,
			LocationAccessLogService locationAccessLogService) {
		this.userAccountService = userAccountService;
		this.userLocationService = userLocationService;
		this.weatherService = weatherService;
		this.weatherAlertRepository = weatherAlertRepository;
		this.locationAccessLogService = locationAccessLogService;
	}

	@GetMapping
	public String dashboard(@AuthenticationPrincipal CustomUserDetails principal,
			@RequestParam(required = false) Long loc,
			@RequestParam(required = false) String view,
			Model model) {
		User user = userAccountService.findByUsername(principal.getUsername()).orElseThrow();
		List<UserLocation> locations = userLocationService.listFor(user);

		String activeQuery;
		String activeLabel;
		Long selectedId = loc;

		if (view != null && !view.isBlank()) {
			activeQuery = view.trim();
			activeLabel = activeQuery;
		} else if (loc != null) {
			UserLocation ul = userLocationService.requireOwnedLocation(user, loc);
			activeQuery = ul.getWeatherQuery();
			activeLabel = ul.getDisplayName();
		} else if (!locations.isEmpty()) {
			UserLocation def = locations.stream().filter(UserLocation::isDefaultLocation).findFirst()
					.orElse(locations.get(0));
			activeQuery = def.getWeatherQuery();
			activeLabel = def.getDisplayName();
			selectedId = def.getId();
		} else {
			model.addAttribute("locations", locations);
			model.addAttribute("user", user);
			model.addAttribute("hasLocations", false);
			return "dashboard";
		}

		locationAccessLogService.record(principal.getId(), activeLabel);

		CurrentWeatherView current = weatherService.getCurrent(activeQuery);
		List<ForecastDayView> forecast = weatherService.getForecast7(activeQuery);
		String cityKey = CityKeys.normalize(activeQuery);
		List<WeatherAlert> alerts = weatherAlertRepository.findActiveForCity(cityKey);

		model.addAttribute("user", user);
		model.addAttribute("locations", locations);
		model.addAttribute("hasLocations", true);
		model.addAttribute("selectedLocationId", selectedId);
		model.addAttribute("activeLabel", activeLabel);
		model.addAttribute("activeQuery", activeQuery);
		model.addAttribute("current", current);
		model.addAttribute("forecast", forecast);
		model.addAttribute("alerts", alerts);
		model.addAttribute("mapTilesEnabled", openWeatherApiKey != null && !openWeatherApiKey.isBlank());
		model.addAttribute("mapAppId", openWeatherApiKey != null && !openWeatherApiKey.isBlank() ? openWeatherApiKey : "");
		return "dashboard";
	}

	@PostMapping("/add-location")
	public String addLocation(@AuthenticationPrincipal CustomUserDetails principal,
			@RequestParam String displayName,
			@RequestParam String weatherQuery,
			@RequestParam(defaultValue = "false") boolean makeDefault,
			RedirectAttributes ra) {
		User user = userAccountService.findByUsername(principal.getUsername()).orElseThrow();
		userLocationService.addLocation(user, displayName.trim(), weatherQuery.trim(), makeDefault);
		ra.addFlashAttribute("msg", "Location saved.");
		return "redirect:/dashboard";
	}

	@PostMapping("/set-default")
	public String setDefault(@AuthenticationPrincipal CustomUserDetails principal, @RequestParam Long locationId,
			RedirectAttributes ra) {
		User user = userAccountService.findByUsername(principal.getUsername()).orElseThrow();
		userLocationService.setDefault(user, locationId);
		ra.addFlashAttribute("msg", "Default location updated.");
		return "redirect:/dashboard?loc=" + locationId;
	}

	@PostMapping("/remove-location")
	public String removeLocation(@AuthenticationPrincipal CustomUserDetails principal, @RequestParam Long locationId,
			RedirectAttributes ra) {
		User user = userAccountService.findByUsername(principal.getUsername()).orElseThrow();
		userLocationService.removeLocation(user, locationId);
		ra.addFlashAttribute("msg", "Location removed.");
		return "redirect:/dashboard";
	}

	@PostMapping("/search-add")
	public String searchAndAdd(@AuthenticationPrincipal CustomUserDetails principal, @RequestParam String q,
			RedirectAttributes ra) {
		User user = userAccountService.findByUsername(principal.getUsername()).orElseThrow();
		try {
			WeatherSearchResult res = weatherService.searchCity(q);
			userLocationService.addLocation(user, res.displayName(), res.weatherQuery(), false);
			ra.addFlashAttribute("msg", "Added " + res.displayName());
		} catch (Exception ex) {
			ra.addFlashAttribute("error", ex.getMessage());
		}
		return "redirect:/dashboard";
	}

	@PostMapping("/profile/email")
	public String updateEmail(@AuthenticationPrincipal CustomUserDetails principal, @RequestParam String email,
			RedirectAttributes ra) {
		try {
			userAccountService.updateUserProfile(principal.getId(), email.trim());
			ra.addFlashAttribute("msg", "Profile updated.");
		} catch (IllegalArgumentException ex) {
			ra.addFlashAttribute("error", ex.getMessage());
		}
		return "redirect:/dashboard";
	}
}
