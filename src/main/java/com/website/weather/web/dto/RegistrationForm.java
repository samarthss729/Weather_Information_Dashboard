package com.website.weather.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class RegistrationForm {

	@NotBlank(message = "Username is required")
	@Size(min = 3, max = 64, message = "Username must be 3–64 characters")
	private String username;

	@NotBlank(message = "Password is required")
	@Size(min = 8, max = 128, message = "Password must be at least 8 characters")
	private String password;

	@NotBlank(message = "Email is required")
	@Email(message = "Enter a valid email")
	@Size(max = 120)
	private String email;

	public String getUsername() {
		return username;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}
}
