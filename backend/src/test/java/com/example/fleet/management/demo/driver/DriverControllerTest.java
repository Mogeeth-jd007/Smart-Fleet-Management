package com.example.fleet.management.demo.driver;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.fleet.management.demo.auth.model.Role;
import com.example.fleet.management.demo.common.exception.ConflictException;
import com.example.fleet.management.demo.common.exception.GlobalExceptionHandler;
import com.example.fleet.management.demo.common.exception.ResourceNotFoundException;
import com.example.fleet.management.demo.common.response.PagedResponse;
import com.example.fleet.management.demo.config.TimeConfig;
import com.example.fleet.management.demo.driver.controller.DriverController;
import com.example.fleet.management.demo.driver.dto.DriverResponse;
import com.example.fleet.management.demo.driver.service.DriverService;
import com.example.fleet.management.demo.security.RestAccessDeniedHandler;
import com.example.fleet.management.demo.security.RestAuthenticationEntryPoint;
import com.example.fleet.management.demo.security.SecurityConfig;
import com.example.fleet.management.demo.security.UserPrincipal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = DriverController.class)
@Import({
	SecurityConfig.class,
	RestAuthenticationEntryPoint.class,
	RestAccessDeniedHandler.class,
	GlobalExceptionHandler.class,
	TimeConfig.class
})
class DriverControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private DriverService driverService;

	@MockitoBean
	private UserDetailsService userDetailsService;

	private static final UserPrincipal MANAGER =
		new UserPrincipal(2L, "Fleet Manager", "manager@fleet.local", "hash", Role.FLEET_MANAGER, true);

	private static DriverResponse sampleDriver(Long id, boolean active, boolean expired) {
		Instant now = Instant.parse("2026-12-02T05:00:00Z");
		return new DriverResponse(
			id,
			"Ravi Kumar",
			"+919876543210",
			"TN0920250001234",
			expired ? LocalDate.of(2025, 1, 1) : LocalDate.of(2028, 12, 31),
			expired,
			active && !expired,
			active,
			now,
			now
		);
	}

	@Test
	void listDriversWithoutSessionReturnsUnauthorized() throws Exception {
		mockMvc.perform(get("/api/drivers"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	void listDriversReturnsPagedResultForFleetManager() throws Exception {
		when(driverService.listDrivers("Ravi", true, null, 0, 20))
			.thenReturn(new PagedResponse<>(List.of(sampleDriver(1L, true, false)), 0, 20, 1));

		mockMvc.perform(get("/api/drivers")
				.param("search", "Ravi")
				.param("active", "true")
				.with(user(MANAGER)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.items[0].fullName").value("Ravi Kumar"))
			.andExpect(jsonPath("$.items[0].eligibleForAssignment").value(true));
	}

	@Test
	void createDriverRejectsInvalidFields() throws Exception {
		mockMvc.perform(post("/api/drivers")
				.with(user(MANAGER))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "fullName": "",
					  "phone": "abc",
					  "licenceNumber": "",
					  "licenceExpiryDate": null
					}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
			.andExpect(jsonPath("$.fieldErrors.fullName").exists())
			.andExpect(jsonPath("$.fieldErrors.phone").exists())
			.andExpect(jsonPath("$.fieldErrors.licenceNumber").exists())
			.andExpect(jsonPath("$.fieldErrors.licenceExpiryDate").exists());
	}

	@Test
	void createDriverDuplicateLicenceReturnsConflict() throws Exception {
		when(driverService.createDriver(any()))
			.thenThrow(new ConflictException("A driver with this licence number already exists"));

		mockMvc.perform(post("/api/drivers")
				.with(user(MANAGER))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "fullName": "Ravi Kumar",
					  "phone": "+91 9876543210",
					  "licenceNumber": "TN0920250001234",
					  "licenceExpiryDate": "2028-12-31"
					}
					"""))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("CONFLICT"));
	}

	@Test
	void createGetUpdateAndDeactivateDriverSucceed() throws Exception {
		when(driverService.createDriver(any())).thenReturn(sampleDriver(1L, true, false));
		when(driverService.getDriver(1L)).thenReturn(sampleDriver(1L, true, false));
		when(driverService.updateDriver(eq(1L), any())).thenReturn(sampleDriver(1L, true, false));
		when(driverService.deactivateDriver(1L)).thenReturn(sampleDriver(1L, false, false));

		mockMvc.perform(post("/api/drivers")
				.with(user(MANAGER))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "fullName": "Ravi Kumar",
					  "phone": "+919876543210",
					  "licenceNumber": "TN0920250001234",
					  "licenceExpiryDate": "2028-12-31"
					}
					"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.id").value(1));

		mockMvc.perform(get("/api/drivers/1").with(user(MANAGER)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.licenceNumber").value("TN0920250001234"));

		mockMvc.perform(put("/api/drivers/1")
				.with(user(MANAGER))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "fullName": "Ravi Kumar",
					  "phone": "+919876543210",
					  "licenceNumber": "TN0920250001234",
					  "licenceExpiryDate": "2028-12-31"
					}
					"""))
			.andExpect(status().isOk());

		mockMvc.perform(patch("/api/drivers/1/deactivate").with(user(MANAGER)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.active").value(false))
			.andExpect(jsonPath("$.eligibleForAssignment").value(false));
	}

	@Test
	void getMissingDriverReturnsNotFound() throws Exception {
		when(driverService.getDriver(99L)).thenThrow(new ResourceNotFoundException("Driver not found"));

		mockMvc.perform(get("/api/drivers/99").with(user(MANAGER)))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}
}
