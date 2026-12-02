package com.example.fleet.management.demo.route.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Request payload for saving an accepted route plan (POST /api/routes).
 */
public record SaveRoutePlanRequest(
	@NotNull(message = "Vehicle ID is required")
	Long vehicleId,

	Long deliveryId,

	@NotNull(message = "Origin is required")
	@Valid
	RoutePointDto origin,

	@NotEmpty(message = "At least one stop is required")
	@Size(max = 50, message = "At most 50 stops are supported per MVP route")
	List<@Valid RoutePointDto> stops,

	String calculationMethod
) {
}
