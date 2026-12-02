package com.example.fleet.management.demo.route.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Saved route plan response payload.
 */
public record RoutePlanResponse(
	Long id,
	Long deliveryId,
	Long vehicleId,
	String vehicleRegistrationNumber,
	RoutePointDto origin,
	List<RoutePointDto> stops,
	BigDecimal estimatedDistanceKm,
	String calculationMethod,
	String distanceType,
	Instant createdAt,
	Instant updatedAt
) {
}
