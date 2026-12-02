package com.example.fleet.management.demo.auth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.fleet.management.demo.auth.controller.UserController;
import com.example.fleet.management.demo.auth.dto.UserSummaryResponse;
import com.example.fleet.management.demo.auth.model.Role;
import com.example.fleet.management.demo.auth.service.UserService;
import com.example.fleet.management.demo.common.exception.ConflictException;
import com.example.fleet.management.demo.common.exception.GlobalExceptionHandler;
import com.example.fleet.management.demo.common.response.PagedResponse;
import com.example.fleet.management.demo.config.TimeConfig;
import com.example.fleet.management.demo.security.RestAccessDeniedHandler;
import com.example.fleet.management.demo.security.RestAuthenticationEntryPoint;
import com.example.fleet.management.demo.security.SecurityConfig;
import com.example.fleet.management.demo.security.UserPrincipal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = UserController.class)
@Import({
	SecurityConfig.class,
	RestAuthenticationEntryPoint.class,
	RestAccessDeniedHandler.class,
	GlobalExceptionHandler.class,
	TimeConfig.class
})
class UserControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private UserService userService;

	@MockitoBean
	private UserDetailsService userDetailsService;

	private static final UserPrincipal ADMIN_PRINCIPAL =
		new UserPrincipal(1L, "Admin", "admin@fleet.local", "hash", Role.ADMIN, true);

	private static final UserPrincipal MANAGER_PRINCIPAL =
		new UserPrincipal(2L, "Manager", "manager@fleet.local", "hash", Role.FLEET_MANAGER, true);

	@Test
	void listUsersUnauthenticatedReturnsUnauthorized() throws Exception {
		mockMvc.perform(get("/api/users"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	void listUsersAsFleetManagerReturnsForbidden() throws Exception {
		mockMvc.perform(get("/api/users").with(user(MANAGER_PRINCIPAL)))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.status").value(403))
			.andExpect(jsonPath("$.code").value("FORBIDDEN"));
	}

	@Test
	void listUsersAsAdminReturnsPagedUsers() throws Exception {
		Instant now = Instant.parse("2026-12-01T14:00:00Z");
		when(userService.listUsers(0, 20)).thenReturn(new PagedResponse<>(
			List.of(new UserSummaryResponse(2L, "Manager", "manager@fleet.local", Role.FLEET_MANAGER, true, now, now)),
			0,
			20,
			1
		));

		mockMvc.perform(get("/api/users").with(user(ADMIN_PRINCIPAL)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.items[0].email").value("manager@fleet.local"))
			.andExpect(jsonPath("$.totalElements").value(1));
	}

	@Test
	void createUserAsFleetManagerReturnsForbidden() throws Exception {
		mockMvc.perform(post("/api/users")
				.with(user(MANAGER_PRINCIPAL))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"New User\",\"email\":\"new@fleet.local\",\"password\":\"Password123\",\"role\":\"FLEET_MANAGER\"}"))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.code").value("FORBIDDEN"));
	}

	@Test
	void createUserAsAdminReturnsCreated() throws Exception {
		Instant now = Instant.parse("2026-12-01T14:00:00Z");
		when(userService.createUser(any())).thenReturn(
			new UserSummaryResponse(3L, "New User", "new@fleet.local", Role.FLEET_MANAGER, true, now, now)
		);

		mockMvc.perform(post("/api/users")
				.with(user(ADMIN_PRINCIPAL))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"New User\",\"email\":\"new@fleet.local\",\"password\":\"Password123\",\"role\":\"FLEET_MANAGER\"}"))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.id").value(3))
			.andExpect(jsonPath("$.role").value("FLEET_MANAGER"))
			.andExpect(jsonPath("$.active").value(true));
	}

	@Test
	void createUserDuplicateEmailReturnsConflict() throws Exception {
		when(userService.createUser(any()))
			.thenThrow(new ConflictException("A user with this email already exists"));

		mockMvc.perform(post("/api/users")
				.with(user(ADMIN_PRINCIPAL))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Dup\",\"email\":\"dup@fleet.local\",\"password\":\"Password123\",\"role\":\"FLEET_MANAGER\"}"))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("CONFLICT"));
	}

	@Test
	void deactivateUserAsAdminReturnsUpdatedUser() throws Exception {
		Instant now = Instant.parse("2026-12-01T14:00:00Z");
		when(userService.deactivateUser(eq(2L), eq(1L))).thenReturn(
			new UserSummaryResponse(2L, "Manager", "manager@fleet.local", Role.FLEET_MANAGER, false, now, now)
		);

		mockMvc.perform(patch("/api/users/2/deactivate").with(user(ADMIN_PRINCIPAL)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.active").value(false));
	}
}
