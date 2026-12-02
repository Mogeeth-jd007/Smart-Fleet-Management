package com.example.fleet.management.demo.maintenance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.fleet.management.demo.common.exception.ConflictException;
import com.example.fleet.management.demo.maintenance.dto.CreateMaintenanceRecordRequest;
import com.example.fleet.management.demo.maintenance.dto.MaintenanceRecordResponse;
import com.example.fleet.management.demo.maintenance.dto.VehicleMaintenanceOverviewResponse;
import com.example.fleet.management.demo.maintenance.model.MaintenanceRecord;
import com.example.fleet.management.demo.maintenance.model.ServiceDueStatus;
import com.example.fleet.management.demo.maintenance.repository.MaintenanceRecordRepository;
import com.example.fleet.management.demo.maintenance.service.MaintenanceService;
import com.example.fleet.management.demo.vehicle.model.Vehicle;
import com.example.fleet.management.demo.vehicle.model.VehicleStatus;
import com.example.fleet.management.demo.vehicle.repository.VehicleRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class MaintenanceServiceTest {

	private MaintenanceRecordRepository maintenanceRecordRepository;
	private VehicleRepository vehicleRepository;
	private MaintenanceService service;

	@BeforeEach
	void setUp() {
		maintenanceRecordRepository = mock(MaintenanceRecordRepository.class);
		vehicleRepository = mock(VehicleRepository.class);
		service = new MaintenanceService(maintenanceRecordRepository, vehicleRepository, new BigDecimal("500"));
	}

	@Test
	void createMaintenanceRecordCalculatesNextServiceOdometer() {
		Vehicle vehicle = sampleVehicle(1L, "TN09AB1000", "20000.00", VehicleStatus.AVAILABLE);
		when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
		when(maintenanceRecordRepository.save(any(MaintenanceRecord.class))).thenAnswer(inv -> {
			MaintenanceRecord rec = inv.getArgument(0);
			ReflectionTestUtils.setField(rec, "id", 10L);
			return rec;
		});

		MaintenanceRecordResponse response = service.createMaintenanceRecord(new CreateMaintenanceRecordRequest(
			1L,
			LocalDate.of(2026, 12, 1),
			new BigDecimal("20500.00"),
			"Periodic engine oil & brake inspection",
			new BigDecimal("6500.00"),
			new BigDecimal("10000.00")
		));

		assertEquals(new BigDecimal("30500.00"), response.nextServiceOdometerKm());
		assertEquals("INR", response.currency());
		assertEquals(new BigDecimal("20500.00"), vehicle.getCurrentOdometerKm());
		verify(vehicleRepository).save(vehicle);
	}

	@Test
	void createMaintenanceRecordRejectsInactiveVehicle() {
		Vehicle inactive = sampleVehicle(1L, "TN09IN9999", "10000.00", VehicleStatus.INACTIVE);
		when(vehicleRepository.findById(1L)).thenReturn(Optional.of(inactive));

		assertThrows(ConflictException.class, () -> service.createMaintenanceRecord(
			new CreateMaintenanceRecordRequest(
				1L,
				LocalDate.of(2026, 12, 1),
				new BigDecimal("10000.00"),
				"Service",
				new BigDecimal("1500.00"),
				new BigDecimal("5000.00")
			)
		));
	}

	@Test
	void overviewComputesNotDueDueSoonOverdueAndNoRecord() {
		Vehicle notDueV = sampleVehicle(1L, "TN09AB1111", "12000.00", VehicleStatus.AVAILABLE);
		Vehicle dueSoonV = sampleVehicle(2L, "TN09AB2222", "19700.00", VehicleStatus.AVAILABLE);
		Vehicle overdueV = sampleVehicle(3L, "TN09AB3333", "20200.00", VehicleStatus.AVAILABLE);
		Vehicle noRecordV = sampleVehicle(4L, "TN09AB4444", "5000.00", VehicleStatus.AVAILABLE);

		when(vehicleRepository.findByActiveTrueOrderByRegistrationNumberAsc())
			.thenReturn(List.of(notDueV, dueSoonV, overdueV, noRecordV));

		// Each serviced at 10000 with 10000 interval -> next service = 20000
		MaintenanceRecord r1 = new MaintenanceRecord(
			1L, LocalDate.of(2026, 10, 1), new BigDecimal("10000.00"), "Service",
			new BigDecimal("5000.00"), new BigDecimal("10000.00")
		);
		MaintenanceRecord r2 = new MaintenanceRecord(
			2L, LocalDate.of(2026, 10, 1), new BigDecimal("10000.00"), "Service",
			new BigDecimal("5000.00"), new BigDecimal("10000.00")
		);
		MaintenanceRecord r3 = new MaintenanceRecord(
			3L, LocalDate.of(2026, 10, 1), new BigDecimal("10000.00"), "Service",
			new BigDecimal("5000.00"), new BigDecimal("10000.00")
		);

		when(maintenanceRecordRepository
			.findByVehicleIdInOrderByServiceDateDescOdometerAtServiceKmDescIdDesc(List.of(1L, 2L, 3L, 4L)))
			.thenReturn(List.of(r1, r2, r3));

		List<VehicleMaintenanceOverviewResponse> all = service.getMaintenanceOverview(null, null);
		assertEquals(4, all.size());

		assertEquals(ServiceDueStatus.NOT_DUE, all.get(0).dueStatus());
		assertEquals(new BigDecimal("8000.00"), all.get(0).remainingKm());

		assertEquals(ServiceDueStatus.DUE_SOON, all.get(1).dueStatus());
		assertEquals(new BigDecimal("300.00"), all.get(1).remainingKm());

		assertEquals(ServiceDueStatus.OVERDUE, all.get(2).dueStatus());
		assertEquals(new BigDecimal("-200.00"), all.get(2).remainingKm());

		assertEquals(ServiceDueStatus.NO_SERVICE_RECORD, all.get(3).dueStatus());

		List<VehicleMaintenanceOverviewResponse> overdueOnly = service.getMaintenanceOverview(null, ServiceDueStatus.OVERDUE);
		assertEquals(1, overdueOnly.size());
		assertEquals(3L, overdueOnly.get(0).vehicleId());
	}

	private Vehicle sampleVehicle(Long id, String reg, String odometer, VehicleStatus status) {
		Vehicle v = new Vehicle(
			reg, "TRUCK", "Tata", "Prima",
			new BigDecimal("2000"), new BigDecimal(odometer), status
		);
		ReflectionTestUtils.setField(v, "id", id);
		return v;
	}
}
