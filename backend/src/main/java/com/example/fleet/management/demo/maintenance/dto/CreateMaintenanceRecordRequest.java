package com.example.fleet.management.demo.maintenance.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request payload for recording completed vehicle maintenance (POST /api/maintenance-records).
 */
public record CreateMaintenanceRecordRequest(
	@NotNull(message = "Vehicle ID is required")
	Long vehicleId,

	@NotNull(message = "Service date is required")
	LocalDate serviceDate,

	@NotNull(message = "Odometer at service is required")
	@DecimalMin(value = "0.0", inclusive = true, message = "Odometer must be zero or greater")
	BigDecimal odometerAtServiceKm,

	@NotBlank(message = "Description is required")
	@Size(max = 500, message = "Description must be at most 500 characters")
	String description,

	@NotNull(message = "Cost is required")
	@DecimalMin(value = "0.0", inclusive = true, message = "Cost must be zero or greater")
	BigDecimal cost,

	@NotNull(message = "Next service interval is required")
	@DecimalMin(value = "0.0", inclusive = false, message = "Service interval must be greater than zero")
	BigDecimal serviceIntervalKm
) {
}
