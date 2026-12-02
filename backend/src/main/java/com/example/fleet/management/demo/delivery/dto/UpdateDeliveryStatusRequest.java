package com.example.fleet.management.demo.delivery.dto;

import com.example.fleet.management.demo.delivery.model.DeliveryStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload for updating a delivery status (PATCH /api/deliveries/{id}/status).
 */
public record UpdateDeliveryStatusRequest(
	@NotNull(message = "Status is required")
	DeliveryStatus status
) {
}
