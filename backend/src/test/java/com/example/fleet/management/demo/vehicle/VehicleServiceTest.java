package com.example.fleet.management.demo.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.fleet.management.demo.common.exception.BusinessValidationException;
import com.example.fleet.management.demo.common.exception.ConflictException;
import com.example.fleet.management.demo.common.exception.ResourceNotFoundException;
import com.example.fleet.management.demo.vehicle.dto.CreateVehicleRequest;
import com.example.fleet.management.demo.vehicle.dto.UpdateVehicleRequest;
import com.example.fleet.management.demo.vehicle.dto.VehicleResponse;
import com.example.fleet.management.demo.vehicle.model.Vehicle;
import com.example.fleet.management.demo.vehicle.model.VehicleStatus;
import com.example.fleet.management.demo.vehicle.repository.VehicleRepository;
import com.example.fleet.management.demo.vehicle.service.VehicleService;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class VehicleServiceTest {

	@Test
	void createVehicleNormalizesRegistrationAndDefaultsStatusToAvailable() {
		VehicleRepository repository = mock(VehicleRepository.class);
		VehicleService service = new VehicleService(repository);

		when(repository.existsByRegistrationNumber("TN09AB1234")).thenReturn(false);
		when(repository.save(any(Vehicle.class))).thenAnswer(inv -> inv.getArgument(0));

		VehicleResponse response = service.createVehicle(new CreateVehicleRequest(
			" tn 09 ab 1234 ",
			" truck ",
			" Tata ",
			" Prima ",
			new BigDecimal("2500"),
			new BigDecimal("12000"),
			null
		));

		ArgumentCaptor<Vehicle> captor = ArgumentCaptor.forClass(Vehicle.class);
		verify(repository).save(captor.capture());
		Vehicle saved = captor.getValue();

		assertEquals("TN09AB1234", saved.getRegistrationNumber());
		assertEquals("TRUCK", saved.getVehicleType());
		assertEquals(VehicleStatus.AVAILABLE, response.status());
		assertTrue(response.active());
	}

	@Test
	void createVehicleRejectsDuplicateRegistration() {
		VehicleRepository repository = mock(VehicleRepository.class);
		VehicleService service = new VehicleService(repository);

		when(repository.existsByRegistrationNumber("TN09AB1234")).thenReturn(true);

		assertThrows(ConflictException.class, () -> service.createVehicle(new CreateVehicleRequest(
			"TN 09 AB 1234",
			"TRUCK",
			"Tata",
			"Prima",
			new BigDecimal("2500"),
			new BigDecimal("0"),
			VehicleStatus.AVAILABLE
		)));
	}

	@Test
	void createVehicleRejectsOnDeliveryOrInactiveInitialStatus() {
		VehicleRepository repository = mock(VehicleRepository.class);
		VehicleService service = new VehicleService(repository);
		when(repository.existsByRegistrationNumber("TN09AB1234")).thenReturn(false);

		assertThrows(BusinessValidationException.class, () -> service.createVehicle(new CreateVehicleRequest(
			"TN09AB1234",
			"TRUCK",
			"Tata",
			"Prima",
			new BigDecimal("2500"),
			new BigDecimal("0"),
			VehicleStatus.ON_DELIVERY
		)));
	}

	@Test
	void updateVehicleAllowsAvailableToUnderMaintenance() {
		VehicleRepository repository = mock(VehicleRepository.class);
		VehicleService service = new VehicleService(repository);
		Vehicle existing = new Vehicle(
			"TN09AB1234", "TRUCK", "Tata", "Prima",
			new BigDecimal("2500"), new BigDecimal("1000"), VehicleStatus.AVAILABLE
		);

		when(repository.findById(1L)).thenReturn(Optional.of(existing));
		when(repository.existsByRegistrationNumberAndIdNot("TN09AB1234", 1L)).thenReturn(false);
		when(repository.save(any(Vehicle.class))).thenAnswer(inv -> inv.getArgument(0));

		VehicleResponse updated = service.updateVehicle(1L, new UpdateVehicleRequest(
			"TN09AB1234", "TRUCK", "Tata", "Prima",
			new BigDecimal("3000"), new BigDecimal("1500"), VehicleStatus.UNDER_MAINTENANCE
		));

		assertEquals(VehicleStatus.UNDER_MAINTENANCE, updated.status());
		assertEquals(new BigDecimal("3000"), updated.capacityKg());
	}

	@Test
	void updateVehicleRejectsManualStatusChangeWhileOnDelivery() {
		VehicleRepository repository = mock(VehicleRepository.class);
		VehicleService service = new VehicleService(repository);
		Vehicle existing = new Vehicle(
			"TN09AB1234", "TRUCK", "Tata", "Prima",
			new BigDecimal("2500"), new BigDecimal("1000"), VehicleStatus.ON_DELIVERY
		);

		when(repository.findById(1L)).thenReturn(Optional.of(existing));
		when(repository.existsByRegistrationNumberAndIdNot("TN09AB1234", 1L)).thenReturn(false);

		assertThrows(ConflictException.class, () -> service.updateVehicle(1L, new UpdateVehicleRequest(
			"TN09AB1234", "TRUCK", "Tata", "Prima",
			new BigDecimal("2500"), new BigDecimal("1000"), VehicleStatus.AVAILABLE
		)));
	}

	@Test
	void deactivateVehicleMarksInactiveAndRejectsWhenOnDelivery() {
		VehicleRepository repository = mock(VehicleRepository.class);
		VehicleService service = new VehicleService(repository);

		Vehicle onDelivery = new Vehicle(
			"TN09AB1111", "TRUCK", "Tata", "LPT",
			new BigDecimal("1500"), new BigDecimal("5000"), VehicleStatus.ON_DELIVERY
		);
		when(repository.findById(1L)).thenReturn(Optional.of(onDelivery));
		assertThrows(ConflictException.class, () -> service.deactivateVehicle(1L));

		Vehicle available = new Vehicle(
			"TN09AB2222", "VAN", "Mahindra", "Supro",
			new BigDecimal("1000"), new BigDecimal("2000"), VehicleStatus.AVAILABLE
		);
		when(repository.findById(2L)).thenReturn(Optional.of(available));
		when(repository.save(any(Vehicle.class))).thenAnswer(inv -> inv.getArgument(0));

		VehicleResponse deactivated = service.deactivateVehicle(2L);
		assertFalse(deactivated.active());
		assertEquals(VehicleStatus.INACTIVE, deactivated.status());
	}

	@Test
	void getVehicleThrowsNotFoundWhenMissing() {
		VehicleRepository repository = mock(VehicleRepository.class);
		VehicleService service = new VehicleService(repository);
		when(repository.findById(99L)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> service.getVehicle(99L));
	}
}
