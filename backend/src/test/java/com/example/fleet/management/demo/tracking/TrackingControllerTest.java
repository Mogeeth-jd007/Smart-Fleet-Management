package com.example.fleet.management.demo.tracking;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.fleet.management.demo.auth.model.Role;
import com.example.fleet.management.demo.common.exception.GlobalExceptionHandler;
import com.example.fleet.management.demo.common.exception.ResourceNotFoundException;
import com.example.fleet.management.demo.common.response.PagedResponse;
import com.example.fleet.management.demo.config.TimeConfig;
import com.example.fleet.management.demo.security.RestAccessDeniedHandler;
import com.example.fleet.management.demo.security.RestAuthenticationEntryPoint;
import com.example.fleet.management.demo.security.SecurityConfig;
import com.example.fleet.management.demo.security.UserPrincipal;
import com.example.fleet.management.demo.tracking.controller.TrackingController;
import com.example.fleet.management.demo.tracking.dto.GpsLocationResponse;
import com.example.fleet.management.demo.tracking.dto.LatestVehicleLocationResponse;
import com.example.fleet.management.demo.tracking.model.LocationSource;
import com.example.fleet.management.demo.tracking.model.TrackingStatus;
import com.example.fleet.management.demo.tracking.service.TrackingService;
import com.example.fleet.management.demo.vehicle.model.VehicleStatus;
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

@WebMvcTest(controllers = TrackingController.class)
@Import({
	SecurityConfig.class,
	RestAuthenticationEntryPoint.class,
	RestAccessDeniedHandler.class,
	GlobalExceptionHandler.class,
	TimeConfig.class
})
class TrackingControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private TrackingService trackingService;

	@MockitoBean
	private UserDetailsService userDetailsService;

	private static final UserPrincipal MANAGER =
		new UserPrincipal(2L, "Fleet Manager", "manager@fleet.local", "hash", Role.FLEET_MANAGER, true);

	@Test
	void latestWithoutSessionReturnsUnauthorized() throws Exception {
		mockMvc.perform(get("/api/tracking/latest"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	void ingestLocationRejectsOutOfRangeCoordinatesAndNegativeSpeed() throws Exception {
		mockMvc.perform(post("/api/tracking/locations")
				.with(user(MANAGER))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "vehicleId": 1,
					  "latitude": 95.0,
					  "longitude": -200.0,
					  "speedKph": -5
					}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
			.andExpect(jsonPath("$.fieldErrors.latitude").exists())
			.andExpect(jsonPath("$.fieldErrors.longitude").exists())
			.andExpect(jsonPath("$.fieldErrors.speedKph").exists());
	}

	@Test
	void ingestAndFetchLatestAndHistorySucceed() throws Exception {
		Instant now = Instant.parse("2026-12-02T10:00:00Z");
		when(trackingService.ingestLocation(any())).thenReturn(new GpsLocationResponse(
			10L, 1L, new BigDecimal("13.082700"), new BigDecimal("80.270700"),
			new BigDecimal("42.50"), now, LocationSource.SIMULATED, now
		));
		when(trackingService.getLatestLocations()).thenReturn(List.of(
			new LatestVehicleLocationResponse(
				1L, "TN09AB1234", "TRUCK", VehicleStatus.ON_DELIVERY,
				true, new BigDecimal("13.082700"), new BigDecimal("80.270700"),
				new BigDecimal("42.50"), now, now, false,
				TrackingStatus.MOVING, LocationSource.SIMULATED, 120L
			)
		));
		when(trackingService.getVehicleHistory(1L, 0, 20)).thenReturn(new PagedResponse<>(
			List.of(new GpsLocationResponse(
				10L, 1L, new BigDecimal("13.082700"), new BigDecimal("80.270700"),
				new BigDecimal("42.50"), now, LocationSource.SIMULATED, now
			)),
			0, 20, 1
		));

		mockMvc.perform(post("/api/tracking/locations")
				.with(user(MANAGER))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "vehicleId": 1,
					  "latitude": 13.0827,
					  "longitude": 80.2707,
					  "speedKph": 42.5,
					  "source": "SIMULATED"
					}
					"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.source").value("SIMULATED"));

		mockMvc.perform(get("/api/tracking/latest").with(user(MANAGER)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].trackingStatus").value("MOVING"))
			.andExpect(jsonPath("$[0].registrationNumber").value("TN09AB1234"));

		mockMvc.perform(get("/api/tracking/vehicles/1/history").with(user(MANAGER)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.items[0].id").value(10))
			.andExpect(jsonPath("$.totalElements").value(1));
	}

	@Test
	void unknownVehicleHistoryReturnsNotFound() throws Exception {
		when(trackingService.getVehicleHistory(99L, 0, 20))
			.thenThrow(new ResourceNotFoundException("Vehicle not found"));

		mockMvc.perform(get("/api/tracking/vehicles/99/history").with(user(MANAGER)))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}
}
