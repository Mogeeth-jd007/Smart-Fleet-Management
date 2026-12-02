package com.example.fleet.management.demo.dashboard.service;

import com.example.fleet.management.demo.common.exception.BusinessValidationException;
import com.example.fleet.management.demo.common.validation.DateFilterParser;
import com.example.fleet.management.demo.dashboard.dto.DashboardSummaryResponse;
import com.example.fleet.management.demo.dashboard.dto.DashboardSummaryResponse.DeliverySummary;
import com.example.fleet.management.demo.dashboard.dto.DashboardSummaryResponse.FuelSummary;
import com.example.fleet.management.demo.dashboard.dto.DashboardSummaryResponse.MaintenanceSummary;
import com.example.fleet.management.demo.dashboard.dto.DashboardSummaryResponse.VehicleSummary;
import com.example.fleet.management.demo.delivery.model.DeliveryStatus;
import com.example.fleet.management.demo.delivery.repository.DeliveryRepository;
import com.example.fleet.management.demo.delivery.repository.DeliveryStatusHistoryRepository;
import com.example.fleet.management.demo.fuel.repository.FuelRecordRepository;
import com.example.fleet.management.demo.fuel.repository.FuelRecordRepository.FuelPeriodAggregate;
import com.example.fleet.management.demo.maintenance.repository.MaintenanceRecordRepository;
import com.example.fleet.management.demo.maintenance.repository.MaintenanceRecordRepository.MaintenanceReminderCounts;
import com.example.fleet.management.demo.vehicle.model.VehicleStatus;
import com.example.fleet.management.demo.vehicle.repository.VehicleRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Aggregates real operational dashboard metrics using SQL group-by and aggregate queries.
 */
@Service
public class DashboardService {

	private static final String CURRENCY = "INR";

	private final VehicleRepository vehicleRepository;
	private final DeliveryRepository deliveryRepository;
	private final DeliveryStatusHistoryRepository historyRepository;
	private final FuelRecordRepository fuelRecordRepository;
	private final MaintenanceRecordRepository maintenanceRecordRepository;
	private final Clock clock;
	private final BigDecimal dueSoonThresholdKm;

	public DashboardService(
		VehicleRepository vehicleRepository,
		DeliveryRepository deliveryRepository,
		DeliveryStatusHistoryRepository historyRepository,
		FuelRecordRepository fuelRecordRepository,
		MaintenanceRecordRepository maintenanceRecordRepository,
		Clock clock,
		@Value("${app.maintenance.due-soon-threshold-km:500}") BigDecimal dueSoonThresholdKm
	) {
		this.vehicleRepository = vehicleRepository;
		this.deliveryRepository = deliveryRepository;
		this.historyRepository = historyRepository;
		this.fuelRecordRepository = fuelRecordRepository;
		this.maintenanceRecordRepository = maintenanceRecordRepository;
		this.clock = clock;
		this.dueSoonThresholdKm = dueSoonThresholdKm;
	}

