package com.website.weather.web;

import com.website.weather.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

	@GetMapping("/")
	public String home(@AuthenticationPrincipal CustomUserDetails principal) {
		if (principal == null) {
			return "redirect:/login";
		}
		if (principal.isAdmin()) {
			return "redirect:/admin";
		}
		return "redirect:/dashboard";
	}
}
