package com.example.fleet.management.demo.maintenance.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Persisted completed maintenance/service record for a fleet vehicle.
 */
@Entity
@Table(name = "maintenance_records")
public class MaintenanceRecord {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "vehicle_id", nullable = false)
	private Long vehicleId;

	@Column(name = "service_date", nullable = false)
	private LocalDate serviceDate;

	@Column(name = "odometer_at_service_km", nullable = false, precision = 12, scale = 2)
	private BigDecimal odometerAtServiceKm;

	@Column(nullable = false, length = 500)
	private String description;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal cost;

	@Column(name = "service_interval_km", nullable = false, precision = 12, scale = 2)
	private BigDecimal serviceIntervalKm;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected MaintenanceRecord() {
	}

	public MaintenanceRecord(
		Long vehicleId,
		LocalDate serviceDate,
		BigDecimal odometerAtServiceKm,
		String description,
		BigDecimal cost,
		BigDecimal serviceIntervalKm
	) {
		this.vehicleId = vehicleId;
		this.serviceDate = serviceDate;
		this.odometerAtServiceKm = odometerAtServiceKm;
		this.description = description != null ? description.trim() : null;
		this.cost = cost;
		this.serviceIntervalKm = serviceIntervalKm;
	}

	@PrePersist
	void onCreate() {
		this.createdAt = Instant.now();
	}

	public BigDecimal getNextServiceOdometerKm() {
		return odometerAtServiceKm.add(serviceIntervalKm);
	}

	public Long getId() {
		return id;
	}

	public Long getVehicleId() {
		return vehicleId;
	}

	public LocalDate getServiceDate() {
		return serviceDate;
	}

	public BigDecimal getOdometerAtServiceKm() {
		return odometerAtServiceKm;
	}

	public String getDescription() {
		return description;
	}

	public BigDecimal getCost() {
		return cost;
	}

	public BigDecimal getServiceIntervalKm() {
		return serviceIntervalKm;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