	@Transactional(readOnly = true)
	public DashboardSummaryResponse getSummary(String dateFromParam, String dateToParam) {
		LocalDate todayUtc = LocalDate.now(clock);
		LocalDate defaultFrom = todayUtc.minusDays(29);

		Instant fromInstant = (dateFromParam != null && !dateFromParam.isBlank())
			? DateFilterParser.parseStartInclusive(dateFromParam, "dateFrom")
			: defaultFrom.atStartOfDay(ZoneOffset.UTC).toInstant();

		Instant toInstant = (dateToParam != null && !dateToParam.isBlank())
			? DateFilterParser.parseEndInclusive(dateToParam, "dateTo")
			: todayUtc.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().minusNanos(1);

		if (fromInstant.isAfter(toInstant)) {
			throw new BusinessValidationException(
				"Invalid date range",
				Map.of("dateTo", "End date must be on or after start date")
			);
		}

		LocalDate resolvedFrom = fromInstant.atZone(ZoneOffset.UTC).toLocalDate();
		LocalDate resolvedTo = toInstant.atZone(ZoneOffset.UTC).toLocalDate();

		VehicleSummary vehicleSummary = aggregateVehicles();
		DeliverySummary deliverySummary = aggregateDeliveries(fromInstant, toInstant);
		FuelSummary fuelSummary = aggregateFuel(fromInstant, toInstant);
		MaintenanceSummary maintenanceSummary = aggregateMaintenance();

		Map<String, String> definitions = Map.of(
			"vehicles", "Excludes deactivated (active=false) vehicles.",
			"completedInPeriod", "Counts deliveries transitioned to DELIVERED within the UTC date range.",
			"deliveriesInProgress", "Current deliveries in ASSIGNED or IN_TRANSIT status.",
			"fuel", "Aggregates fuel_records with recorded_at inside the UTC date range."
		);

		return new DashboardSummaryResponse(
			resolvedFrom,
			resolvedTo,
			CURRENCY,
			vehicleSummary,
			deliverySummary,
			fuelSummary,
			maintenanceSummary,
			definitions
		);
	}

	private VehicleSummary aggregateVehicles() {
		Map<VehicleStatus, Long> counts = new EnumMap<>(VehicleStatus.class);
		for (VehicleRepository.VehicleStatusCount row : vehicleRepository.countActiveVehiclesByStatus()) {
			counts.put(row.getStatus(), row.getTotal());
		}

		long available = counts.getOrDefault(VehicleStatus.AVAILABLE, 0L);
		long onDelivery = counts.getOrDefault(VehicleStatus.ON_DELIVERY, 0L);
		long underMaintenance = counts.getOrDefault(VehicleStatus.UNDER_MAINTENANCE, 0L);
		long totalActive = available + onDelivery + underMaintenance;

		return new VehicleSummary(totalActive, available, onDelivery, underMaintenance);
	}

	private DeliverySummary aggregateDeliveries(Instant fromInstant, Instant toInstant) {
		Map<String, Long> breakdown = new LinkedHashMap<>();
		for (DeliveryStatus status : DeliveryStatus.values()) {
			breakdown.put(status.name(), 0L);
		}
		for (DeliveryRepository.DeliveryStatusCount row : deliveryRepository.countDeliveriesByStatus()) {
			breakdown.put(row.getStatus().name(), row.getTotal());
		}

		long inProgress = breakdown.getOrDefault(DeliveryStatus.ASSIGNED.name(), 0L)
			+ breakdown.getOrDefault(DeliveryStatus.IN_TRANSIT.name(), 0L);
		long completedInPeriod = historyRepository.countCompletedDeliveriesInPeriod(fromInstant, toInstant);

		return new DeliverySummary(inProgress, completedInPeriod, breakdown);
	}

	private FuelSummary aggregateFuel(Instant fromInstant, Instant toInstant) {
		FuelPeriodAggregate agg = fuelRecordRepository.summarizeFuelInPeriod(fromInstant, toInstant);
		long count = agg != null ? agg.getRecordCount() : 0L;
		BigDecimal litres = agg != null && agg.getTotalLitres() != null
			? agg.getTotalLitres().setScale(2, RoundingMode.HALF_UP)
			: BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
		BigDecimal cost = agg != null && agg.getTotalCost() != null
			? agg.getTotalCost().setScale(2, RoundingMode.HALF_UP)
			: BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

		return new FuelSummary(count, litres, cost);
	}

	private MaintenanceSummary aggregateMaintenance() {
		MaintenanceReminderCounts counts = maintenanceRecordRepository.countActiveVehicleReminders(dueSoonThresholdKm);
		long overdue = counts != null ? counts.getOverdueCount() : 0L;
		long dueSoon = counts != null ? counts.getDueSoonCount() : 0L;
		return new MaintenanceSummary(overdue, dueSoon, dueSoonThresholdKm);
	}
}
