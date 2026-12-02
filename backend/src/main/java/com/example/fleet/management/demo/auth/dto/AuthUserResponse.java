package com.example.fleet.management.demo.auth.dto;

import com.example.fleet.management.demo.auth.model.Role;

/**
 * Authenticated session user profile returned by /api/auth/login and /api/auth/me.
 */
public record AuthUserResponse(
	Long id,
	String name,
	String email,
	Role role
) {
}
