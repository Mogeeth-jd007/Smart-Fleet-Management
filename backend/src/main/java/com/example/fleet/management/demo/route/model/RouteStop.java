package com.example.fleet.management.demo.route.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/**
 * Individual ordered stop belonging to a saved route plan.
 */
@Entity
@Table(name = "route_stops")
public class RouteStop {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "route_plan_id", nullable = false)
	private Long routePlanId;

	@Column(name = "stop_id", nullable = false, length = 64)
	private String stopId;

	@Column(name = "stop_order", nullable = false)
	private int stopOrder;

	@Column(name = "original_order", nullable = false)
	private int originalOrder;

	@Column(nullable = false, length = 120)
	private String label;

	@Column(nullable = false, length = 500)
	private String address;

	@Column(precision = 9, scale = 6)
	private BigDecimal latitude;

	@Column(precision = 9, scale = 6)
	private BigDecimal longitude;

	protected RouteStop() {
	}

	public RouteStop(
		Long routePlanId,
		String stopId,
		int stopOrder,
		int originalOrder,
		String label,
		String address,
		BigDecimal latitude,
		BigDecimal longitude
	) {
		this.routePlanId = routePlanId;
		this.stopId = stopId;
		this.stopOrder = stopOrder;
		this.originalOrder = originalOrder;
		this.label = label != null ? label.trim() : null;
		this.address = address != null ? address.trim() : null;
		this.latitude = latitude;
		this.longitude = longitude;
	}

	public Long getId() {
		return id;
	}

	public Long getRoutePlanId() {
		return routePlanId;
	}

	public String getStopId() {
		return stopId;
	}

	public int getStopOrder() {
		return stopOrder;
	}

	public int getOriginalOrder() {
		return originalOrder;
	}

	public String getLabel() {
		return label;
	}

	public String getAddress() {
		return address;
	}

	public BigDecimal getLatitude() {
		return latitude;
	}

	public BigDecimal getLongitude() {
		return longitude;
	}
}
