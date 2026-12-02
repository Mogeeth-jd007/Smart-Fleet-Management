package com.example.fleet.management.demo.delivery.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Request payload for creating a delivery (POST /api/deliveries).
 */
public record CreateDeliveryRequest(
	@NotNull(message = "Pickup location is required")
	@Valid
	LocationDto pickup,

	@NotNull(message = "Destination location is required")
	@Valid
	LocationDto destination,

	@NotBlank(message = "Package description is required")
	@Size(max = 500, message = "Package description must be at most 500 characters")
	String packageDescription,

	@NotNull(message = "Weight is required")
	@DecimalMin(value = "0.0", inclusive = true, message = "Weight must be zero or greater")
	BigDecimal weightKg,

	@NotNull(message = "Scheduled time is required")
	Instant scheduledAt
) {
}
