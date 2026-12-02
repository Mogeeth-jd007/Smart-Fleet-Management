package com.example.fleet.management.demo.vehicle;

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
import com.example.fleet.management.demo.security.RestAccessDeniedHandler;
import com.example.fleet.management.demo.security.RestAuthenticationEntryPoint;
import com.example.fleet.management.demo.security.SecurityConfig;
import com.example.fleet.management.demo.security.UserPrincipal;
import com.example.fleet.management.demo.vehicle.controller.VehicleController;
import com.example.fleet.management.demo.vehicle.dto.VehicleResponse;
import com.example.fleet.management.demo.vehicle.model.VehicleStatus;
import com.example.fleet.management.demo.vehicle.service.VehicleService;
import java.math.BigDecimal;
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

@WebMvcTest(controllers = VehicleController.class)
@Import({
	SecurityConfig.class,
	RestAuthenticationEntryPoint.class,
	RestAccessDeniedHandler.class,
	GlobalExceptionHandler.class,
	TimeConfig.class
})
class VehicleControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private VehicleService vehicleService;

	@MockitoBean
	private UserDetailsService userDetailsService;

	private static final UserPrincipal MANAGER =
		new UserPrincipal(2L, "Fleet Manager", "manager@fleet.local", "hash", Role.FLEET_MANAGER, true);

	private static VehicleResponse sampleVehicle(Long id, VehicleStatus status, boolean active) {
		Instant now = Instant.parse("2026-12-02T05:00:00Z");
		return new VehicleResponse(
			id,
			"TN09AB1234",
			"TRUCK",
			"Tata",
			"Prima",
			new BigDecimal("2000"),
			new BigDecimal("25000"),
			status,
			active,
			now,
			now
		);
	}

	@Test
	void listVehiclesWithoutSessionReturnsUnauthorized() throws Exception {
		mockMvc.perform(get("/api/vehicles"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	void listVehiclesReturnsPagedResultForFleetManager() throws Exception {
		when(vehicleService.listVehicles("TN09", VehicleStatus.AVAILABLE, "TRUCK", true, 0, 20))
			.thenReturn(new PagedResponse<>(List.of(sampleVehicle(1L, VehicleStatus.AVAILABLE, true)), 0, 20, 1));

		mockMvc.perform(get("/api/vehicles")
				.param("search", "TN09")
				.param("status", "AVAILABLE")
				.param("vehicleType", "TRUCK")
				.param("active", "true")
				.with(user(MANAGER)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.items[0].registrationNumber").value("TN09AB1234"))
			.andExpect(jsonPath("$.totalElements").value(1));
	}

	@Test
	void createVehicleRejectsNonPositiveCapacityAndNegativeOdometer() throws Exception {
		mockMvc.perform(post("/api/vehicles")
				.with(user(MANAGER))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "registrationNumber": "TN09AB1234",
					  "vehicleType": "TRUCK",
					  "make": "Tata",
					  "model": "Prima",
					  "capacityKg": 0,
					  "currentOdometerKm": -10
					}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
			.andExpect(jsonPath("$.fieldErrors.capacityKg").exists())
			.andExpect(jsonPath("$.fieldErrors.currentOdometerKm").exists());
	}

	@Test
	void createVehicleDuplicateRegistrationReturnsConflict() throws Exception {
		when(vehicleService.createVehicle(any()))
			.thenThrow(new ConflictException("A vehicle with this registration number already exists"));

		mockMvc.perform(post("/api/vehicles")
				.with(user(MANAGER))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "registrationNumber": "TN09AB1234",
					  "vehicleType": "TRUCK",
					  "make": "Tata",
					  "model": "Prima",
					  "capacityKg": 2000,
					  "currentOdometerKm": 25000
					}
					"""))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("CONFLICT"));
	}

	@Test
	void createGetUpdateAndDeactivateVehicleSucceed() throws Exception {
		when(vehicleService.createVehicle(any())).thenReturn(sampleVehicle(1L, VehicleStatus.AVAILABLE, true));
		when(vehicleService.getVehicle(1L)).thenReturn(sampleVehicle(1L, VehicleStatus.AVAILABLE, true));
		when(vehicleService.updateVehicle(eq(1L), any()))
			.thenReturn(sampleVehicle(1L, VehicleStatus.UNDER_MAINTENANCE, true));
		when(vehicleService.deactivateVehicle(1L))
			.thenReturn(sampleVehicle(1L, VehicleStatus.INACTIVE, false));

		mockMvc.perform(post("/api/vehicles")
				.with(user(MANAGER))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "registrationNumber": "TN09AB1234",
					  "vehicleType": "TRUCK",
					  "make": "Tata",
					  "model": "Prima",
					  "capacityKg": 2000,
					  "currentOdometerKm": 25000
					}
					"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.status").value("AVAILABLE"));

		mockMvc.perform(get("/api/vehicles/1").with(user(MANAGER)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(1));

		mockMvc.perform(put("/api/vehicles/1")
				.with(user(MANAGER))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "registrationNumber": "TN09AB1234",
					  "vehicleType": "TRUCK",
					  "make": "Tata",
					  "model": "Prima",
					  "capacityKg": 2000,
					  "currentOdometerKm": 25000,
					  "status": "UNDER_MAINTENANCE"
					}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("UNDER_MAINTENANCE"));

		mockMvc.perform(patch("/api/vehicles/1/deactivate").with(user(MANAGER)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.active").value(false))
			.andExpect(jsonPath("$.status").value("INACTIVE"));
	}

	@Test
	void getMissingVehicleReturnsNotFound() throws Exception {
		when(vehicleService.getVehicle(99L)).thenThrow(new ResourceNotFoundException("Vehicle not found"));

		mockMvc.perform(get("/api/vehicles/99").with(user(MANAGER)))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}
}
