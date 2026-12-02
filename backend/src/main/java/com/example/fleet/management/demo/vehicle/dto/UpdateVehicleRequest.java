package com.example.fleet.management.demo.vehicle.dto;

import com.example.fleet.management.demo.vehicle.model.VehicleStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Request payload for updating a vehicle (PUT /api/vehicles/{id}).
 */
public record UpdateVehicleRequest(
	@NotBlank(message = "Registration number is required")
	@Size(max = 32, message = "Registration number must be at most 32 characters")
	String registrationNumber,

	@NotBlank(message = "Vehicle type is required")
	@Size(max = 50, message = "Vehicle type must be at most 50 characters")
	String vehicleType,

	@NotBlank(message = "Make is required")
	@Size(max = 80, message = "Make must be at most 80 characters")
	String make,

	@NotBlank(message = "Model is required")
	@Size(max = 80, message = "Model must be at most 80 characters")
	String model,

	@NotNull(message = "Capacity is required")
	@DecimalMin(value = "0.0", inclusive = false, message = "Capacity must be greater than zero")
	BigDecimal capacityKg,

	@NotNull(message = "Current odometer is required")
	@DecimalMin(value = "0.0", inclusive = true, message = "Odometer must be zero or greater")
	BigDecimal currentOdometerKm,

	VehicleStatus status
) {
}
