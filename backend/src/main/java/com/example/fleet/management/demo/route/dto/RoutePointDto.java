package com.example.fleet.management.demo.route.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Origin or stop representation for route planning.
 */
public record RoutePointDto(
	String stopId,

	@NotBlank(message = "Label is required")
	@Size(max = 120, message = "Label must be at most 120 characters")
	String label,

	@NotBlank(message = "Address is required")
	@Size(max = 500, message = "Address must be at most 500 characters")
	String address,

	@DecimalMin(value = "-90.0", message = "Latitude must be >= -90")
	@DecimalMax(value = "90.0", message = "Latitude must be <= 90")
	BigDecimal latitude,

	@DecimalMin(value = "-180.0", message = "Longitude must be >= -180")
	@DecimalMax(value = "180.0", message = "Longitude must be <= 180")
	BigDecimal longitude,

	Integer sequence,
	Integer originalOrder
) {
	public boolean hasCoordinates() {
		return latitude != null && longitude != null;
	}
}
