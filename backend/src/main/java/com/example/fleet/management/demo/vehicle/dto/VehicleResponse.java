package com.example.fleet.management.demo.vehicle.dto;

import com.example.fleet.management.demo.vehicle.model.Vehicle;
import com.example.fleet.management.demo.vehicle.model.VehicleStatus;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * API response representation of a fleet vehicle.
 */
public record VehicleResponse(
	Long id,
	String registrationNumber,
	String vehicleType,
	String make,
	String model,
	BigDecimal capacityKg,
	BigDecimal currentOdometerKm,
	VehicleStatus status,
	boolean active,
	Instant createdAt,
	Instant updatedAt
) {
	public static VehicleResponse from(Vehicle vehicle) {
		return new VehicleResponse(
			vehicle.getId(),
			vehicle.getRegistrationNumber(),
			vehicle.getVehicleType(),
			vehicle.getMake(),
			vehicle.getModel(),
			vehicle.getCapacityKg(),
			vehicle.getCurrentOdometerKm(),
			vehicle.getStatus(),
			vehicle.isActive(),
			vehicle.getCreatedAt(),
			vehicle.getUpdatedAt()
		);
	}
}
