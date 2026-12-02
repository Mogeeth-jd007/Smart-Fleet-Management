package com.example.fleet.management.demo.fuel.dto;

import java.math.BigDecimal;

/**
 * Period fuel totals and interval-based mileage summary for a vehicle.
 */
public record VehicleFuelSummaryResponse(
	Long vehicleId,
	String vehicleRegistrationNumber,
	long recordCount,
	BigDecimal totalFuelLitres,
	BigDecimal totalCost,
	String currency,
	BigDecimal firstOdometerKm,
	BigDecimal lastOdometerKm,
	BigDecimal intervalDistanceKm,
	boolean mileageAvailable,
	BigDecimal mileageKmPerLitre,
	BigDecimal costPerKm,
	String mileageNote
) {
}
