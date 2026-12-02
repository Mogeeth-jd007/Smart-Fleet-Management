package com.example.fleet.management.demo.maintenance.dto;

import com.example.fleet.management.demo.maintenance.model.ServiceDueStatus;
import com.example.fleet.management.demo.vehicle.model.VehicleStatus;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Rule-based service interval reminder status for an active vehicle.
 */
public record VehicleMaintenanceOverviewResponse(
	Long vehicleId,
	String vehicleRegistrationNumber,
	String vehicleType,
	VehicleStatus vehicleStatus,
	BigDecimal currentOdometerKm,
	boolean hasServiceRecord,
	LocalDate lastServiceDate,
	BigDecimal lastServiceOdometerKm,
	BigDecimal serviceIntervalKm,
	BigDecimal nextServiceOdometerKm,
	BigDecimal remainingKm,
	ServiceDueStatus dueStatus,
	BigDecimal dueSoonThresholdKm,
	String reminderType
) {
}
