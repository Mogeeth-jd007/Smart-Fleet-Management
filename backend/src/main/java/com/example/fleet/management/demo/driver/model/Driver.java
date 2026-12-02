package com.example.fleet.management.demo.driver.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;

/**
 * Persisted fleet driver record.
 */
@Entity
@Table(name = "drivers")
public class Driver {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "full_name", nullable = false, length = 120)
	private String fullName;

	@Column(nullable = false, length = 32)
	private String phone;

	@Column(name = "licence_number", nullable = false, unique = true, length = 64)
	private String licenceNumber;

	@Column(name = "licence_expiry_date", nullable = false)
	private LocalDate licenceExpiryDate;

	@Column(nullable = false)
	private boolean active = true;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Driver() {
	}

	public Driver(
		String fullName,
		String phone,
		String licenceNumber,
		LocalDate licenceExpiryDate,
		boolean active
	) {
		this.fullName = trimValue(fullName);
		this.phone = normalizePhone(phone);
		this.licenceNumber = normalizeLicenceNumber(licenceNumber);
		this.licenceExpiryDate = licenceExpiryDate;
		this.active = active;
	}

	public static String normalizeLicenceNumber(String value) {
		if (value == null) {
			return null;
		}
		return value.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
	}

	public static String normalizePhone(String value) {
		if (value == null) {
			return null;
		}
		return value.trim().replaceAll("[\\s()-]+", "");
	}

	private static String trimValue(String value) {
		return value == null ? null : value.trim();
	}

	@PrePersist
	void onCreate() {
		Instant now = Instant.now();
		this.createdAt = now;
		this.updatedAt = now;
		this.phone = normalizePhone(this.phone);
		this.licenceNumber = normalizeLicenceNumber(this.licenceNumber);
	}

	@PreUpdate
	void onUpdate() {
		this.updatedAt = Instant.now();
		this.phone = normalizePhone(this.phone);
		this.licenceNumber = normalizeLicenceNumber(this.licenceNumber);
	}

	public void updateDetails(
		String fullName,
		String phone,
		String licenceNumber,
		LocalDate licenceExpiryDate
	) {
		this.fullName = trimValue(fullName);
		this.phone = normalizePhone(phone);
		this.licenceNumber = normalizeLicenceNumber(licenceNumber);
		this.licenceExpiryDate = licenceExpiryDate;
	}

	public void deactivate() {
		this.active = false;
	}

	public boolean isLicenceExpired(LocalDate referenceDate) {
		return licenceExpiryDate.isBefore(referenceDate);
	}

	public boolean isEligibleForAssignment(LocalDate referenceDate) {
		return active && !isLicenceExpired(referenceDate);
	}

	public Long getId() {
		return id;
	}

	public String getFullName() {
		return fullName;
	}

	public String getPhone() {
		return phone;
	}

	public String getLicenceNumber() {
		return licenceNumber;
	}

	public LocalDate getLicenceExpiryDate() {
		return licenceExpiryDate;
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
