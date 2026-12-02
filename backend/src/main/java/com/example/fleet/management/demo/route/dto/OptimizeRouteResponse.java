package com.example.fleet.management.demo.route.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Heuristic route optimization preview comparing original and proposed stop orders.
 */
public record OptimizeRouteResponse(
	Long vehicleId,
	Long deliveryId,
	RoutePointDto origin,
	List<RoutePointDto> originalStops,
	List<RoutePointDto> optimizedStopOrder,
	BigDecimal originalEstimatedDistanceKm,
	BigDecimal estimatedDistanceKm,
	String calculationMethod,
	String distanceType,
	boolean coordinatesAvailable,
	String note
) {
}
