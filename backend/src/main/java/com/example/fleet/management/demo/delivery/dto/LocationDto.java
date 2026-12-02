package com.example.fleet.management.demo.delivery.dto;

import com.example.fleet.management.demo.delivery.model.DeliveryLocation;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Pickup or destination location DTO matching the MVP API specification.
 */
public record LocationDto(
	@NotBlank(message = "Location label is required")
	@Size(max = 120, message = "Label must be at most 120 characters")
	String label,

	@NotBlank(message = "Location address is required")
	@Size(max = 500, message = "Address must be at most 500 characters")
	String address
) {
	public static LocationDto from(DeliveryLocation location) {
		return new LocationDto(location.getLabel(), location.getAddress());
	}

	public DeliveryLocation toEntity() {
		return new DeliveryLocation(label, address);
	}
}
