package com.example.fleet.management.demo.dashboard.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/**
 * Aggregated operational metrics returned by GET /api/dashboard/summary.
 */
public record DashboardSummaryResponse(
	LocalDate dateFrom,
	LocalDate dateTo,
	String currency,
	VehicleSummary vehicles,
	DeliverySummary deliveries,
	FuelSummary fuel,
	MaintenanceSummary maintenance,
	Map<String, String> metricDefinitions
) {
	public record VehicleSummary(
		long totalActive,
		long available,
		long onDelivery,
		long underMaintenance
	) {
	}

	public record DeliverySummary(
		long inProgress,
		long completedInPeriod,
		Map<String, Long> statusBreakdown
	) {
	}

	public record FuelSummary(
		long recordCountInPeriod,
		BigDecimal totalLitresInPeriod,
		BigDecimal totalCostInPeriod
	) {
	}

	public record MaintenanceSummary(
		long overdueCount,
		long dueSoonCount,
		BigDecimal dueSoonThresholdKm
	) {
	}
}
