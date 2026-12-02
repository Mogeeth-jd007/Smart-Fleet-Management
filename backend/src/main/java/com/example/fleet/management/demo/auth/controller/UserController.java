package com.example.fleet.management.demo.auth.controller;

import com.example.fleet.management.demo.auth.dto.CreateUserRequest;
import com.example.fleet.management.demo.auth.dto.UserSummaryResponse;
import com.example.fleet.management.demo.auth.service.UserService;
import com.example.fleet.management.demo.common.response.PagedResponse;
import com.example.fleet.management.demo.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Administrator-only endpoints for managing user accounts and roles.
 */
@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

	private final UserService userService;

	public UserController(UserService userService) {
		this.userService = userService;
	}

	@GetMapping
	public ResponseEntity<PagedResponse<UserSummaryResponse>> listUsers(
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "20") int size
	) {
		return ResponseEntity.ok(userService.listUsers(page, size));
	}

	@PostMapping
	public ResponseEntity<UserSummaryResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(userService.createUser(request));
	}

	@PatchMapping("/{id}/deactivate")
	public ResponseEntity<UserSummaryResponse> deactivateUser(
		@PathVariable Long id,
		@AuthenticationPrincipal UserPrincipal principal
	) {
		return ResponseEntity.ok(userService.deactivateUser(id, principal.getId()));
	}
}
