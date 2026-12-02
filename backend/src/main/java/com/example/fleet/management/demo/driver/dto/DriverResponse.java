package com.example.fleet.management.demo.driver.dto;

import com.example.fleet.management.demo.driver.model.Driver;
import java.time.Instant;
import java.time.LocalDate;

/**
 * API response representation of a fleet driver.
 */
public record DriverResponse(
	Long id,
	String fullName,
	String phone,
	String licenceNumber,
	LocalDate licenceExpiryDate,
	boolean licenceExpired,
	boolean eligibleForAssignment,
	boolean active,
	Instant createdAt,
	Instant updatedAt
) {
	public static DriverResponse from(Driver driver, LocalDate referenceDate) {
		return new DriverResponse(
			driver.getId(),
			driver.getFullName(),
			driver.getPhone(),
			driver.getLicenceNumber(),
			driver.getLicenceExpiryDate(),
			driver.isLicenceExpired(referenceDate),
			driver.isEligibleForAssignment(referenceDate),
			driver.isActive(),
			driver.getCreatedAt(),
			driver.getUpdatedAt()
		);
	}
}
