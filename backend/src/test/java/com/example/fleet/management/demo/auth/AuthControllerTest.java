package com.example.fleet.management.demo.auth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.fleet.management.demo.auth.controller.AuthController;
import com.example.fleet.management.demo.auth.dto.AuthUserResponse;
import com.example.fleet.management.demo.auth.model.Role;
import com.example.fleet.management.demo.auth.service.AuthService;
import com.example.fleet.management.demo.common.exception.GlobalExceptionHandler;
import com.example.fleet.management.demo.common.exception.UnauthorizedException;
import com.example.fleet.management.demo.config.TimeConfig;
import com.example.fleet.management.demo.security.RestAccessDeniedHandler;
import com.example.fleet.management.demo.security.RestAuthenticationEntryPoint;
import com.example.fleet.management.demo.security.SecurityConfig;
import com.example.fleet.management.demo.security.UserPrincipal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = AuthController.class)
@Import({
	SecurityConfig.class,
	RestAuthenticationEntryPoint.class,
	RestAccessDeniedHandler.class,
	GlobalExceptionHandler.class,
	TimeConfig.class
})
class AuthControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AuthService authService;

	@MockitoBean
	private UserDetailsService userDetailsService;

	@Test
	void loginWithValidCredentialsReturnsUserProfile() throws Exception {
		when(authService.login(any(), any(), any())).thenReturn(
			new AuthUserResponse(1L, "Fleet Manager", "manager@fleet.local", Role.FLEET_MANAGER)
		);

		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"manager@fleet.local\",\"password\":\"Secret123!\"}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(1))
			.andExpect(jsonPath("$.name").value("Fleet Manager"))
			.andExpect(jsonPath("$.email").value("manager@fleet.local"))
			.andExpect(jsonPath("$.role").value("FLEET_MANAGER"));
	}

	@Test
	void loginWithInvalidCredentialsReturnsUnauthorizedWithoutDetails() throws Exception {
		when(authService.login(any(), any(), any()))
			.thenThrow(new UnauthorizedException("Invalid email or password"));

		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"manager@fleet.local\",\"password\":\"wrong\"}"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.status").value(401))
			.andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
			.andExpect(jsonPath("$.message").value("Invalid email or password"));
	}

	@Test
	void loginWithBlankFieldsReturnsValidationError() throws Exception {
		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"\",\"password\":\"\"}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
			.andExpect(jsonPath("$.fieldErrors.email").exists())
			.andExpect(jsonPath("$.fieldErrors.password").exists());
	}

	@Test
	void meWithoutSessionReturnsUnauthorized() throws Exception {
		mockMvc.perform(get("/api/auth/me"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.status").value(401))
			.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	void meWithAuthenticatedPrincipalReturnsProfile() throws Exception {
		UserPrincipal principal = new UserPrincipal(
			2L, "Admin User", "admin@fleet.local", "hashed", Role.ADMIN, true
		);
		when(authService.getCurrentUser(any())).thenReturn(
			new AuthUserResponse(2L, "Admin User", "admin@fleet.local", Role.ADMIN)
		);

		mockMvc.perform(get("/api/auth/me").with(user(principal)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(2))
			.andExpect(jsonPath("$.role").value("ADMIN"));
	}

	@Test
	void logoutReturnsNoContent() throws Exception {
		mockMvc.perform(post("/api/auth/logout"))
			.andExpect(status().isNoContent());
	}
}
