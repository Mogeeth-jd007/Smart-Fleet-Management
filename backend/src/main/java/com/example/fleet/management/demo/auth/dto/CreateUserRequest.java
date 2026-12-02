package com.example.fleet.management.demo.auth.dto;

import com.example.fleet.management.demo.auth.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request payload for ADMIN user creation (POST /api/users).
 */
public record CreateUserRequest(
	@NotBlank(message = "Name is required")
	@Size(max = 120, message = "Name must be at most 120 characters")
	String name,

	@NotBlank(message = "Email is required")
	@Email(message = "Email must be valid")
	@Size(max = 190, message = "Email must be at most 190 characters")
	String email,

	@NotBlank(message = "Password is required")
	@Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
	String password,

	@NotNull(message = "Role is required")
	Role role
) {
}
