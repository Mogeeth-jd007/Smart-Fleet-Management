package com.example.fleet.management.demo.fuel;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.fleet.management.demo.auth.model.Role;
import com.example.fleet.management.demo.common.exception.BusinessValidationException;
import com.example.fleet.management.demo.common.exception.GlobalExceptionHandler;
import com.example.fleet.management.demo.common.response.PagedResponse;
import com.example.fleet.management.demo.config.TimeConfig;
import com.example.fleet.management.demo.fuel.controller.FuelController;
import com.example.fleet.management.demo.fuel.dto.FuelRecordResponse;
import com.example.fleet.management.demo.fuel.dto.VehicleFuelSummaryResponse;
import com.example.fleet.management.demo.fuel.service.FuelService;
import com.example.fleet.management.demo.security.RestAccessDeniedHandler;
import com.example.fleet.management.demo.security.RestAuthenticationEntryPoint;
import com.example.fleet.management.demo.security.SecurityConfig;
import com.example.fleet.management.demo.security.UserPrincipal;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = FuelController.class)
@Import({
	SecurityConfig.class,
	RestAuthenticationEntryPoint.class,
	RestAccessDeniedHandler.class,
	GlobalExceptionHandler.class,
	TimeConfig.class
})
class FuelControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private FuelService fuelService;

	@MockitoBean
	private UserDetailsService userDetailsService;

	private static final UserPrincipal MANAGER =
		new UserPrincipal(2L, "Fleet Manager", "manager@fleet.local", "hash", Role.FLEET_MANAGER, true);

	@Test
	void listFuelRecordsWithoutSessionReturnsUnauthorized() throws Exception {
		mockMvc.perform(get("/api/fuel-records"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	void createFuelRecordRejectsInvalidLitresAndNegativeCost() throws Exception {
		mockMvc.perform(post("/api/fuel-records")
				.with(user(MANAGER))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "vehicleId": 1,
					  "recordedAt": "2026-12-02T09:00:00Z",
					  "odometerKm": -10,
					  "fuelLitres": 0,
					  "totalCost": -50
					}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
			.andExpect(jsonPath("$.fieldErrors.odometerKm").exists())
			.andExpect(jsonPath("$.fieldErrors.fuelLitres").exists())
			.andExpect(jsonPath("$.fieldErrors.totalCost").exists());
	}

	@Test
	void createFuelRecordRejectsDecreasingOdometerFromService() throws Exception {
		when(fuelService.createFuelRecord(any(), eq(2L)))
			.thenThrow(new BusinessValidationException(
				"Odometer reading cannot be lower than the latest accepted reading",
				Map.of("odometerKm", "Must be at least 10500.00 km")
			));

		mockMvc.perform(post("/api/fuel-records")
				.with(user(MANAGER))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "vehicleId": 1,
					  "recordedAt": "2026-12-02T09:00:00Z",
					  "odometerKm": 10000,
					  "fuelLitres": 20,
					  "totalCost": 2000
					}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.fieldErrors.odometerKm").exists());
	}

	@Test
	void createListAndSummaryEndpointsSucceed() throws Exception {
		Instant now = Instant.parse("2026-12-02T09:00:00Z");
		FuelRecordResponse rec = new FuelRecordResponse(
			10L, 1L, "TN09AB1234", now,
			new BigDecimal("10600.00"), new BigDecimal("50.00"), new BigDecimal("4800.00"),
			"INR", 2L, now
		);
		when(fuelService.createFuelRecord(any(), eq(2L))).thenReturn(rec);
		when(fuelService.listFuelRecords(1L, "2026-12-01", "2026-12-02", 0, 20))
			.thenReturn(new PagedResponse<>(List.of(rec), 0, 20, 1));
		when(fuelService.getVehicleFuelSummary(1L, "2026-12-01", "2026-12-02"))
			.thenReturn(new VehicleFuelSummaryResponse(
				1L, "TN09AB1234", 2,
				new BigDecimal("90.00"), new BigDecimal("8800.00"), "INR",
				new BigDecimal("10000.00"), new BigDecimal("10600.00"), new BigDecimal("600.00"),
				true, new BigDecimal("12.00"), new BigDecimal("8.00"),
				"Interval calculated"
			));

		mockMvc.perform(post("/api/fuel-records")
				.with(user(MANAGER))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "vehicleId": 1,
					  "recordedAt": "2026-12-02T09:00:00Z",
					  "odometerKm": 10600,
					  "fuelLitres": 50,
					  "totalCost": 4800
					}
					"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.currency").value("INR"));

		mockMvc.perform(get("/api/fuel-records")
				.param("vehicleId", "1")
				.param("dateFrom", "2026-12-01")
				.param("dateTo", "2026-12-02")
				.with(user(MANAGER)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.items[0].vehicleRegistrationNumber").value("TN09AB1234"));

		mockMvc.perform(get("/api/vehicles/1/fuel-summary")
				.param("dateFrom", "2026-12-01")
				.param("dateTo", "2026-12-02")
				.with(user(MANAGER)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.mileageAvailable").value(true))
			.andExpect(jsonPath("$.mileageKmPerLitre").value(12.0))
			.andExpect(jsonPath("$.costPerKm").value(8.0));
	}
}
