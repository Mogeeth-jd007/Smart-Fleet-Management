package com.example.fleet.management.demo.tracking.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Persisted simulated GPS sample for a vehicle.
 */
@Entity
@Table(name = "gps_locations")
public class GpsLocation {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "vehicle_id", nullable = false)
	private Long vehicleId;

	@Column(nullable = false, precision = 9, scale = 6)
	private BigDecimal latitude;

	@Column(nullable = false, precision = 9, scale = 6)
	private BigDecimal longitude;

	@Column(name = "speed_kph", nullable = false, precision = 6, scale = 2)
	private BigDecimal speedKph;

	@Column(name = "recorded_at", nullable = false)
	private Instant recordedAt;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 32)
	private LocationSource source;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected GpsLocation() {
	}

	public GpsLocation(
		Long vehicleId,
		BigDecimal latitude,
		BigDecimal longitude,
		BigDecimal speedKph,
		Instant recordedAt,
		LocationSource source
	) {
		this.vehicleId = vehicleId;
		this.latitude = latitude;
		this.longitude = longitude;
		this.speedKph = speedKph;
		this.recordedAt = recordedAt;
		this.source = source;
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

	public BigDecimal getLatitude() {
		return latitude;
	}

	public BigDecimal getLongitude() {
		return longitude;
	}

	public BigDecimal getSpeedKph() {
		return speedKph;
	}

	public Instant getRecordedAt() {
		return recordedAt;
	}

	public LocationSource getSource() {
		return source;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
