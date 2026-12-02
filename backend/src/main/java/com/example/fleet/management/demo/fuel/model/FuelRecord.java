package com.example.fleet.management.demo.fuel.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Persisted fuel purchase and odometer entry for a fleet vehicle.
 */
@Entity
@Table(name = "fuel_records")
public class FuelRecord {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "vehicle_id", nullable = false)
	private Long vehicleId;

	@Column(name = "recorded_at", nullable = false)
	private Instant recordedAt;

	@Column(name = "odometer_km", nullable = false, precision = 12, scale = 2)
	private BigDecimal odometerKm;

	@Column(name = "fuel_litres", nullable = false, precision = 10, scale = 2)
	private BigDecimal fuelLitres;

	@Column(name = "total_cost", nullable = false, precision = 12, scale = 2)
	private BigDecimal totalCost;

	@Column(name = "created_by_user_id", nullable = false)
	private Long createdByUserId;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected FuelRecord() {
	}

	public FuelRecord(
		Long vehicleId,
		Instant recordedAt,
		BigDecimal odometerKm,
		BigDecimal fuelLitres,
		BigDecimal totalCost,
		Long createdByUserId
	) {
		this.vehicleId = vehicleId;
		this.recordedAt = recordedAt;
		this.odometerKm = odometerKm;
		this.fuelLitres = fuelLitres;
		this.totalCost = totalCost;
		this.createdByUserId = createdByUserId;
	}

	@PrePersist
	void onCreate() {
		this.createdAt = Instant.now();
	}

	public Long getId() {
		return id;
	}

	public Long getVehicleId() {
		return vehicleId;
	}

	public Instant getRecordedAt() {
		return recordedAt;
	}

	public BigDecimal getOdometerKm() {
		return odometerKm;
	}

	public BigDecimal getFuelLitres() {
		return fuelLitres;
	}

	public BigDecimal getTotalCost() {
		return totalCost;
	}

	public Long getCreatedByUserId() {
		return createdByUserId;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
