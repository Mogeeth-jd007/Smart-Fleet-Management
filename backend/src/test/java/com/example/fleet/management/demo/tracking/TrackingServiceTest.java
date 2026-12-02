package com.example.fleet.management.demo.tracking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.example.fleet.management.demo.common.exception.ConflictException;
import com.example.fleet.management.demo.common.exception.ResourceNotFoundException;
import com.example.fleet.management.demo.common.response.PagedResponse;
import com.example.fleet.management.demo.tracking.dto.GpsLocationResponse;
import com.example.fleet.management.demo.tracking.dto.IngestLocationRequest;
import com.example.fleet.management.demo.tracking.dto.LatestVehicleLocationResponse;
import com.example.fleet.management.demo.tracking.model.GpsLocation;
import com.example.fleet.management.demo.tracking.model.LocationSource;
import com.example.fleet.management.demo.tracking.model.TrackingStatus;
import com.example.fleet.management.demo.tracking.repository.GpsLocationRepository;
import com.example.fleet.management.demo.tracking.service.TrackingService;
import com.example.fleet.management.demo.vehicle.model.Vehicle;
import com.example.fleet.management.demo.vehicle.model.VehicleStatus;
import com.example.fleet.management.demo.vehicle.repository.VehicleRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

class TrackingServiceTest {

	private static final Instant NOW = Instant.parse("2026-12-02T10:00:00Z");
	private static final Clock FIXED_CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

	private GpsLocationRepository gpsLocationRepository;
	private VehicleRepository vehicleRepository;
	private TrackingService service;

	@BeforeEach
	void setUp() {
		gpsLocationRepository = mock(GpsLocationRepository.class);
		vehicleRepository = mock(VehicleRepository.class);
		service = new TrackingService(gpsLocationRepository, vehicleRepository, FIXED_CLOCK, 120L);
	}

	@Test
	void ingestLocationRejectsUnknownOrInactiveVehicle() {
		when(vehicleRepository.findById(99L)).thenReturn(Optional.empty());
		assertThrows(ResourceNotFoundException.class, () -> service.ingestLocation(new IngestLocationRequest(
			99L, new BigDecimal("13.0827"), new BigDecimal("80.2707"), new BigDecimal("40"), NOW, LocationSource.SIMULATED
		)));

		Vehicle inactive = sampleVehicle(2L, "TN09IN9999", VehicleStatus.INACTIVE);
		when(vehicleRepository.findById(2L)).thenReturn(Optional.of(inactive));
		assertThrows(ConflictException.class, () -> service.ingestLocation(new IngestLocationRequest(
			2L, new BigDecimal("13.0827"), new BigDecimal("80.2707"), new BigDecimal("40"), NOW, LocationSource.SIMULATED
		)));
	}

	@Test
	void getLatestLocationsComputesMovingStoppedAndStaleByRecordedAt() {
		Vehicle v1 = sampleVehicle(1L, "TN09AB1111", VehicleStatus.ON_DELIVERY);
		Vehicle v2 = sampleVehicle(2L, "TN09AB2222", VehicleStatus.AVAILABLE);
		Vehicle v3 = sampleVehicle(3L, "TN09AB3333", VehicleStatus.AVAILABLE);

		when(vehicleRepository.findByActiveTrueOrderByRegistrationNumberAsc()).thenReturn(List.of(v1, v2, v3));

		// Simulate two samples for v1 returned; newer recordedAt must win even if lower id
		GpsLocation v1Older = sampleGps(10L, 1L, "13.000000", "80.200000", "0.00", NOW.minusSeconds(300));
		GpsLocation v1Newer = sampleGps(5L, 1L, "13.082700", "80.270700", "52.00", NOW.minusSeconds(30));
		// v2 stopped 10s ago
		GpsLocation v2Stopped = sampleGps(11L, 2L, "13.050000", "80.250000", "0.00", NOW.minusSeconds(10));
		// v3 stale (180s ago > 120s threshold)
		GpsLocation v3Stale = sampleGps(12L, 3L, "13.010000", "80.210000", "45.00", NOW.minusSeconds(180));

		when(gpsLocationRepository.findLatestForVehicles(List.of(1L, 2L, 3L)))
			.thenReturn(List.of(v1Older, v1Newer, v2Stopped, v3Stale));

		List<LatestVehicleLocationResponse> latest = service.getLatestLocations();
		assertEquals(3, latest.size());

		assertEquals(TrackingStatus.MOVING, latest.get(0).trackingStatus());
		assertEquals(new BigDecimal("13.082700"), latest.get(0).latitude());
		assertFalse(latest.get(0).stale());

		assertEquals(TrackingStatus.STOPPED, latest.get(1).trackingStatus());
		assertFalse(latest.get(1).stale());

		assertEquals(TrackingStatus.NO_RECENT_UPDATE, latest.get(2).trackingStatus());
		assertTrue(latest.get(2).stale());
	}

	@Test
	void getVehicleHistoryReturnsPaginatedSamples() {
		when(vehicleRepository.existsById(1L)).thenReturn(true);
		GpsLocation sample = sampleGps(1L, 1L, "13.082700", "80.270700", "35.00", NOW);
		when(gpsLocationRepository.findByVehicleIdOrderByRecordedAtDescIdDesc(1L, PageRequest.of(0, 10)))
			.thenReturn(new PageImpl<>(List.of(sample), PageRequest.of(0, 10), 1));

		PagedResponse<GpsLocationResponse> page = service.getVehicleHistory(1L, 0, 10);
		assertEquals(1, page.totalElements());
		assertEquals(LocationSource.SIMULATED, page.items().get(0).source());
	}

	private Vehicle sampleVehicle(Long id, String reg, VehicleStatus status) {
		Vehicle v = new Vehicle(reg, "TRUCK", "Tata", "Prima", new BigDecimal("2000"), new BigDecimal("1000"), status);
		ReflectionTestUtils.setField(v, "id", id);
		return v;
	}

	private GpsLocation sampleGps(Long id, Long vehicleId, String lat, String lng, String speed, Instant recordedAt) {
		GpsLocation g = new GpsLocation(
			vehicleId,
			new BigDecimal(lat),
			new BigDecimal(lng),
			new BigDecimal(speed),
			recordedAt,
			LocationSource.SIMULATED
		);
		ReflectionTestUtils.setField(g, "id", id);
		return g;
	}
}
