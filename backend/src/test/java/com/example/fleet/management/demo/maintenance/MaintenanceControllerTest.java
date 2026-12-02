package com.example.fleet.management.demo.maintenance;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.fleet.management.demo.auth.model.Role;
import com.example.fleet.management.demo.common.exception.GlobalExceptionHandler;
import com.example.fleet.management.demo.common.response.PagedResponse;
import com.example.fleet.management.demo.config.TimeConfig;
import com.example.fleet.management.demo.maintenance.controller.MaintenanceController;
import com.example.fleet.management.demo.maintenance.dto.MaintenanceRecordResponse;
import com.example.fleet.management.demo.maintenance.dto.VehicleMaintenanceOverviewResponse;
import com.example.fleet.management.demo.maintenance.model.ServiceDueStatus;
import com.example.fleet.management.demo.maintenance.service.MaintenanceService;
import com.example.fleet.management.demo.security.RestAccessDeniedHandler;
import com.example.fleet.management.demo.security.RestAuthenticationEntryPoint;
import com.example.fleet.management.demo.security.SecurityConfig;
import com.example.fleet.management.demo.security.UserPrincipal;
import com.example.fleet.management.demo.vehicle.model.VehicleStatus;
import java.math.BigDecimal;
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

@WebMvcTest(controllers = MaintenanceController.class)
@Import({
	SecurityConfig.class,
	RestAuthenticationEntryPoint.class,
	RestAccessDeniedHandler.class,
	GlobalExceptionHandler.class,
	TimeConfig.class
})
class MaintenanceControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private MaintenanceService maintenanceService;

	@MockitoBean
	private UserDetailsService userDetailsService;

	private static final UserPrincipal MANAGER =
		new UserPrincipal(2L, "Fleet Manager", "manager@fleet.local", "hash", Role.FLEET_MANAGER, true);

	@Test
	void overviewWithoutSessionReturnsUnauthorized() throws Exception {
		mockMvc.perform(get("/api/maintenance/overview"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	void createMaintenanceRecordRejectsInvalidIntervalAndNegativeCost() throws Exception {
		mockMvc.perform(post("/api/maintenance-records")
				.with(user(MANAGER))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "vehicleId": 1,
					  "serviceDate": "2026-12-01",
					  "odometerAtServiceKm": -5,
					  "description": "",
					  "cost": -100,
					  "serviceIntervalKm": 0
					}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
			.andExpect(jsonPath("$.fieldErrors.odometerAtServiceKm").exists())
			.andExpect(jsonPath("$.fieldErrors.description").exists())
			.andExpect(jsonPath("$.fieldErrors.cost").exists())
			.andExpect(jsonPath("$.fieldErrors.serviceIntervalKm").exists());
	}

	@Test
	void createListAndOverviewEndpointsSucceed() throws Exception {
		Instant now = Instant.parse("2026-12-02T09:00:00Z");
		MaintenanceRecordResponse rec = new MaintenanceRecordResponse(
			10L, 1L, "TN09AB1234", LocalDate.of(2026, 12, 1),
			new BigDecimal("20000.00"), "Oil & filter", new BigDecimal("4500.00"),
			"INR", new BigDecimal("10000.00"), new BigDecimal("30000.00"), now
		);
		when(maintenanceService.createMaintenanceRecord(any())).thenReturn(rec);
		when(maintenanceService.listMaintenanceRecords(1L, 0, 20))
			.thenReturn(new PagedResponse<>(List.of(rec), 0, 20, 1));
		when(maintenanceService.getMaintenanceOverview(null, ServiceDueStatus.DUE_SOON)).thenReturn(List.of(
			new VehicleMaintenanceOverviewResponse(
				1L, "TN09AB1234", "TRUCK", VehicleStatus.AVAILABLE,
				new BigDecimal("29700.00"), true, LocalDate.of(2026, 12, 1),
				new BigDecimal("20000.00"), new BigDecimal("10000.00"),
				new BigDecimal("30000.00"), new BigDecimal("300.00"),
				ServiceDueStatus.DUE_SOON, new BigDecimal("500"),
				"RULE_BASED_SERVICE_INTERVAL"
			)
		));

		mockMvc.perform(post("/api/maintenance-records")
				.with(user(MANAGER))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "vehicleId": 1,
					  "serviceDate": "2026-12-01",
					  "odometerAtServiceKm": 20000,
					  "description": "Oil & filter",
					  "cost": 4500,
					  "serviceIntervalKm": 10000
					}
					"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.nextServiceOdometerKm").value(30000.0));

		mockMvc.perform(get("/api/maintenance-records")
				.param("vehicleId", "1")
				.with(user(MANAGER)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.items[0].description").value("Oil & filter"));

		mockMvc.perform(get("/api/maintenance/overview")
				.param("dueStatus", "DUE_SOON")
				.with(user(MANAGER)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].dueStatus").value("DUE_SOON"))
			.andExpect(jsonPath("$[0].reminderType").value("RULE_BASED_SERVICE_INTERVAL"));
	}
}
