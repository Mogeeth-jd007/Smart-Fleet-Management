package com.example.fleet.management.demo.auth.service;

import com.example.fleet.management.demo.auth.dto.AuthUserResponse;
import com.example.fleet.management.demo.auth.dto.LoginRequest;
import com.example.fleet.management.demo.auth.model.User;
import com.example.fleet.management.demo.common.exception.UnauthorizedException;
import com.example.fleet.management.demo.security.UserPrincipal;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;

/**
 * Handles session-based login, logout, and current-user profile resolution.
 */
@Service
public class AuthService {

	private final AuthenticationManager authenticationManager;
	private final SecurityContextRepository securityContextRepository;
	private final SecurityContextHolderStrategy securityContextHolderStrategy =
		SecurityContextHolder.getContextHolderStrategy();

	public AuthService(
		AuthenticationManager authenticationManager,
		SecurityContextRepository securityContextRepository
	) {
		this.authenticationManager = authenticationManager;
		this.securityContextRepository = securityContextRepository;
	}

	public AuthUserResponse login(
		LoginRequest request,
		HttpServletRequest httpRequest,
		HttpServletResponse httpResponse
	) {
		String normalizedEmail = User.normalizeEmail(request.email());
		Authentication authentication;
		try {
			authentication = authenticationManager.authenticate(
				new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
			);
		} catch (AuthenticationException ex) {
			// Generic message avoids disclosing whether email or password was invalid.
			throw new UnauthorizedException("Invalid email or password");
		}

		SecurityContext context = securityContextHolderStrategy.createEmptyContext();
		context.setAuthentication(authentication);
		securityContextHolderStrategy.setContext(context);
		securityContextRepository.saveContext(context, httpRequest, httpResponse);

		UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
		return toAuthUserResponse(principal);
	}

	public void logout(HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
		HttpSession session = httpRequest.getSession(false);
		if (session != null) {
			session.invalidate();
		}
		securityContextHolderStrategy.clearContext();

		Cookie expiredCookie = new Cookie("JSESSIONID", "");
		expiredCookie.setPath("/");
		expiredCookie.setHttpOnly(true);
		expiredCookie.setMaxAge(0);
		httpResponse.addCookie(expiredCookie);
	}

	public AuthUserResponse getCurrentUser(UserPrincipal principal) {
		if (principal == null) {
			throw new UnauthorizedException("Authentication is required");
		}
		return toAuthUserResponse(principal);
	}

	private AuthUserResponse toAuthUserResponse(UserPrincipal principal) {
		return new AuthUserResponse(
			principal.getId(),
			principal.getName(),
			principal.getEmail(),
			principal.getRole()
		);
	}
}
