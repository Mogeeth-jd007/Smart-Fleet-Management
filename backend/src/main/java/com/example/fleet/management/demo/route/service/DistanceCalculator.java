package com.example.fleet.management.demo.route.service;

import java.math.BigDecimal;

/**
 * Service abstraction for distance calculations so a road-routing provider can replace
 * straight-line approximation in a future release without changing route orchestration.
 */
public interface DistanceCalculator {

	double distanceKm(BigDecimal lat1, BigDecimal lon1, BigDecimal lat2, BigDecimal lon2);

	String distanceType();
}
