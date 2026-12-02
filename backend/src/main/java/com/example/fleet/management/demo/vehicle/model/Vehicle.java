package com.example.fleet.management.demo.vehicle.model;

import jakarta.persistence.Column;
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
import java.util.Locale;

/**
 * Persisted fleet vehicle record.
 */
@Entity
@Table(name = "vehicles")
public class Vehicle {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "registration_number", nullable = false, unique = true, length = 32)
	private String registrationNumber;

	@Column(name = "vehicle_type", nullable = false, length = 50)
	private String vehicleType;

	@Column(nullable = false, length = 80)
	private String make;

	@Column(nullable = false, length = 80)
	private String model;

	@Column(name = "capacity_kg", nullable = false, precision = 12, scale = 2)
	private BigDecimal capacityKg;

	@Column(name = "current_odometer_km", nullable = false, precision = 12, scale = 2)
	private BigDecimal currentOdometerKm;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 32)
	private VehicleStatus status;

	@Column(nullable = false)
	private boolean active = true;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Vehicle() {
	}

	public Vehicle(
		String registrationNumber,
		String vehicleType,
		String make,
		String model,
		BigDecimal capacityKg,
		BigDecimal currentOdometerKm,
		VehicleStatus status
	) {
		this.registrationNumber = normalizeRegistrationNumber(registrationNumber);
		this.vehicleType = normalizeVehicleType(vehicleType);
		this.make = trimValue(make);
		this.model = trimValue(model);
		this.capacityKg = capacityKg;
		this.currentOdometerKm = currentOdometerKm;
		this.status = status;
		this.active = status != VehicleStatus.INACTIVE;
	}

	public static String normalizeRegistrationNumber(String value) {
		if (value == null) {
			return null;
		}
		return value.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
	}

	public static String normalizeVehicleType(String value) {
		if (value == null) {
			return null;
		}
		return value.trim().toUpperCase(Locale.ROOT);
	}

	private static String trimValue(String value) {
		return value == null ? null : value.trim();
	}

	@PrePersist
	void onCreate() {
		Instant now = Instant.now();
		this.createdAt = now;
		this.updatedAt = now;
		this.registrationNumber = normalizeRegistrationNumber(this.registrationNumber);
		this.vehicleType = normalizeVehicleType(this.vehicleType);
	}

	@PreUpdate
	void onUpdate() {
		this.updatedAt = Instant.now();
		this.registrationNumber = normalizeRegistrationNumber(this.registrationNumber);
		this.vehicleType = normalizeVehicleType(this.vehicleType);
	}

	public void updateDetails(
		String registrationNumber,
		String vehicleType,
		String make,
		String model,
		BigDecimal capacityKg,
		BigDecimal currentOdometerKm,
		VehicleStatus status
	) {
		this.registrationNumber = normalizeRegistrationNumber(registrationNumber);
		this.vehicleType = normalizeVehicleType(vehicleType);
		this.make = trimValue(make);
		this.model = trimValue(model);
		this.capacityKg = capacityKg;
		this.currentOdometerKm = currentOdometerKm;
		if (status != null) {
			this.status = status;
		}
	}

	public void deactivate() {
		this.active = false;
		this.status = VehicleStatus.INACTIVE;
	}

	public void markOnDelivery() {
		this.status = VehicleStatus.ON_DELIVERY;
	}

	public void markAvailable() {
		if (this.active) {
			this.status = VehicleStatus.AVAILABLE;
		}
	}

	public void updateOdometerIfNewer(BigDecimal newOdometerKm) {
		if (newOdometerKm != null && newOdometerKm.compareTo(this.currentOdometerKm) > 0) {
			this.currentOdometerKm = newOdometerKm;
		}
	}

	public Long getId() {
		return id;
	}

	public String getRegistrationNumber() {
		return registrationNumber;
	}

	public String getVehicleType() {
		return vehicleType;
	}

	public String getMake() {
		return make;
	}

	public String getModel() {
		return model;
	}

	public BigDecimal getCapacityKg() {
		return capacityKg;
	}

	public BigDecimal getCurrentOdometerKm() {
		return currentOdometerKm;
	}

	public VehicleStatus getStatus() {
		return status;
	}

	public boolean isActive() {
		return active;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
