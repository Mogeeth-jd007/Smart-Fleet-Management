package com.example.fleet.management.demo.delivery.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Links a delivery to its assigned vehicle and driver while active or historically.
 */
@Entity
@Table(name = "delivery_assignments")
public class DeliveryAssignment {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "delivery_id", nullable = false)
	private Long deliveryId;

	@Column(name = "vehicle_id", nullable = false)
	private Long vehicleId;

	@Column(name = "driver_id", nullable = false)
	private Long driverId;

	@Column(name = "assigned_at", nullable = false, updatable = false)
	private Instant assignedAt;

	@Column(name = "released_at")
	private Instant releasedAt;

	@Column(nullable = false)
	private boolean active = true;

	protected DeliveryAssignment() {
	}

	public DeliveryAssignment(Long deliveryId, Long vehicleId, Long driverId, Instant assignedAt) {
		this.deliveryId = deliveryId;
		this.vehicleId = vehicleId;
		this.driverId = driverId;
		this.assignedAt = assignedAt;
		this.active = true;
	}

	public void release(Instant releasedAt) {
		this.active = false;
		this.releasedAt = releasedAt;
	}

	public Long getId() {
		return id;
	}

	public Long getDeliveryId() {
		return deliveryId;
	}

	public Long getVehicleId() {
		return vehicleId;
	}

	public Long getDriverId() {
		return driverId;
	}

	public Instant getAssignedAt() {
		return assignedAt;
	}

	public Instant getReleasedAt() {
		return releasedAt;
	}

	public boolean isActive() {
		return active;
	}
}
