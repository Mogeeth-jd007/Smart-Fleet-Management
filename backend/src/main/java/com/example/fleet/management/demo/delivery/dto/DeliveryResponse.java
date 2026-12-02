package com.example.fleet.management.demo.delivery.dto;

import com.example.fleet.management.demo.delivery.model.DeliveryStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * API response representation of a delivery order.
 */
public record DeliveryResponse(
	Long id,
	String deliveryNumber,
	LocationDto pickup,
	LocationDto destination,
	String packageDescription,
	BigDecimal weightKg,
	Instant scheduledAt,
	Long assignedVehicleId,
	String assignedVehicleRegistration,
	Long assignedDriverId,
	String assignedDriverName,
	DeliveryStatus status,
	Instant createdAt,
	Instant updatedAt,
	List<DeliveryStatusHistoryResponse> statusHistory
) {
}
