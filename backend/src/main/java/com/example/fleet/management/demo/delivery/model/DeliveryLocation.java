package com.example.fleet.management.demo.delivery.model;

import jakarta.persistence.Embeddable;

/**
 * Bounded value object representing a delivery pickup or destination stop.
 */
@Embeddable
public class DeliveryLocation {

	private String label;
	private String address;

	protected DeliveryLocation() {
	}

	public DeliveryLocation(String label, String address) {
		this.label = label != null ? label.trim() : null;
		this.address = address != null ? address.trim() : null;
	}

	public String getLabel() {
		return label;
	}

	public String getAddress() {
		return address;
	}
}
