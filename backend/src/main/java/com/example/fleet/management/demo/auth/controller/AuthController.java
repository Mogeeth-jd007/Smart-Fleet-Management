package com.example.fleet.management.demo.auth.controller;

import com.example.fleet.management.demo.auth.dto.AuthUserResponse;
import com.example.fleet.management.demo.auth.dto.LoginRequest;
import com.example.fleet.management.demo.auth.service.AuthService;
import com.example.fleet.management.demo.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for authentication session lifecycle.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/login")
	public ResponseEntity<AuthUserResponse> login(
		@Valid @RequestBody LoginRequest request,
		HttpServletRequest httpRequest,
		HttpServletResponse httpResponse
	) {
		return ResponseEntity.ok(authService.login(request, httpRequest, httpResponse));
	}

	@GetMapping("/me")
	public ResponseEntity<AuthUserResponse> me(@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(authService.getCurrentUser(principal));
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout(
		HttpServletRequest httpRequest,
		HttpServletResponse httpResponse
	) {
		authService.logout(httpRequest, httpResponse);
		return ResponseEntity.noContent().build();
	}
}
