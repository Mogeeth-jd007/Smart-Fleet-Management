package com.example.fleet.management.demo.delivery.dto;

import com.example.fleet.management.demo.delivery.model.DeliveryStatus;
import com.example.fleet.management.demo.delivery.model.DeliveryStatusHistory;
import java.time.Instant;

/**
 * Audit entry for a delivery status transition.
 */
public record DeliveryStatusHistoryResponse(
	Long id,
	DeliveryStatus oldStatus,
	DeliveryStatus newStatus,
	Long changedByUserId,
	String changedByName,
	Instant changedAt
) {
	public static DeliveryStatusHistoryResponse from(DeliveryStatusHistory entry, String changedByName) {
		return new DeliveryStatusHistoryResponse(
			entry.getId(),
			entry.getOldStatus(),
			entry.getNewStatus(),
			entry.getChangedByUserId(),
			changedByName,
			entry.getChangedAt()
		);
	}
}
