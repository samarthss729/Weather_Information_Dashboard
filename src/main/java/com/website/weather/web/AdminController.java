package com.website.weather.web;

import com.website.weather.model.Role;
import com.website.weather.model.User;
import com.website.weather.model.WeatherAlert;
import com.website.weather.model.WeatherDataSource;
import com.website.weather.model.WeatherLocationOverride;
import com.website.weather.repository.WeatherAlertRepository;
import com.website.weather.repository.WeatherDataSourceRepository;
import com.website.weather.repository.WeatherLocationOverrideRepository;
import com.website.weather.security.CustomUserDetails;
import com.website.weather.service.LocationAccessLogService;
import com.website.weather.service.SystemLogService;
import com.website.weather.service.UserAccountService;
import com.website.weather.util.CityKeys;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Instant;
import java.util.List;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

	private final UserAccountService userAccountService;
	private final WeatherDataSourceRepository weatherDataSourceRepository;
	private final WeatherLocationOverrideRepository weatherLocationOverrideRepository;
	private final SystemLogService systemLogService;
	private final LocationAccessLogService locationAccessLogService;
	private final WeatherAlertRepository weatherAlertRepository;

	public AdminController(UserAccountService userAccountService,
			WeatherDataSourceRepository weatherDataSourceRepository,
			WeatherLocationOverrideRepository weatherLocationOverrideRepository, SystemLogService systemLogService,
			LocationAccessLogService locationAccessLogService, WeatherAlertRepository weatherAlertRepository) {
		this.userAccountService = userAccountService;
		this.weatherDataSourceRepository = weatherDataSourceRepository;
		this.weatherLocationOverrideRepository = weatherLocationOverrideRepository;
		this.systemLogService = systemLogService;
		this.locationAccessLogService = locationAccessLogService;
		this.weatherAlertRepository = weatherAlertRepository;
	}

	@GetMapping
	public String adminHome() {
		return "admin/index";
	}

	@GetMapping("/users")
	public String users(Model model) {
		model.addAttribute("users", userAccountService.findAllUsers());
		return "admin/users";
	}

	@GetMapping("/users/{id}/edit")
	public String editUserForm(@PathVariable Long id, Model model) {
		User u = userAccountService.findById(id).orElseThrow();
		model.addAttribute("user", u);
		model.addAttribute("roles", Role.values());
		return "admin/user-edit";
	}

	@PostMapping("/users/{id}/edit")
	public String editUserSubmit(@PathVariable Long id, @RequestParam String email, @RequestParam Role role,
			@RequestParam(defaultValue = "false") boolean enabled,
			@RequestParam(required = false) String newPassword,
			RedirectAttributes ra) {
		try {
			userAccountService.adminUpdateUser(id, email.trim(), role, enabled, newPassword);
			ra.addFlashAttribute("msg", "User updated.");
		} catch (IllegalArgumentException ex) {
			ra.addFlashAttribute("error", ex.getMessage());
		}
		return "redirect:/admin/users";
	}

	@PostMapping("/users/{id}/delete")
	public String deleteUser(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails me,
			RedirectAttributes ra) {
		if (me.getId().equals(id)) {
			ra.addFlashAttribute("error", "You cannot delete your own account.");
			return "redirect:/admin/users";
		}
		userAccountService.deleteUser(id);
		ra.addFlashAttribute("msg", "User deleted.");
		return "redirect:/admin/users";
	}

	@GetMapping("/weather/sources")
	public String sources(Model model) {
		model.addAttribute("sources", weatherDataSourceRepository.findAll());
		return "admin/sources";
	}

	@PostMapping("/weather/sources/add")
	public String addSource(@RequestParam String name, @RequestParam(required = false) String baseUrl,
			@RequestParam(required = false) String description, RedirectAttributes ra) {
		WeatherDataSource s = new WeatherDataSource();
		s.setName(name.trim());
		s.setBaseUrl(baseUrl != null ? baseUrl.trim() : null);
		s.setDescription(description != null ? description.trim() : null);
		s.setActive(true);
		weatherDataSourceRepository.save(s);
		systemLogService.log(com.website.weather.model.SystemEventLog.Level.INFO, "Admin",
				"Added weather data source: " + s.getName());
		ra.addFlashAttribute("msg", "Source added.");
		return "redirect:/admin/weather/sources";
	}

	@PostMapping("/weather/sources/{id}/toggle")
	public String toggleSource(@PathVariable Long id, RedirectAttributes ra) {
		WeatherDataSource s = weatherDataSourceRepository.findById(id).orElseThrow();
		s.setActive(!s.isActive());
		weatherDataSourceRepository.save(s);
		ra.addFlashAttribute("msg", "Source updated.");
		return "redirect:/admin/weather/sources";
	}

	@PostMapping("/weather/sources/{id}/delete")
	public String deleteSource(@PathVariable Long id, RedirectAttributes ra) {
		weatherDataSourceRepository.deleteById(id);
		ra.addFlashAttribute("msg", "Source removed.");
		return "redirect:/admin/weather/sources";
	}

	@GetMapping("/weather/override")
	public String overrideForm(Model model) {
		model.addAttribute("overrides", weatherLocationOverrideRepository.findAll());
		return "admin/override";
	}

	@PostMapping("/weather/override")
	public String overrideSave(@RequestParam String cityKey,
			@RequestParam double temperatureC,
			@RequestParam String conditionMain,
			@RequestParam double windSpeedMs,
			@RequestParam int humidityPercent,
			@RequestParam double visibilityKm,
			@RequestParam(required = false) String iconCode,
			RedirectAttributes ra) {
		String key = CityKeys.normalize(cityKey);
		WeatherLocationOverride o = weatherLocationOverrideRepository.findByCityKey(key).orElse(new WeatherLocationOverride());
		o.setCityKey(key);
		o.setTemperatureC(temperatureC);
		o.setConditionMain(conditionMain.trim());
		o.setWindSpeedMs(windSpeedMs);
		o.setHumidityPercent(humidityPercent);
		o.setVisibilityKm(visibilityKm);
		o.setIconCode(iconCode != null && !iconCode.isBlank() ? iconCode.trim() : "02d");
		o.setUpdatedAt(Instant.now());
		weatherLocationOverrideRepository.save(o);
		systemLogService.log(com.website.weather.model.SystemEventLog.Level.INFO, "Admin",
				"Updated manual weather override for key: " + key);
		ra.addFlashAttribute("msg", "Override saved for \"" + key + "\".");
		return "redirect:/admin/weather/override";
	}

	@PostMapping("/weather/override/{id}/delete")
	public String overrideDelete(@PathVariable Long id, RedirectAttributes ra) {
		weatherLocationOverrideRepository.deleteById(id);
		ra.addFlashAttribute("msg", "Override removed.");
		return "redirect:/admin/weather/override";
	}

	@GetMapping("/monitoring")
	public String monitoring(Model model) {
		return "admin/monitoring";
	}

	@GetMapping("/logs")
	public String logs(Model model) {
		model.addAttribute("logs", systemLogService.recent(200));
		return "admin/logs";
	}

	@GetMapping("/reports")
	public String reports(Model model) {
		model.addAttribute("topCities", locationAccessLogService.topCities(15));
		model.addAttribute("topUsers", locationAccessLogService.topUsers(15));
		return "admin/reports";
	}

	@GetMapping("/alerts")
	public String alerts(Model model) {
		model.addAttribute("alerts", weatherAlertRepository.findAll());
		model.addAttribute("severities", WeatherAlert.Severity.values());
		return "admin/alerts";
	}

	@PostMapping("/alerts/add")
	public String alertAdd(@RequestParam(required = false) String cityKey, @RequestParam String title,
			@RequestParam String description, @RequestParam WeatherAlert.Severity severity, RedirectAttributes ra) {
		WeatherAlert a = new WeatherAlert();
		String ck = cityKey != null && !cityKey.isBlank() ? CityKeys.normalize(cityKey) : null;
		a.setCityKey(ck);
		a.setTitle(title.trim());
		a.setDescription(description.trim());
		a.setSeverity(severity);
		a.setActive(true);
		weatherAlertRepository.save(a);
		ra.addFlashAttribute("msg", "Alert created.");
		return "redirect:/admin/alerts";
	}

	@PostMapping("/alerts/{id}/toggle")
	public String alertToggle(@PathVariable Long id, RedirectAttributes ra) {
		WeatherAlert a = weatherAlertRepository.findById(id).orElseThrow();
		a.setActive(!a.isActive());
		weatherAlertRepository.save(a);
		ra.addFlashAttribute("msg", "Alert updated.");
		return "redirect:/admin/alerts";
	}
}
