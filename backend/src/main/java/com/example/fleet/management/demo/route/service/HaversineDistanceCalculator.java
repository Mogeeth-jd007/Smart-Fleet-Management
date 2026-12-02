package com.example.fleet.management.demo.route.service;

import java.math.BigDecimal;
import org.springframework.stereotype.Service;

/**
 * Straight-line (great-circle) Haversine distance approximation used in MVP route planning.
 */
@Service
public class HaversineDistanceCalculator implements DistanceCalculator {

	private static final double EARTH_RADIUS_KM = 6371.0;

	@Override
	public double distanceKm(BigDecimal lat1, BigDecimal lon1, BigDecimal lat2, BigDecimal lon2) {
		double dLat = Math.toRadians(lat2.doubleValue() - lat1.doubleValue());
		double dLon = Math.toRadians(lon2.doubleValue() - lon1.doubleValue());

		double radLat1 = Math.toRadians(lat1.doubleValue());
		double radLat2 = Math.toRadians(lat2.doubleValue());

		double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
			+ Math.cos(radLat1) * Math.cos(radLat2) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
		double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
		return EARTH_RADIUS_KM * c;
	}

	@Override
	public String distanceType() {
		return "STRAIGHT_LINE_HAVERSINE";
	}
}
