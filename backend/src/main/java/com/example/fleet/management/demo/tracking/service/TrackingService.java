package com.example.fleet.management.demo.tracking.service;

import com.example.fleet.management.demo.common.exception.BusinessValidationException;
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
import com.example.fleet.management.demo.vehicle.model.Vehicle;
import com.example.fleet.management.demo.vehicle.repository.VehicleRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Core tracking service for simulated GPS ingestion, latest vehicle freshness, and paginated history.
 */
@Service
public class TrackingService {

	private static final int MAX_PAGE_SIZE = 100;

	private final GpsLocationRepository gpsLocationRepository;
	private final VehicleRepository vehicleRepository;
	private final Clock clock;
	private final long staleThresholdSeconds;

	public TrackingService(
		GpsLocationRepository gpsLocationRepository,
		VehicleRepository vehicleRepository,
		Clock clock,
		@Value("${app.tracking.stale-threshold-seconds:120}") long staleThresholdSeconds
	) {
		this.gpsLocationRepository = gpsLocationRepository;
		this.vehicleRepository = vehicleRepository;
		this.clock = clock;
		this.staleThresholdSeconds = staleThresholdSeconds;
	}

	@Transactional
	public GpsLocationResponse ingestLocation(IngestLocationRequest request) {
		Vehicle vehicle = vehicleRepository.findById(request.vehicleId())
			.orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));
		if (!vehicle.isActive()) {
			throw new ConflictException("Cannot record GPS location for an inactive vehicle");
		}

		LocationSource source = request.source() != null ? request.source() : LocationSource.SIMULATED;
		Instant recordedAt = request.recordedAt() != null ? request.recordedAt() : Instant.now(clock);

		GpsLocation location = new GpsLocation(
			vehicle.getId(),
			request.latitude(),
			request.longitude(),
			request.speedKph(),
			recordedAt,
			source
		);
		return GpsLocationResponse.from(gpsLocationRepository.save(location));
	}

	@Transactional(readOnly = true)
	public List<LatestVehicleLocationResponse> getLatestLocations() {
		List<Vehicle> activeVehicles = vehicleRepository.findByActiveTrueOrderByRegistrationNumberAsc();
		if (activeVehicles.isEmpty()) {
			return List.of();
		}

		List<Long> vehicleIds = activeVehicles.stream().map(Vehicle::getId).toList();
		Map<Long, GpsLocation> latestByVehicle = new HashMap<>();
		for (GpsLocation sample : gpsLocationRepository.findLatestForVehicles(vehicleIds)) {
			latestByVehicle.merge(sample.getVehicleId(), sample, (existing, candidate) ->
				Comparator.comparing(GpsLocation::getRecordedAt)
					.thenComparing(GpsLocation::getId, Comparator.nullsFirst(Long::compareTo))
					.compare(existing, candidate) >= 0 ? existing : candidate
			);
		}

		Instant now = Instant.now(clock);
		return activeVehicles.stream()
			.map(vehicle -> toLatestResponse(vehicle, latestByVehicle.get(vehicle.getId()), now))
			.toList();
	}

	@Transactional(readOnly = true)
	public PagedResponse<GpsLocationResponse> getVehicleHistory(Long vehicleId, int page, int size) {
		if (!vehicleRepository.existsById(vehicleId)) {
			throw new ResourceNotFoundException("Vehicle not found");
		}
		if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
			throw new BusinessValidationException("Page must be >= 0 and size must be between 1 and 100");
		}
		Page<GpsLocationResponse> result = gpsLocationRepository
			.findByVehicleIdOrderByRecordedAtDescIdDesc(vehicleId, PageRequest.of(page, size))
			.map(GpsLocationResponse::from);
		return PagedResponse.from(result);
	}

	private LatestVehicleLocationResponse toLatestResponse(
		Vehicle vehicle,
		GpsLocation latest,
		Instant now
	) {
		if (latest == null) {
			return new LatestVehicleLocationResponse(
				vehicle.getId(),
				vehicle.getRegistrationNumber(),
				vehicle.getVehicleType(),
				vehicle.getStatus(),
				false,
				null,
				null,
				null,
				null,
				null,
				true,
				TrackingStatus.NO_RECENT_UPDATE,
				LocationSource.SIMULATED,
				staleThresholdSeconds
			);
		}

		long ageSeconds = ChronoUnit.SECONDS.between(latest.getRecordedAt(), now);
		boolean stale = ageSeconds > staleThresholdSeconds;
		TrackingStatus status;
		if (stale) {
			status = TrackingStatus.NO_RECENT_UPDATE;
		} else if (latest.getSpeedKph().compareTo(BigDecimal.ZERO) > 0) {
			status = TrackingStatus.MOVING;
		} else {
			status = TrackingStatus.STOPPED;
		}

		return new LatestVehicleLocationResponse(
			vehicle.getId(),
			vehicle.getRegistrationNumber(),
			vehicle.getVehicleType(),
			vehicle.getStatus(),
			true,
			latest.getLatitude(),
			latest.getLongitude(),
			latest.getSpeedKph(),
			latest.getRecordedAt(),
			latest.getRecordedAt(),
			stale,
			status,
			latest.getSource(),
			staleThresholdSeconds
		);
	}
}
