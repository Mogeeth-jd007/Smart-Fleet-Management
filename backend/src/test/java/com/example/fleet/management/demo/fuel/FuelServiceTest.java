package com.example.fleet.management.demo.fuel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.fleet.management.demo.common.exception.BusinessValidationException;
import com.example.fleet.management.demo.common.exception.ConflictException;
import com.example.fleet.management.demo.fuel.dto.CreateFuelRecordRequest;
import com.example.fleet.management.demo.fuel.dto.FuelRecordResponse;
import com.example.fleet.management.demo.fuel.dto.VehicleFuelSummaryResponse;
import com.example.fleet.management.demo.fuel.model.FuelRecord;
import com.example.fleet.management.demo.fuel.repository.FuelRecordRepository;
import com.example.fleet.management.demo.fuel.service.FuelService;
import com.example.fleet.management.demo.vehicle.model.Vehicle;
import com.example.fleet.management.demo.vehicle.model.VehicleStatus;
import com.example.fleet.management.demo.vehicle.repository.VehicleRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

class FuelServiceTest {

	private FuelRecordRepository fuelRecordRepository;
	private VehicleRepository vehicleRepository;
	private FuelService service;

	@BeforeEach
	void setUp() {
		fuelRecordRepository = mock(FuelRecordRepository.class);
		vehicleRepository = mock(VehicleRepository.class);
		service = new FuelService(fuelRecordRepository, vehicleRepository);
	}

	@Test
	void createFuelRecordUpdatesVehicleOdometerWhenNewer() {
		Vehicle vehicle = sampleVehicle(1L, "10000.00", VehicleStatus.AVAILABLE);
		when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
		when(fuelRecordRepository.findFirstByVehicleIdOrderByOdometerKmDesc(1L)).thenReturn(Optional.empty());
		when(fuelRecordRepository.findFirstByVehicleIdOrderByRecordedAtDescIdDesc(1L)).thenReturn(Optional.empty());
		when(fuelRecordRepository.save(any(FuelRecord.class))).thenAnswer(inv -> {
			FuelRecord r = inv.getArgument(0);
			ReflectionTestUtils.setField(r, "id", 10L);
			return r;
		});

		FuelRecordResponse response = service.createFuelRecord(new CreateFuelRecordRequest(
			1L,
			Instant.parse("2026-12-02T09:00:00Z"),
			new BigDecimal("10450.00"),
			new BigDecimal("45.00"),
			new BigDecimal("4500.00")
		), 2L);

		assertEquals(10L, response.id());
		assertEquals("INR", response.currency());
		assertEquals(new BigDecimal("10450.00"), vehicle.getCurrentOdometerKm());
		verify(vehicleRepository).save(vehicle);
	}

	@Test
	void createFuelRecordRejectsDecreasingOdometer() {
		Vehicle vehicle = sampleVehicle(1L, "10500.00", VehicleStatus.AVAILABLE);
		FuelRecord latest = new FuelRecord(
			1L, Instant.parse("2026-12-01T09:00:00Z"),
			new BigDecimal("10600.00"), new BigDecimal("30.00"), new BigDecimal("3000.00"), 2L
		);

		when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
		when(fuelRecordRepository.findFirstByVehicleIdOrderByOdometerKmDesc(1L)).thenReturn(Optional.of(latest));

		assertThrows(BusinessValidationException.class, () -> service.createFuelRecord(new CreateFuelRecordRequest(
			1L,
			Instant.parse("2026-12-02T09:00:00Z"),
			new BigDecimal("10550.00"),
			new BigDecimal("25.00"),
			new BigDecimal("2500.00")
		), 2L));
	}

	@Test
	void createFuelRecordRejectsInactiveVehicle() {
		Vehicle inactive = sampleVehicle(1L, "10000.00", VehicleStatus.INACTIVE);
		when(vehicleRepository.findById(1L)).thenReturn(Optional.of(inactive));

		assertThrows(ConflictException.class, () -> service.createFuelRecord(new CreateFuelRecordRequest(
			1L, Instant.parse("2026-12-02T09:00:00Z"),
			new BigDecimal("10100.00"), new BigDecimal("20.00"), new BigDecimal("2000.00")
		), 2L));
	}

	@Test
	@SuppressWarnings("unchecked")
	void fuelSummaryWithSingleReadingOmitsMileage() {
		Vehicle vehicle = sampleVehicle(1L, "10000.00", VehicleStatus.AVAILABLE);
		FuelRecord single = new FuelRecord(
			1L, Instant.parse("2026-12-01T09:00:00Z"),
			new BigDecimal("10000.00"), new BigDecimal("50.00"), new BigDecimal("5000.00"), 2L
		);
		when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
		when(fuelRecordRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(single));

		VehicleFuelSummaryResponse summary = service.getVehicleFuelSummary(1L, null, null);
		assertEquals(1, summary.recordCount());
		assertEquals(new BigDecimal("50.00"), summary.totalFuelLitres());
		assertEquals(new BigDecimal("5000.00"), summary.totalCost());
		assertFalse(summary.mileageAvailable());
		assertNull(summary.mileageKmPerLitre());
		assertNull(summary.costPerKm());
	}

	@Test
	@SuppressWarnings("unchecked")
	void fuelSummaryCalculatesIntervalMileageAndCostPerKm() {
		Vehicle vehicle = sampleVehicle(1L, "10600.00", VehicleStatus.AVAILABLE);
		FuelRecord r1 = new FuelRecord(
			1L, Instant.parse("2026-12-01T09:00:00Z"),
			new BigDecimal("10000.00"), new BigDecimal("40.00"), new BigDecimal("4000.00"), 2L
		);
		FuelRecord r2 = new FuelRecord(
			1L, Instant.parse("2026-12-02T09:00:00Z"),
			new BigDecimal("10600.00"), new BigDecimal("50.00"), new BigDecimal("4800.00"), 2L
		);
		when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
		when(fuelRecordRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(r1, r2));

		VehicleFuelSummaryResponse summary = service.getVehicleFuelSummary(1L, null, null);
		assertTrue(summary.mileageAvailable());
		assertEquals(new BigDecimal("600.00"), summary.intervalDistanceKm());
		// 600 km / 50 L = 12.00 km/L; 4800 INR / 600 km = 8.00 INR/km
		assertEquals(new BigDecimal("12.00"), summary.mileageKmPerLitre());
		assertEquals(new BigDecimal("8.00"), summary.costPerKm());
		assertEquals(new BigDecimal("90.00"), summary.totalFuelLitres());
		assertEquals(new BigDecimal("8800.00"), summary.totalCost());
	}

	private Vehicle sampleVehicle(Long id, String odometer, VehicleStatus status) {
		Vehicle v = new Vehicle(
			"TN09AB1234", "TRUCK", "Tata", "Prima",
			new BigDecimal("2000"), new BigDecimal(odometer), status
		);
		ReflectionTestUtils.setField(v, "id", id);
		return v;
	}
}
