package com.example.fleet.management.demo.auth.dto;

import com.example.fleet.management.demo.auth.model.Role;
import com.example.fleet.management.demo.auth.model.User;
import java.time.Instant;

/**
 * User summary representation returned by ADMIN user management endpoints.
 */
public record UserSummaryResponse(
	Long id,
	String name,
	String email,
	Role role,
	boolean active,
	Instant createdAt,
	Instant updatedAt
) {
	public static UserSummaryResponse from(User user) {
		return new UserSummaryResponse(
			user.getId(),
			user.getName(),
			user.getEmail(),
			user.getRole(),
			user.isActive(),
			user.getCreatedAt(),
			user.getUpdatedAt()
		);
	}
}
