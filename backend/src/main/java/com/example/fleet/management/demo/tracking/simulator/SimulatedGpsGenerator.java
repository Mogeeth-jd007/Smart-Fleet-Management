package com.example.fleet.management.demo.tracking.simulator;

import com.example.fleet.management.demo.tracking.dto.IngestLocationRequest;
import com.example.fleet.management.demo.tracking.model.LocationSource;
import com.example.fleet.management.demo.tracking.service.TrackingService;
import com.example.fleet.management.demo.vehicle.model.Vehicle;
import com.example.fleet.management.demo.vehicle.model.VehicleStatus;
import com.example.fleet.management.demo.vehicle.repository.VehicleRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Optional, isolated simulator that emits sample coordinates for active vehicles when enabled.
 * Kept strictly separate from core tracking business logic.
 */
@Component
@EnableScheduling
@ConditionalOnProperty(name = "app.tracking.simulator.enabled", havingValue = "true")
public class SimulatedGpsGenerator {

	private static final BigDecimal BASE_LAT = new BigDecimal("13.082700");
	private static final BigDecimal BASE_LNG = new BigDecimal("80.270700");

	private final VehicleRepository vehicleRepository;
	private final TrackingService trackingService;
	private final Clock clock;
	private final Map<Long, Integer> stepByVehicle = new ConcurrentHashMap<>();

	public SimulatedGpsGenerator(
		VehicleRepository vehicleRepository,
		TrackingService trackingService,
		Clock clock
	) {
		this.vehicleRepository = vehicleRepository;
		this.trackingService = trackingService;
		this.clock = clock;
	}

	@Scheduled(fixedDelayString = "${app.tracking.simulator.interval-ms:15000}")
	public void emitSimulatedPositions() {
		List<Vehicle> activeVehicles = vehicleRepository.findByActiveTrueOrderByRegistrationNumberAsc();
		Instant now = Instant.now(clock);

		for (int idx = 0; idx < activeVehicles.size(); idx++) {
			Vehicle vehicle = activeVehicles.get(idx);
			if (vehicle.getStatus() == VehicleStatus.UNDER_MAINTENANCE) {
				continue;
			}
			int step = stepByVehicle.merge(vehicle.getId(), 1, Integer::sum);
			double angle = (step + idx * 3) * 0.35;
			BigDecimal latOffset = BigDecimal.valueOf(Math.sin(angle) * 0.025 + idx * 0.01)
				.setScale(6, RoundingMode.HALF_UP);
			BigDecimal lngOffset = BigDecimal.valueOf(Math.cos(angle) * 0.025 + idx * 0.01)
				.setScale(6, RoundingMode.HALF_UP);
			BigDecimal speed = vehicle.getStatus() == VehicleStatus.ON_DELIVERY
				? new BigDecimal("48.50")
				: BigDecimal.ZERO;

			trackingService.ingestLocation(new IngestLocationRequest(
				vehicle.getId(),
				BASE_LAT.add(latOffset),
				BASE_LNG.add(lngOffset),
				speed,
				now,
				LocationSource.SIMULATED
			));
		}
	}
}
