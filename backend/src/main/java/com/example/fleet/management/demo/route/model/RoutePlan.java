package com.example.fleet.management.demo.route.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Persisted route plan associated with a vehicle and optionally a delivery.
 */
@Entity
@Table(name = "route_plans")
public class RoutePlan {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "delivery_id")
	private Long deliveryId;

	@Column(name = "vehicle_id", nullable = false)
	private Long vehicleId;

	@Column(name = "origin_label", nullable = false, length = 120)
	private String originLabel;

	@Column(name = "origin_address", nullable = false, length = 500)
	private String originAddress;

	@Column(name = "origin_latitude", precision = 9, scale = 6)
	private BigDecimal originLatitude;

	@Column(name = "origin_longitude", precision = 9, scale = 6)
	private BigDecimal originLongitude;

	@Column(name = "estimated_distance_km", precision = 10, scale = 2)
	private BigDecimal estimatedDistanceKm;

	@Column(name = "calculation_method", nullable = false, length = 80)
	private String calculationMethod;

	@Column(name = "distance_type", nullable = false, length = 80)
	private String distanceType;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected RoutePlan() {
	}

	public RoutePlan(
		Long deliveryId,
		Long vehicleId,
		String originLabel,
		String originAddress,
		BigDecimal originLatitude,
		BigDecimal originLongitude,
		BigDecimal estimatedDistanceKm,
		String calculationMethod,
		String distanceType
	) {
		this.deliveryId = deliveryId;
		this.vehicleId = vehicleId;
		this.originLabel = originLabel != null ? originLabel.trim() : null;
		this.originAddress = originAddress != null ? originAddress.trim() : null;
		this.originLatitude = originLatitude;
		this.originLongitude = originLongitude;
		this.estimatedDistanceKm = estimatedDistanceKm;
		this.calculationMethod = calculationMethod;
		this.distanceType = distanceType;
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

	public Long getId() {
		return id;
	}

	public Long getDeliveryId() {
		return deliveryId;
	}

	public Long getVehicleId() {
		return vehicleId;
	}

	public String getOriginLabel() {
		return originLabel;
	}

	public String getOriginAddress() {
		return originAddress;
	}

	public BigDecimal getOriginLatitude() {
		return originLatitude;
	}

	public BigDecimal getOriginLongitude() {
		return originLongitude;
	}

	public BigDecimal getEstimatedDistanceKm() {
		return estimatedDistanceKm;
	}

	public String getCalculationMethod() {
		return calculationMethod;
	}

	public String getDistanceType() {
		return distanceType;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
