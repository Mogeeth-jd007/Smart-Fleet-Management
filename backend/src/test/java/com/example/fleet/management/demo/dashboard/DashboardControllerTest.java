package com.example.fleet.management.demo.dashboard;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.fleet.management.demo.auth.model.Role;
import com.example.fleet.management.demo.common.exception.BusinessValidationException;
import com.example.fleet.management.demo.common.exception.GlobalExceptionHandler;
import com.example.fleet.management.demo.config.TimeConfig;
import com.example.fleet.management.demo.dashboard.controller.DashboardController;
import com.example.fleet.management.demo.dashboard.dto.DashboardSummaryResponse;
import com.example.fleet.management.demo.dashboard.dto.DashboardSummaryResponse.DeliverySummary;
import com.example.fleet.management.demo.dashboard.dto.DashboardSummaryResponse.FuelSummary;
import com.example.fleet.management.demo.dashboard.dto.DashboardSummaryResponse.MaintenanceSummary;
import com.example.fleet.management.demo.dashboard.dto.DashboardSummaryResponse.VehicleSummary;
import com.example.fleet.management.demo.dashboard.service.DashboardService;
import com.example.fleet.management.demo.security.RestAccessDeniedHandler;
import com.example.fleet.management.demo.security.RestAuthenticationEntryPoint;
import com.example.fleet.management.demo.security.SecurityConfig;
import com.example.fleet.management.demo.security.UserPrincipal;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = DashboardController.class)
@Import({
	SecurityConfig.class,
	RestAuthenticationEntryPoint.class,
	RestAccessDeniedHandler.class,
	GlobalExceptionHandler.class,
	TimeConfig.class
})
class DashboardControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private DashboardService dashboardService;

	@MockitoBean
	private UserDetailsService userDetailsService;

	private static final UserPrincipal MANAGER =
		new UserPrincipal(2L, "Fleet Manager", "manager@fleet.local", "hash", Role.FLEET_MANAGER, true);

	@Test
	void summaryWithoutSessionReturnsUnauthorized() throws Exception {
		mockMvc.perform(get("/api/dashboard/summary"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	void summaryReturnsAggregatedMetricsForPeriod() throws Exception {
		when(dashboardService.getSummary("2026-12-01", "2026-12-02")).thenReturn(
			new DashboardSummaryResponse(
				LocalDate.of(2026, 12, 1),
				LocalDate.of(2026, 12, 2),
				"INR",
				new VehicleSummary(5, 3, 1, 1),
				new DeliverySummary(2, 4, Map.of("PENDING", 1L, "DELIVERED", 4L)),
				new FuelSummary(3, new BigDecimal("120.00"), new BigDecimal("11500.00")),
				new MaintenanceSummary(1, 2, new BigDecimal("500")),
				Map.of()
			)
		);

		mockMvc.perform(get("/api/dashboard/summary")
				.param("dateFrom", "2026-12-01")
				.param("dateTo", "2026-12-02")
				.with(user(MANAGER)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.currency").value("INR"))
			.andExpect(jsonPath("$.vehicles.totalActive").value(5))
			.andExpect(jsonPath("$.deliveries.completedInPeriod").value(4))
			.andExpect(jsonPath("$.fuel.totalCostInPeriod").value(11500.0))
			.andExpect(jsonPath("$.maintenance.overdueCount").value(1));
	}

	@Test
	void invalidDateFilterReturnsValidationError() throws Exception {
		when(dashboardService.getSummary("invalid", null))
			.thenThrow(new BusinessValidationException("Invalid date filter", Map.of("dateFrom", "Expected YYYY-MM-DD")));

		mockMvc.perform(get("/api/dashboard/summary")
				.param("dateFrom", "invalid")
				.with(user(MANAGER)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
			.andExpect(jsonPath("$.fieldErrors.dateFrom").exists());
	}
}
