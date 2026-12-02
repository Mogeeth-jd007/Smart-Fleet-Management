package com.example.fleet.management.demo.driver;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.fleet.management.demo.common.exception.ConflictException;
import com.example.fleet.management.demo.common.exception.ResourceNotFoundException;
import com.example.fleet.management.demo.driver.dto.CreateDriverRequest;
import com.example.fleet.management.demo.driver.dto.DriverResponse;
import com.example.fleet.management.demo.driver.dto.UpdateDriverRequest;
import com.example.fleet.management.demo.driver.model.Driver;
import com.example.fleet.management.demo.driver.repository.DriverRepository;
import com.example.fleet.management.demo.driver.service.DriverService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class DriverServiceTest {

	private static final Clock FIXED_CLOCK =
		Clock.fixed(Instant.parse("2026-12-02T00:00:00Z"), ZoneOffset.UTC);

	@Test
	void createDriverNormalizesPhoneAndLicence() {
		DriverRepository repository = mock(DriverRepository.class);
		DriverService service = new DriverService(repository, FIXED_CLOCK);

		when(repository.existsByLicenceNumber("TN0920250001234")).thenReturn(false);
		when(repository.save(any(Driver.class))).thenAnswer(inv -> inv.getArgument(0));

		DriverResponse response = service.createDriver(new CreateDriverRequest(
			"  Ravi Kumar ",
			" +91 98765-43210 ",
			" tn09 2025 0001234 ",
			LocalDate.of(2028, 12, 31)
		));

		ArgumentCaptor<Driver> captor = ArgumentCaptor.forClass(Driver.class);
		verify(repository).save(captor.capture());
		Driver saved = captor.getValue();

		assertEquals("Ravi Kumar", saved.getFullName());
		assertEquals("+919876543210", saved.getPhone());
		assertEquals("TN0920250001234", saved.getLicenceNumber());
		assertFalse(response.licenceExpired());
		assertTrue(response.eligibleForAssignment());
	}

	@Test
	void createDriverRejectsDuplicateLicence() {
		DriverRepository repository = mock(DriverRepository.class);
		DriverService service = new DriverService(repository, FIXED_CLOCK);
		when(repository.existsByLicenceNumber("TN0920250001234")).thenReturn(true);

		assertThrows(ConflictException.class, () -> service.createDriver(new CreateDriverRequest(
			"Ravi Kumar",
			"9876543210",
			"TN09 2025 0001234",
			LocalDate.of(2028, 12, 31)
		)));
	}

	@Test
	void expiredLicenceMarksDriverIneligibleForAssignment() {
		DriverRepository repository = mock(DriverRepository.class);
		DriverService service = new DriverService(repository, FIXED_CLOCK);
		Driver expiredDriver = new Driver(
			"Suresh",
			"9876543211",
			"DL01",
			LocalDate.of(2026, 12, 1),
			true
		);
		when(repository.findById(1L)).thenReturn(Optional.of(expiredDriver));

		DriverResponse response = service.getDriver(1L);
		assertTrue(response.licenceExpired());
		assertFalse(response.eligibleForAssignment());
	}

	@Test
	void updateDriverRejectsInactiveDriver() {
		DriverRepository repository = mock(DriverRepository.class);
		DriverService service = new DriverService(repository, FIXED_CLOCK);
		Driver inactiveDriver = new Driver(
			"Inactive Driver",
			"9876543212",
			"DL02",
			LocalDate.of(2028, 1, 1),
			false
		);
		when(repository.findById(2L)).thenReturn(Optional.of(inactiveDriver));

		assertThrows(ConflictException.class, () -> service.updateDriver(2L, new UpdateDriverRequest(
			"Inactive Driver",
			"9876543212",
			"DL02",
			LocalDate.of(2029, 1, 1)
		)));
	}

	@Test
	void deactivateDriverMarksInactiveAndIneligible() {
		DriverRepository repository = mock(DriverRepository.class);
		DriverService service = new DriverService(repository, FIXED_CLOCK);
		Driver activeDriver = new Driver(
			"Active Driver",
			"9876543213",
			"DL03",
			LocalDate.of(2028, 1, 1),
			true
		);
		when(repository.findById(3L)).thenReturn(Optional.of(activeDriver));
		when(repository.save(any(Driver.class))).thenAnswer(inv -> inv.getArgument(0));

		DriverResponse response = service.deactivateDriver(3L);
		assertFalse(response.active());
		assertFalse(response.eligibleForAssignment());
	}

	@Test
	void getDriverThrowsNotFoundWhenMissing() {
		DriverRepository repository = mock(DriverRepository.class);
		DriverService service = new DriverService(repository, FIXED_CLOCK);
		when(repository.findById(99L)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> service.getDriver(99L));
	}
}
