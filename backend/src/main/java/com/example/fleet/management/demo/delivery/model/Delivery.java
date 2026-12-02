package com.example.fleet.management.demo.delivery.model;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Persisted delivery order record.
 */
@Entity
@Table(name = "deliveries")
public class Delivery {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "delivery_number", nullable = false, unique = true, length = 32)
	private String deliveryNumber;

	@Embedded
	@AttributeOverrides({
		@AttributeOverride(name = "label", column = @Column(name = "pickup_label", nullable = false, length = 120)),
		@AttributeOverride(name = "address", column = @Column(name = "pickup_address", nullable = false, length = 500))
	})
	private DeliveryLocation pickup;

	@Embedded
	@AttributeOverrides({
		@AttributeOverride(name = "label", column = @Column(name = "destination_label", nullable = false, length = 120)),
		@AttributeOverride(name = "address", column = @Column(name = "destination_address", nullable = false, length = 500))
	})
	private DeliveryLocation destination;

	@Column(name = "package_description", nullable = false, length = 500)
	private String packageDescription;

	@Column(name = "weight_kg", nullable = false, precision = 12, scale = 2)
	private BigDecimal weightKg;

	@Column(name = "scheduled_at", nullable = false)
	private Instant scheduledAt;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 32)
	private DeliveryStatus status;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Delivery() {
	}

	public Delivery(
		String deliveryNumber,
		DeliveryLocation pickup,
		DeliveryLocation destination,
		String packageDescription,
		BigDecimal weightKg,
		Instant scheduledAt,
		DeliveryStatus status
	) {
		this.deliveryNumber = deliveryNumber;
		this.pickup = pickup;
		this.destination = destination;
		this.packageDescription = packageDescription != null ? packageDescription.trim() : null;
		this.weightKg = weightKg;
		this.scheduledAt = scheduledAt;
		this.status = status;
	}

	@PrePersist
	void onCreate() {
		Instant now = Instant.now();
		this.createdAt = now;
		this.updatedAt = now;
	}

	@PreUpdate
	void onUpdate() {
		this.updatedAt = Instant.now();
	}

	public void assignDeliveryNumber(String deliveryNumber) {
		this.deliveryNumber = deliveryNumber;
	}

	public void transitionTo(DeliveryStatus newStatus) {
		this.status = newStatus;
	}

	public Long getId() {
		return id;
	}

	public String getDeliveryNumber() {
		return deliveryNumber;
	}

	public DeliveryLocation getPickup() {
		return pickup;
	}

	public DeliveryLocation getDestination() {
		return destination;
	}

	public String getPackageDescription() {
		return packageDescription;
	}

	public BigDecimal getWeightKg() {
		return weightKg;
	}

	public Instant getScheduledAt() {
		return scheduledAt;
	}

	public DeliveryStatus getStatus() {
		return status;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
