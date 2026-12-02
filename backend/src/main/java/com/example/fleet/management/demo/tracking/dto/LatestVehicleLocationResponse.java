package com.example.fleet.management.demo.tracking.dto;

import com.example.fleet.management.demo.tracking.model.LocationSource;
import com.example.fleet.management.demo.tracking.model.TrackingStatus;
import com.example.fleet.management.demo.vehicle.model.VehicleStatus;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Latest known simulated GPS snapshot and freshness state for an active vehicle.
 */
public record LatestVehicleLocationResponse(
	Long vehicleId,
	String registrationNumber,
	String vehicleType,
	VehicleStatus vehicleStatus,
	boolean hasLocation,
	BigDecimal latitude,
	BigDecimal longitude,
	BigDecimal speedKph,
	Instant recordedAt,
	Instant lastUpdatedAt,
	boolean stale,
	TrackingStatus trackingStatus,
	LocationSource source,
	long staleThresholdSeconds
) {
}
