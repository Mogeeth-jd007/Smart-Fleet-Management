package com.example.fleet.management.demo.dashboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.example.fleet.management.demo.common.exception.BusinessValidationException;
import com.example.fleet.management.demo.dashboard.dto.DashboardSummaryResponse;
import com.example.fleet.management.demo.dashboard.service.DashboardService;
import com.example.fleet.management.demo.delivery.model.DeliveryStatus;
import com.example.fleet.management.demo.delivery.repository.DeliveryRepository;
import com.example.fleet.management.demo.delivery.repository.DeliveryStatusHistoryRepository;
import com.example.fleet.management.demo.fuel.repository.FuelRecordRepository;
import com.example.fleet.management.demo.maintenance.repository.MaintenanceRecordRepository;
import com.example.fleet.management.demo.vehicle.model.VehicleStatus;
import com.example.fleet.management.demo.vehicle.repository.VehicleRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DashboardServiceTest {

	private static final Clock FIXED_CLOCK =
		Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC);

	private VehicleRepository vehicleRepository;
	private DeliveryRepository deliveryRepository;
	private DeliveryStatusHistoryRepository historyRepository;
	private FuelRecordRepository fuelRecordRepository;
	private MaintenanceRecordRepository maintenanceRecordRepository;
	private DashboardService service;

	@BeforeEach
	void setUp() {
		vehicleRepository = mock(VehicleRepository.class);
		deliveryRepository = mock(DeliveryRepository.class);
		historyRepository = mock(DeliveryStatusHistoryRepository.class);
		fuelRecordRepository = mock(FuelRecordRepository.class);
		maintenanceRecordRepository = mock(MaintenanceRecordRepository.class);
		service = new DashboardService(
			vehicleRepository,
			deliveryRepository,
			historyRepository,
			fuelRecordRepository,
			maintenanceRecordRepository,
			FIXED_CLOCK,
			new BigDecimal("500")
		);
	}

	@Test
	void emptyDatasetReturnsZeroCountsAndDefaultDateRange() {
		when(vehicleRepository.countActiveVehiclesByStatus()).thenReturn(List.of());
		when(deliveryRepository.countDeliveriesByStatus()).thenReturn(List.of());
		when(historyRepository.countCompletedDeliveriesInPeriod(any(), any())).thenReturn(0L);
		when(fuelRecordRepository.summarizeFuelInPeriod(any(), any())).thenReturn(null);
		when(maintenanceRecordRepository.countActiveVehicleReminders(any())).thenReturn(null);

		DashboardSummaryResponse summary = service.getSummary(null, null);
		assertEquals(LocalDate.of(2026, 11, 3), summary.dateFrom());
		assertEquals(LocalDate.of(2026, 12, 2), summary.dateTo());
		assertEquals(0L, summary.vehicles().totalActive());
		assertEquals(0L, summary.deliveries().inProgress());
		assertEquals(0L, summary.deliveries().completedInPeriod());
		assertEquals(new BigDecimal("0.00"), summary.fuel().totalCostInPeriod());
		assertEquals(0L, summary.maintenance().overdueCount());
	}

	@Test
	void aggregatesVehicleDeliveryFuelAndMaintenanceCounts() {
		when(vehicleRepository.countActiveVehiclesByStatus()).thenReturn(List.of(
			vehicleCount(VehicleStatus.AVAILABLE, 3),
			vehicleCount(VehicleStatus.ON_DELIVERY, 2),
			vehicleCount(VehicleStatus.UNDER_MAINTENANCE, 1)
		));
		when(deliveryRepository.countDeliveriesByStatus()).thenReturn(List.of(
			deliveryCount(DeliveryStatus.PENDING, 4),
			deliveryCount(DeliveryStatus.ASSIGNED, 1),
			deliveryCount(DeliveryStatus.IN_TRANSIT, 2),
			deliveryCount(DeliveryStatus.DELIVERED, 5)
		));
		when(historyRepository.countCompletedDeliveriesInPeriod(any(), any())).thenReturn(5L);
		when(fuelRecordRepository.summarizeFuelInPeriod(any(), any())).thenReturn(
			new FuelRecordRepository.FuelPeriodAggregate() {
				@Override
				public long getRecordCount() {
					return 4L;
				}

				@Override
				public BigDecimal getTotalLitres() {
					return new BigDecimal("180.5");
				}

				@Override
				public BigDecimal getTotalCost() {
					return new BigDecimal("17500.25");
				}
			}
		);
		when(maintenanceRecordRepository.countActiveVehicleReminders(any())).thenReturn(
			new MaintenanceRecordRepository.MaintenanceReminderCounts() {
				@Override
				public long getOverdueCount() {
					return 1L;
				}

				@Override
				public long getDueSoonCount() {
					return 2L;
				}
			}
		);

		DashboardSummaryResponse summary = service.getSummary("2026-12-01", "2026-12-02");
		assertEquals(6L, summary.vehicles().totalActive());
		assertEquals(3L, summary.vehicles().available());
		assertEquals(2L, summary.vehicles().onDelivery());
		assertEquals(1L, summary.vehicles().underMaintenance());
		assertEquals(3L, summary.deliveries().inProgress());
		assertEquals(5L, summary.deliveries().completedInPeriod());
		assertEquals(new BigDecimal("17500.25"), summary.fuel().totalCostInPeriod());
		assertEquals(1L, summary.maintenance().overdueCount());
		assertEquals(2L, summary.maintenance().dueSoonCount());
	}

	@Test
	void invalidOrReversedDateRangeThrowsValidationError() {
		assertThrows(BusinessValidationException.class, () -> service.getSummary("not-a-date", null));
		assertThrows(BusinessValidationException.class, () -> service.getSummary("2026-12-10", "2026-12-01"));
	}

	private VehicleRepository.VehicleStatusCount vehicleCount(VehicleStatus status, long total) {
		return new VehicleRepository.VehicleStatusCount() {
			@Override
			public VehicleStatus getStatus() {
				return status;
			}

			@Override
			public long getTotal() {
				return total;
			}
		};
	}

	private DeliveryRepository.DeliveryStatusCount deliveryCount(DeliveryStatus status, long total) {
		return new DeliveryRepository.DeliveryStatusCount() {
			@Override
			public DeliveryStatus getStatus() {
				return status;
			}

			@Override
			public long getTotal() {
				return total;
			}
		};
	}
}
