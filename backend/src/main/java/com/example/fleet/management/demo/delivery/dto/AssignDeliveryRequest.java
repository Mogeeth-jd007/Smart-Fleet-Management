package com.example.fleet.management.demo.delivery.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Request payload for assigning a vehicle and driver to a delivery (POST /api/deliveries/{id}/assign).
 */
public record AssignDeliveryRequest(
	@NotNull(message = "Vehicle ID is required")
	Long vehicleId,

	@NotNull(message = "Driver ID is required")
	Long driverId
) {
}
