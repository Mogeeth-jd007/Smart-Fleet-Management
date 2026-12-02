package com.example.fleet.management.demo.maintenance.dto;

import com.example.fleet.management.demo.maintenance.model.MaintenanceRecord;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * API representation of a completed vehicle maintenance record.
 */
public record MaintenanceRecordResponse(
	Long id,
	Long vehicleId,
	String vehicleRegistrationNumber,
	LocalDate serviceDate,
	BigDecimal odometerAtServiceKm,
	String description,
	BigDecimal cost,
	String currency,
	BigDecimal serviceIntervalKm,
	BigDecimal nextServiceOdometerKm,
	Instant createdAt
) {
	public static MaintenanceRecordResponse from(MaintenanceRecord record, String registrationNumber) {
		return new MaintenanceRecordResponse(
			record.getId(),
			record.getVehicleId(),
			registrationNumber,
			record.getServiceDate(),
			record.getOdometerAtServiceKm(),
			record.getDescription(),
			record.getCost(),
			"INR",
			record.getServiceIntervalKm(),
			record.getNextServiceOdometerKm(),
			record.getCreatedAt()
		);
	}
}
