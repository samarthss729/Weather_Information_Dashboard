package com.website.weather.web;

import com.website.weather.service.UserAccountService;
import com.website.weather.web.dto.RegistrationForm;
import jakarta.validation.Valid;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class AuthController {

	private final UserAccountService userAccountService;

	public AuthController(UserAccountService userAccountService) {
		this.userAccountService = userAccountService;
	}

	@GetMapping("/login")
	public String login() {
		return "login";
	}

	@GetMapping("/register")
	public String registerForm(Model model) {
		model.addAttribute("form", new RegistrationForm());
		return "register";
	}

	@PostMapping("/register")
	public String registerSubmit(@Valid @ModelAttribute("form") RegistrationForm form, BindingResult bindingResult) {
		if (bindingResult.hasErrors()) {
			return "register";
		}
		try {
			userAccountService.registerUser(form.getUsername(), form.getPassword(), form.getEmail());
			return "redirect:/login?registered";
		} catch (IllegalArgumentException ex) {
			bindingResult.reject("global", ex.getMessage());
			return "register";
		} catch (DataIntegrityViolationException ex) {
			bindingResult.reject("global", "That username or email is already registered.");
			return "register";
		} catch (DataAccessException ex) {
			bindingResult.reject("global",
					"Could not reach the database. Ensure MySQL is running on localhost:3306, database weatherdb exists or can be created, and user root / password match application.properties.");
			return "register";
		}
	}
}
