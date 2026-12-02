package com.example.fleet.management.demo.common.health;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.fleet.management.demo.auth.model.Role;
import com.example.fleet.management.demo.common.exception.ConflictException;
import com.example.fleet.management.demo.common.exception.GlobalExceptionHandler;
import com.example.fleet.management.demo.common.exception.ResourceNotFoundException;
import com.example.fleet.management.demo.config.TimeConfig;
import com.example.fleet.management.demo.security.RestAccessDeniedHandler;
import com.example.fleet.management.demo.security.RestAuthenticationEntryPoint;
import com.example.fleet.management.demo.security.SecurityConfig;
import com.example.fleet.management.demo.security.UserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(controllers = {HealthController.class, HealthControllerTest.TestErrorController.class})
@Import({
	SecurityConfig.class,
	RestAuthenticationEntryPoint.class,
	RestAccessDeniedHandler.class,
	GlobalExceptionHandler.class,
	TimeConfig.class,
	HealthControllerTest.TestErrorController.class
})
class HealthControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private HealthService healthService;

	@MockitoBean
	private UserDetailsService userDetailsService;

	private static final UserPrincipal TEST_USER =
		new UserPrincipal(1L, "Test Manager", "test@fleet.local", "hash", Role.FLEET_MANAGER, true);

	@Test
	void getHealthReturnsOkWhenDatabaseIsUp() throws Exception {
		when(healthService.checkHealth()).thenReturn(new HealthResponse(
			"UP",
			"smart-fleet-backend",
			"UP",
			Instant.parse("2026-12-01T14:00:00Z"),
			"Backend and MySQL connection are healthy"
		));

		mockMvc.perform(get("/api/health"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("UP"))
			.andExpect(jsonPath("$.service").value("smart-fleet-backend"))
			.andExpect(jsonPath("$.database").value("UP"))
			.andExpect(jsonPath("$.timestamp").value("2026-12-01T14:00:00Z"));
	}

	@Test
	void getHealthReturnsServiceUnavailableWhenDatabaseIsDown() throws Exception {
		when(healthService.checkHealth()).thenReturn(new HealthResponse(
			"DOWN",
			"smart-fleet-backend",
			"DOWN",
			Instant.parse("2026-12-01T14:00:00Z"),
			"MySQL connection check failed"
		));

		mockMvc.perform(get("/api/health"))
			.andExpect(status().isServiceUnavailable())
			.andExpect(jsonPath("$.status").value("DOWN"))
			.andExpect(jsonPath("$.database").value("DOWN"));
	}

	@Test
	void validationErrorReturnsStandardApiErrorShape() throws Exception {
		mockMvc.perform(post("/api/test-errors/validate")
				.with(user(TEST_USER))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"\"}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.status").value(400))
			.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
			.andExpect(jsonPath("$.message").value("Request validation failed"))
			.andExpect(jsonPath("$.fieldErrors.name").exists())
			.andExpect(jsonPath("$.timestamp").exists());
	}

	@Test
	void notFoundReturnsStandardApiErrorShape() throws Exception {
		mockMvc.perform(get("/api/test-errors/not-found").with(user(TEST_USER)))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.status").value(404))
			.andExpect(jsonPath("$.code").value("NOT_FOUND"))
			.andExpect(jsonPath("$.message").value("Sample resource missing"))
			.andExpect(jsonPath("$.fieldErrors").isMap());
	}

	@Test
	void conflictReturnsStandardApiErrorShape() throws Exception {
		mockMvc.perform(get("/api/test-errors/conflict").with(user(TEST_USER)))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.status").value(409))
			.andExpect(jsonPath("$.code").value("CONFLICT"))
			.andExpect(jsonPath("$.message").value("Duplicate sample resource"));
	}

	@RestController
	@RequestMapping("/api/test-errors")
	static class TestErrorController {

		record SampleRequest(@NotBlank(message = "Name is required") String name) {
		}

		@PostMapping("/validate")
		void validate(@Valid @RequestBody SampleRequest request) {
		}

		@GetMapping("/not-found")
		void notFound() {
			throw new ResourceNotFoundException("Sample resource missing");
		}

		@GetMapping("/conflict")
		void conflict() {
			throw new ConflictException("Duplicate sample resource");
		}
	}
}
