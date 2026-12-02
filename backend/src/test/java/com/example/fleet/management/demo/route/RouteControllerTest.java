package com.example.fleet.management.demo.route;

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
import com.example.fleet.management.demo.config.TimeConfig;
import com.example.fleet.management.demo.route.controller.RouteController;
import com.example.fleet.management.demo.route.dto.OptimizeRouteResponse;
import com.example.fleet.management.demo.route.dto.RoutePlanResponse;
import com.example.fleet.management.demo.route.dto.RoutePointDto;
import com.example.fleet.management.demo.route.service.RouteService;
import com.example.fleet.management.demo.security.RestAccessDeniedHandler;
import com.example.fleet.management.demo.security.RestAuthenticationEntryPoint;
import com.example.fleet.management.demo.security.SecurityConfig;
import com.example.fleet.management.demo.security.UserPrincipal;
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

@WebMvcTest(controllers = RouteController.class)
@Import({
	SecurityConfig.class,
	RestAuthenticationEntryPoint.class,
	RestAccessDeniedHandler.class,
	GlobalExceptionHandler.class,
	TimeConfig.class
})
class RouteControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private RouteService routeService;

	@MockitoBean
	private UserDetailsService userDetailsService;

	private static final UserPrincipal MANAGER =
		new UserPrincipal(2L, "Fleet Manager", "manager@fleet.local", "hash", Role.FLEET_MANAGER, true);

	@Test
	void optimizeRouteRejectsEmptyStopList() throws Exception {
		mockMvc.perform(post("/api/routes/optimize")
				.with(user(MANAGER))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "vehicleId": 1,
					  "origin": { "label": "Depot", "address": "Chennai", "latitude": 13.0827, "longitude": 80.2707 },
					  "stops": []
					}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
			.andExpect(jsonPath("$.fieldErrors.stops").exists());
	}

	@Test
	void optimizeAndSaveAndGetRouteSucceed() throws Exception {
		RoutePointDto origin = new RoutePointDto("origin", "Depot", "Chennai", new BigDecimal("13.0827"), new BigDecimal("80.2707"), 0, 0);
		RoutePointDto stop = new RoutePointDto("s1", "Guindy", "Chennai", new BigDecimal("13.0067"), new BigDecimal("80.2206"), 1, 1);
		Instant now = Instant.parse("2026-12-02T10:00:00Z");

		when(routeService.optimizeRoute(any())).thenReturn(new OptimizeRouteResponse(
			1L, 10L, origin, List.of(stop), List.of(stop),
			new BigDecimal("10.05"), new BigDecimal("10.05"),
			RouteService.METHOD_HEURISTIC, "STRAIGHT_LINE_HAVERSINE", true,
			"Calculated using heuristic"
		));
		RoutePlanResponse saved = new RoutePlanResponse(
			5L, 10L, 1L, "TN09AB1234", origin, List.of(stop),
			new BigDecimal("10.05"), RouteService.METHOD_HEURISTIC, "STRAIGHT_LINE_HAVERSINE", now, now
		);
		when(routeService.saveRoutePlan(any())).thenReturn(saved);
		when(routeService.getRoutePlan(5L)).thenReturn(saved);
		when(routeService.getRoutePlanByDelivery(10L)).thenReturn(saved);

		mockMvc.perform(post("/api/routes/optimize")
				.with(user(MANAGER))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "vehicleId": 1,
					  "deliveryId": 10,
					  "origin": { "label": "Depot", "address": "Chennai", "latitude": 13.0827, "longitude": 80.2707 },
					  "stops": [{ "label": "Guindy", "address": "Chennai", "latitude": 13.0067, "longitude": 80.2206 }]
					}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.calculationMethod").value(RouteService.METHOD_HEURISTIC))
			.andExpect(jsonPath("$.distanceType").value("STRAIGHT_LINE_HAVERSINE"));

		mockMvc.perform(post("/api/routes")
				.with(user(MANAGER))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "vehicleId": 1,
					  "deliveryId": 10,
					  "origin": { "label": "Depot", "address": "Chennai", "latitude": 13.0827, "longitude": 80.2707 },
					  "stops": [{ "label": "Guindy", "address": "Chennai", "latitude": 13.0067, "longitude": 80.2206 }]
					}
					"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.id").value(5));

		mockMvc.perform(get("/api/routes/5").with(user(MANAGER)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.vehicleRegistrationNumber").value("TN09AB1234"));

		mockMvc.perform(get("/api/deliveries/10/route").with(user(MANAGER)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.deliveryId").value(10));
	}

	@Test
	void getMissingRouteReturnsNotFound() throws Exception {
		when(routeService.getRoutePlan(99L)).thenThrow(new ResourceNotFoundException("Route plan not found"));

		mockMvc.perform(get("/api/routes/99").with(user(MANAGER)))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}
}
