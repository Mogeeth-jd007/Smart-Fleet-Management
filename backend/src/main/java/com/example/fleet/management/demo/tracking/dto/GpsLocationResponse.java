package com.example.fleet.management.demo.tracking.dto;

import com.example.fleet.management.demo.tracking.model.GpsLocation;
import com.example.fleet.management.demo.tracking.model.LocationSource;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Historical GPS sample payload.
 */
public record GpsLocationResponse(
	Long id,
	Long vehicleId,
	BigDecimal latitude,
	BigDecimal longitude,
	BigDecimal speedKph,
	Instant recordedAt,
	LocationSource source,
	Instant createdAt
) {
	public static GpsLocationResponse from(GpsLocation location) {
		return new GpsLocationResponse(
			location.getId(),
			location.getVehicleId(),
			location.getLatitude(),
			location.getLongitude(),
			location.getSpeedKph(),
			location.getRecordedAt(),
			location.getSource(),
			location.getCreatedAt()
		);
	}
}
