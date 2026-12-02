package com.example.fleet.management.demo.delivery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.fleet.management.demo.auth.repository.UserRepository;
import com.example.fleet.management.demo.common.exception.BusinessValidationException;
import com.example.fleet.management.demo.common.exception.ConflictException;
import com.example.fleet.management.demo.delivery.dto.AssignDeliveryRequest;
import com.example.fleet.management.demo.delivery.dto.CreateDeliveryRequest;
import com.example.fleet.management.demo.delivery.dto.DeliveryResponse;
import com.example.fleet.management.demo.delivery.dto.LocationDto;
import com.example.fleet.management.demo.delivery.dto.UpdateDeliveryStatusRequest;
import com.example.fleet.management.demo.delivery.model.Delivery;
import com.example.fleet.management.demo.delivery.model.DeliveryAssignment;
import com.example.fleet.management.demo.delivery.model.DeliveryLocation;
import com.example.fleet.management.demo.delivery.model.DeliveryStatus;
import com.example.fleet.management.demo.delivery.model.DeliveryStatusHistory;
import com.example.fleet.management.demo.delivery.repository.DeliveryAssignmentRepository;
import com.example.fleet.management.demo.delivery.repository.DeliveryRepository;
import com.example.fleet.management.demo.delivery.repository.DeliveryStatusHistoryRepository;
import com.example.fleet.management.demo.delivery.service.DeliveryService;
import com.example.fleet.management.demo.driver.model.Driver;
import com.example.fleet.management.demo.driver.repository.DriverRepository;
import com.example.fleet.management.demo.vehicle.model.Vehicle;
import com.example.fleet.management.demo.vehicle.model.VehicleStatus;
import com.example.fleet.management.demo.vehicle.repository.VehicleRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class DeliveryServiceTest {

	private static final Clock FIXED_CLOCK =
		Clock.fixed(Instant.parse("2026-12-02T09:00:00Z"), ZoneOffset.UTC);

	private DeliveryRepository deliveryRepository;
	private DeliveryAssignmentRepository assignmentRepository;
	private DeliveryStatusHistoryRepository historyRepository;
	private VehicleRepository vehicleRepository;
	private DriverRepository driverRepository;
	private UserRepository userRepository;
	private DeliveryService service;

	@BeforeEach
	void setUp() {
		deliveryRepository = mock(DeliveryRepository.class);
		assignmentRepository = mock(DeliveryAssignmentRepository.class);
		historyRepository = mock(DeliveryStatusHistoryRepository.class);
		vehicleRepository = mock(VehicleRepository.class);
		driverRepository = mock(DriverRepository.class);
		userRepository = mock(UserRepository.class);
		service = new DeliveryService(
			deliveryRepository,
			assignmentRepository,
			historyRepository,
			vehicleRepository,
			driverRepository,
			userRepository,
			FIXED_CLOCK
		);
	}

	@Test
	void createDeliveryGeneratesNumberAndInitialPendingHistory() {
		when(deliveryRepository.saveAndFlush(any(Delivery.class))).thenAnswer(inv -> {
			Delivery d = inv.getArgument(0);
			ReflectionTestUtils.setField(d, "id", 7L);
			return d;
		});
		when(deliveryRepository.save(any(Delivery.class))).thenAnswer(inv -> inv.getArgument(0));
		when(assignmentRepository.findFirstByDeliveryIdOrderByAssignedAtDesc(7L)).thenReturn(Optional.empty());
		when(historyRepository.findByDeliveryIdOrderByChangedAtAsc(7L)).thenReturn(List.of(
			new DeliveryStatusHistory(7L, null, DeliveryStatus.PENDING, 1L, Instant.now(FIXED_CLOCK))
		));

		DeliveryResponse response = service.createDelivery(new CreateDeliveryRequest(
			new LocationDto("Warehouse", "Chennai"),
			new LocationDto("Customer", "Tambaram"),
			"Electronics boxes",
			new BigDecimal("500"),
			Instant.parse("2026-12-03T10:00:00Z")
		), 1L);

		assertEquals("DEL-000007", response.deliveryNumber());
		assertEquals(DeliveryStatus.PENDING, response.status());
		assertEquals(1, response.statusHistory().size());
		verify(historyRepository).save(any(DeliveryStatusHistory.class));
	}

	@Test
	void assignDeliveryRejectsInactiveVehicle() {
		Delivery delivery = sampleDelivery(1L, DeliveryStatus.PENDING, "500");
		Vehicle inactiveVehicle = sampleVehicle(10L, "3000", VehicleStatus.INACTIVE);
		Driver driver = sampleDriver(20L, LocalDate.of(2028, 12, 31), true);

		when(deliveryRepository.findById(1L)).thenReturn(Optional.of(delivery));
		when(vehicleRepository.findById(10L)).thenReturn(Optional.of(inactiveVehicle));
		when(driverRepository.findById(20L)).thenReturn(Optional.of(driver));

		assertThrows(ConflictException.class, () ->
			service.assignDelivery(1L, new AssignDeliveryRequest(10L, 20L), 1L)
		);
	}

	@Test
	void assignDeliveryRejectsInsufficientCapacity() {
		Delivery delivery = sampleDelivery(1L, DeliveryStatus.PENDING, "2500");
		Vehicle smallVehicle = sampleVehicle(10L, "1000", VehicleStatus.AVAILABLE);
		Driver driver = sampleDriver(20L, LocalDate.of(2028, 12, 31), true);

		when(deliveryRepository.findById(1L)).thenReturn(Optional.of(delivery));
		when(vehicleRepository.findById(10L)).thenReturn(Optional.of(smallVehicle));
		when(driverRepository.findById(20L)).thenReturn(Optional.of(driver));
		when(assignmentRepository.existsByVehicleIdAndActiveTrue(10L)).thenReturn(false);

		assertThrows(BusinessValidationException.class, () ->
			service.assignDelivery(1L, new AssignDeliveryRequest(10L, 20L), 1L)
		);
	}

	@Test
	void assignDeliveryRejectsVehicleWithActiveDelivery() {
		Delivery delivery = sampleDelivery(1L, DeliveryStatus.PENDING, "500");
		Vehicle vehicle = sampleVehicle(10L, "2000", VehicleStatus.AVAILABLE);
		Driver driver = sampleDriver(20L, LocalDate.of(2028, 12, 31), true);

		when(deliveryRepository.findById(1L)).thenReturn(Optional.of(delivery));
		when(vehicleRepository.findById(10L)).thenReturn(Optional.of(vehicle));
		when(driverRepository.findById(20L)).thenReturn(Optional.of(driver));
		when(assignmentRepository.existsByVehicleIdAndActiveTrue(10L)).thenReturn(true);

		assertThrows(ConflictException.class, () ->
			service.assignDelivery(1L, new AssignDeliveryRequest(10L, 20L), 1L)
		);
	}

	@Test
	void assignDeliveryRejectsExpiredDriverLicence() {
		Delivery delivery = sampleDelivery(1L, DeliveryStatus.PENDING, "500");
		Vehicle vehicle = sampleVehicle(10L, "2000", VehicleStatus.AVAILABLE);
		Driver expiredDriver = sampleDriver(20L, LocalDate.of(2026, 12, 1), true);

		when(deliveryRepository.findById(1L)).thenReturn(Optional.of(delivery));
		when(vehicleRepository.findById(10L)).thenReturn(Optional.of(vehicle));
		when(driverRepository.findById(20L)).thenReturn(Optional.of(expiredDriver));
		when(assignmentRepository.existsByVehicleIdAndActiveTrue(10L)).thenReturn(false);

		assertThrows(BusinessValidationException.class, () ->
			service.assignDelivery(1L, new AssignDeliveryRequest(10L, 20L), 1L)
		);
	}

	@Test
	void assignDeliveryMarksVehicleOnDeliveryAndUpdatesStatus() {
		Delivery delivery = sampleDelivery(1L, DeliveryStatus.PENDING, "500");
		Vehicle vehicle = sampleVehicle(10L, "2000", VehicleStatus.AVAILABLE);
		Driver driver = sampleDriver(20L, LocalDate.of(2028, 12, 31), true);

		when(deliveryRepository.findById(1L)).thenReturn(Optional.of(delivery));
		when(vehicleRepository.findById(10L)).thenReturn(Optional.of(vehicle));
		when(driverRepository.findById(20L)).thenReturn(Optional.of(driver));
		when(assignmentRepository.existsByVehicleIdAndActiveTrue(10L)).thenReturn(false);
		when(assignmentRepository.findFirstByDeliveryIdOrderByAssignedAtDesc(1L)).thenReturn(Optional.empty());
		when(historyRepository.findByDeliveryIdOrderByChangedAtAsc(1L)).thenReturn(List.of());

		DeliveryResponse response = service.assignDelivery(1L, new AssignDeliveryRequest(10L, 20L), 1L);

		assertEquals(DeliveryStatus.ASSIGNED, response.status());
		assertEquals(VehicleStatus.ON_DELIVERY, vehicle.getStatus());
		verify(assignmentRepository).save(any(DeliveryAssignment.class));
		verify(vehicleRepository).save(vehicle);
		verify(historyRepository).save(any(DeliveryStatusHistory.class));
	}

	@Test
	void updateStatusToDeliveredReleasesAssignmentAndRestoresVehicle() {
		Delivery delivery = sampleDelivery(1L, DeliveryStatus.IN_TRANSIT, "500");
		Vehicle vehicle = sampleVehicle(10L, "2000", VehicleStatus.ON_DELIVERY);
		DeliveryAssignment assignment = new DeliveryAssignment(1L, 10L, 20L, Instant.parse("2026-12-02T08:00:00Z"));

		when(deliveryRepository.findById(1L)).thenReturn(Optional.of(delivery));
		when(assignmentRepository.findByDeliveryIdAndActiveTrue(1L)).thenReturn(Optional.of(assignment));
		when(vehicleRepository.findById(10L)).thenReturn(Optional.of(vehicle));
		when(assignmentRepository.findFirstByDeliveryIdOrderByAssignedAtDesc(1L)).thenReturn(Optional.of(assignment));
		when(driverRepository.findById(20L)).thenReturn(Optional.empty());
		when(historyRepository.findByDeliveryIdOrderByChangedAtAsc(1L)).thenReturn(List.of());

		DeliveryResponse response = service.updateStatus(
			1L,
			new UpdateDeliveryStatusRequest(DeliveryStatus.DELIVERED),
			1L
		);

		assertEquals(DeliveryStatus.DELIVERED, response.status());
		assertFalse(assignment.isActive());
		assertEquals(VehicleStatus.AVAILABLE, vehicle.getStatus());
		verify(assignmentRepository).save(assignment);
		verify(vehicleRepository).save(vehicle);
	}

	@Test
	void updateStatusRejectsInvalidTransition() {
		Delivery delivery = sampleDelivery(1L, DeliveryStatus.PENDING, "500");
		when(deliveryRepository.findById(1L)).thenReturn(Optional.of(delivery));

		assertThrows(ConflictException.class, () ->
			service.updateStatus(1L, new UpdateDeliveryStatusRequest(DeliveryStatus.DELIVERED), 1L)
		);
	}

	private Delivery sampleDelivery(Long id, DeliveryStatus status, String weight) {
		Delivery delivery = new Delivery(
			"DEL-000001",
			new DeliveryLocation("Warehouse", "Chennai"),
			new DeliveryLocation("Customer", "Tambaram"),
			"Cargo",
			new BigDecimal(weight),
			Instant.parse("2026-12-03T10:00:00Z"),
			status
		);
		ReflectionTestUtils.setField(delivery, "id", id);
		return delivery;
	}

	private Vehicle sampleVehicle(Long id, String capacity, VehicleStatus status) {
		Vehicle vehicle = new Vehicle(
			"TN09AB1234",
			"TRUCK",
			"Tata",
			"Prima",
			new BigDecimal(capacity),
			new BigDecimal("1000"),
			status
		);
		ReflectionTestUtils.setField(vehicle, "id", id);
		return vehicle;
	}

	private Driver sampleDriver(Long id, LocalDate expiry, boolean active) {
		Driver driver = new Driver("Ravi", "9876543210", "DL001", expiry, active);
		ReflectionTestUtils.setField(driver, "id", id);
		return driver;
	}
}
