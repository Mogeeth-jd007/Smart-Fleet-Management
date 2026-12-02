package com.example.fleet.management.demo.tracking.dto;

import com.example.fleet.management.demo.tracking.model.LocationSource;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Request payload for ingesting a simulated GPS update (POST /api/tracking/locations).
 */
public record IngestLocationRequest(
	@NotNull(message = "Vehicle ID is required")
	Long vehicleId,

	@NotNull(message = "Latitude is required")
	@DecimalMin(value = "-90.0", message = "Latitude must be >= -90")
	@DecimalMax(value = "90.0", message = "Latitude must be <= 90")
	BigDecimal latitude,

	@NotNull(message = "Longitude is required")
	@DecimalMin(value = "-180.0", message = "Longitude must be >= -180")
	@DecimalMax(value = "180.0", message = "Longitude must be <= 180")
	BigDecimal longitude,

	@NotNull(message = "Speed is required")
	@DecimalMin(value = "0.0", message = "Speed must be non-negative")
	BigDecimal speedKph,

	Instant recordedAt,

	LocationSource source
) {
}
