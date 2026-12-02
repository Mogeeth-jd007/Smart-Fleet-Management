package com.example.fleet.management.demo.fuel.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Request payload for creating a fuel log entry (POST /api/fuel-records).
 */
public record CreateFuelRecordRequest(
	@NotNull(message = "Vehicle ID is required")
	Long vehicleId,

	@NotNull(message = "Recorded timestamp is required")
	Instant recordedAt,

	@NotNull(message = "Odometer reading is required")
	@DecimalMin(value = "0.0", inclusive = true, message = "Odometer must be zero or greater")
	BigDecimal odometerKm,

	@NotNull(message = "Fuel quantity is required")
	@DecimalMin(value = "0.0", inclusive = false, message = "Fuel quantity must be greater than zero")
	BigDecimal fuelLitres,

	@NotNull(message = "Total cost is required")
	@DecimalMin(value = "0.0", inclusive = true, message = "Total cost must be zero or greater")
	BigDecimal totalCost
) {
}
