package com.example.fleet.management.demo.delivery.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Audit row appended for every delivery status transition.
 */
@Entity
@Table(name = "delivery_status_history")
public class DeliveryStatusHistory {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "delivery_id", nullable = false)
	private Long deliveryId;

	@Enumerated(EnumType.STRING)
	@Column(name = "old_status", length = 32)
	private DeliveryStatus oldStatus;

	@Enumerated(EnumType.STRING)
	@Column(name = "new_status", nullable = false, length = 32)
	private DeliveryStatus newStatus;

	@Column(name = "changed_by_user_id", nullable = false)
	private Long changedByUserId;

	@Column(name = "changed_at", nullable = false)
	private Instant changedAt;

	protected DeliveryStatusHistory() {
	}

	public DeliveryStatusHistory(
		Long deliveryId,
		DeliveryStatus oldStatus,
		DeliveryStatus newStatus,
		Long changedByUserId,
		Instant changedAt
	) {
		this.deliveryId = deliveryId;
		this.oldStatus = oldStatus;
		this.newStatus = newStatus;
		this.changedByUserId = changedByUserId;
		this.changedAt = changedAt;
	}

	public Long getId() {
		return id;
	}

	public Long getDeliveryId() {
		return deliveryId;
	}

	public DeliveryStatus getOldStatus() {
		return oldStatus;
	}

	public DeliveryStatus getNewStatus() {
		return newStatus;
	}

	public Long getChangedByUserId() {
		return changedByUserId;
	}

	public Instant getChangedAt() {
		return changedAt;
	}
}
