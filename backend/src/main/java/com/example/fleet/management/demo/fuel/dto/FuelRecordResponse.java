package com.example.fleet.management.demo.fuel.dto;

import com.example.fleet.management.demo.fuel.model.FuelRecord;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * API representation of a vehicle fuel record.
 */
public record FuelRecordResponse(
	Long id,
	Long vehicleId,
	String vehicleRegistrationNumber,
	Instant recordedAt,
	BigDecimal odometerKm,
	BigDecimal fuelLitres,
	BigDecimal totalCost,
	String currency,
	Long createdByUserId,
	Instant createdAt
) {
	public static FuelRecordResponse from(FuelRecord record, String registrationNumber) {
		return new FuelRecordResponse(
			record.getId(),
			record.getVehicleId(),
			registrationNumber,
			record.getRecordedAt(),
			record.getOdometerKm(),
			record.getFuelLitres(),
			record.getTotalCost(),
			"INR",
			record.getCreatedByUserId(),
			record.getCreatedAt()
		);
	}
}
