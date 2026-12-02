package com.example.fleet.management.demo.delivery;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.fleet.management.demo.auth.model.Role;
import com.example.fleet.management.demo.common.exception.ConflictException;
import com.example.fleet.management.demo.common.exception.GlobalExceptionHandler;
import com.example.fleet.management.demo.common.response.PagedResponse;
import com.example.fleet.management.demo.config.TimeConfig;
import com.example.fleet.management.demo.delivery.controller.DeliveryController;
import com.example.fleet.management.demo.delivery.dto.DeliveryResponse;
import com.example.fleet.management.demo.delivery.dto.DeliveryStatusHistoryResponse;
import com.example.fleet.management.demo.delivery.dto.LocationDto;
import com.example.fleet.management.demo.delivery.model.DeliveryStatus;
import com.example.fleet.management.demo.delivery.service.DeliveryService;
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

@WebMvcTest(controllers = DeliveryController.class)
@Import({
	SecurityConfig.class,
	RestAuthenticationEntryPoint.class,
	RestAccessDeniedHandler.class,
	GlobalExceptionHandler.class,
	TimeConfig.class
})
class DeliveryControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private DeliveryService deliveryService;

	@MockitoBean
	private UserDetailsService userDetailsService;

	private static final UserPrincipal MANAGER =
		new UserPrincipal(2L, "Fleet Manager", "manager@fleet.local", "hash", Role.FLEET_MANAGER, true);

	private static DeliveryResponse sampleDelivery(DeliveryStatus status) {
		Instant now = Instant.parse("2026-12-02T09:00:00Z");
		return new DeliveryResponse(
			1L,
			"DEL-000001",
			new LocationDto("Warehouse", "Chennai"),
			new LocationDto("Customer", "Tambaram"),
			"Electronics",
			new BigDecimal("500"),
			Instant.parse("2026-12-03T09:00:00Z"),
			status == DeliveryStatus.PENDING ? null : 10L,
			status == DeliveryStatus.PENDING ? null : "TN09AB1234",
			status == DeliveryStatus.PENDING ? null : 20L,
			status == DeliveryStatus.PENDING ? null : "Ravi Kumar",
			status,
			now,
			now,
			List.of(new DeliveryStatusHistoryResponse(1L, null, DeliveryStatus.PENDING, 2L, "Fleet Manager", now))
		);
	}

	@Test
	void listDeliveriesWithoutSessionReturnsUnauthorized() throws Exception {
		mockMvc.perform(get("/api/deliveries"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	void listDeliveriesReturnsPagedDeliveries() throws Exception {
		when(deliveryService.listDeliveries(null, DeliveryStatus.PENDING, null, null, null, null, 0, 20))
			.thenReturn(new PagedResponse<>(List.of(sampleDelivery(DeliveryStatus.PENDING)), 0, 20, 1));

		mockMvc.perform(get("/api/deliveries")
				.param("status", "PENDING")
				.with(user(MANAGER)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.items[0].deliveryNumber").value("DEL-000001"))
			.andExpect(jsonPath("$.items[0].pickup.label").value("Warehouse"));
	}

	@Test
	void createDeliveryRejectsNegativeWeightAndMissingPickup() throws Exception {
		mockMvc.perform(post("/api/deliveries")
				.with(user(MANAGER))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "pickup": null,
					  "destination": { "label": "Customer", "address": "Tambaram" },
					  "packageDescription": "Cargo",
					  "weightKg": -5,
					  "scheduledAt": "2026-12-03T09:00:00Z"
					}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
			.andExpect(jsonPath("$.fieldErrors.pickup").exists())
			.andExpect(jsonPath("$.fieldErrors.weightKg").exists());
	}

	@Test
	void createAssignAndTransitionDeliverySucceed() throws Exception {
		when(deliveryService.createDelivery(any(), eq(2L)))
			.thenReturn(sampleDelivery(DeliveryStatus.PENDING));
		when(deliveryService.assignDelivery(eq(1L), any(), eq(2L)))
			.thenReturn(sampleDelivery(DeliveryStatus.ASSIGNED));
		when(deliveryService.updateStatus(eq(1L), any(), eq(2L)))
			.thenReturn(sampleDelivery(DeliveryStatus.IN_TRANSIT));

		mockMvc.perform(post("/api/deliveries")
				.with(user(MANAGER))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "pickup": { "label": "Warehouse", "address": "Chennai" },
					  "destination": { "label": "Customer", "address": "Tambaram" },
					  "packageDescription": "Electronics",
					  "weightKg": 500,
					  "scheduledAt": "2026-12-03T09:00:00Z"
					}
					"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.deliveryNumber").value("DEL-000001"));

		mockMvc.perform(post("/api/deliveries/1/assign")
				.with(user(MANAGER))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"vehicleId\":10,\"driverId\":20}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("ASSIGNED"))
			.andExpect(jsonPath("$.assignedVehicleId").value(10));

		mockMvc.perform(patch("/api/deliveries/1/status")
				.with(user(MANAGER))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"status\":\"IN_TRANSIT\"}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("IN_TRANSIT"));
	}

	@Test
	void invalidTransitionReturnsConflict() throws Exception {
		when(deliveryService.updateStatus(eq(1L), any(), eq(2L)))
			.thenThrow(new ConflictException("Invalid delivery status transition from PENDING to DELIVERED"));

		mockMvc.perform(patch("/api/deliveries/1/status")
				.with(user(MANAGER))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"status\":\"DELIVERED\"}"))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("CONFLICT"));
	}
}
