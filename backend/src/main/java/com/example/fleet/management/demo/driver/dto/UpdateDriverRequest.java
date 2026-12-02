package com.example.fleet.management.demo.driver.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Request payload for updating a driver (PUT /api/drivers/{id}).
 */
public record UpdateDriverRequest(
	@NotBlank(message = "Full name is required")
	@Size(max = 120, message = "Full name must be at most 120 characters")
	String fullName,

	@NotBlank(message = "Phone number is required")
	@Size(max = 32, message = "Phone number must be at most 32 characters")
	@Pattern(regexp = "^[+]?[0-9\\s()-]{7,20}$", message = "Phone number format is invalid")
	String phone,

	@NotBlank(message = "Licence number is required")
	@Size(max = 64, message = "Licence number must be at most 64 characters")
	String licenceNumber,

	@NotNull(message = "Licence expiry date is required")
	LocalDate licenceExpiryDate
) {
}
