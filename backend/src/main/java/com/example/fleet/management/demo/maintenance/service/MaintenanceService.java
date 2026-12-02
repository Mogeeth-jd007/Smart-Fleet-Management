package com.example.fleet.management.demo.maintenance.service;

import com.example.fleet.management.demo.common.exception.BusinessValidationException;
import com.example.fleet.management.demo.common.exception.ConflictException;
import com.example.fleet.management.demo.common.exception.ResourceNotFoundException;
import com.example.fleet.management.demo.common.response.PagedResponse;
import com.example.fleet.management.demo.maintenance.dto.CreateMaintenanceRecordRequest;
import com.example.fleet.management.demo.maintenance.dto.MaintenanceRecordResponse;
import com.example.fleet.management.demo.maintenance.dto.VehicleMaintenanceOverviewResponse;
import com.example.fleet.management.demo.maintenance.model.MaintenanceRecord;
import com.example.fleet.management.demo.maintenance.model.ServiceDueStatus;
import com.example.fleet.management.demo.maintenance.repository.MaintenanceRecordRepository;
import com.example.fleet.management.demo.vehicle.model.Vehicle;
import com.example.fleet.management.demo.vehicle.repository.VehicleRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business rules for maintenance history and rule-based odometer service interval reminders.
 */
@Service
public class MaintenanceService {

	private static final int MAX_PAGE_SIZE = 100;
	private static final String REMINDER_TYPE = "RULE_BASED_SERVICE_INTERVAL";

	private final MaintenanceRecordRepository maintenanceRecordRepository;
	private final VehicleRepository vehicleRepository;
	private final BigDecimal dueSoonThresholdKm;

	public MaintenanceService(
		MaintenanceRecordRepository maintenanceRecordRepository,
		VehicleRepository vehicleRepository,
		@Value("${app.maintenance.due-soon-threshold-km:500}") BigDecimal dueSoonThresholdKm
	) {
		this.maintenanceRecordRepository = maintenanceRecordRepository;
		this.vehicleRepository = vehicleRepository;
		this.dueSoonThresholdKm = dueSoonThresholdKm;
	}

	@Transactional
	public MaintenanceRecordResponse createMaintenanceRecord(CreateMaintenanceRecordRequest request) {
		Vehicle vehicle = vehicleRepository.findById(request.vehicleId())
			.orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));
		if (!vehicle.isActive()) {
			throw new ConflictException("Cannot record maintenance for an inactive vehicle");
		}

		MaintenanceRecord saved = maintenanceRecordRepository.save(new MaintenanceRecord(
			vehicle.getId(),
			request.serviceDate(),
			request.odometerAtServiceKm(),
			request.description(),
			request.cost(),
			request.serviceIntervalKm()
		));

		vehicle.updateOdometerIfNewer(request.odometerAtServiceKm());
		vehicleRepository.save(vehicle);

		return MaintenanceRecordResponse.from(saved, vehicle.getRegistrationNumber());
	}

	@Transactional(readOnly = true)
	public PagedResponse<MaintenanceRecordResponse> listMaintenanceRecords(Long vehicleId, int page, int size) {
		if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
			throw new BusinessValidationException("Page must be >= 0 and size must be between 1 and 100");
		}

		PageRequest pageable = PageRequest.of(page, size);
		Page<MaintenanceRecord> recordsPage = vehicleId != null
			? maintenanceRecordRepository
				.findByVehicleIdOrderByServiceDateDescOdometerAtServiceKmDescIdDesc(vehicleId, pageable)
			: maintenanceRecordRepository
				.findAllByOrderByServiceDateDescOdometerAtServiceKmDescIdDesc(pageable);

		List<Long> vehicleIds = recordsPage.getContent().stream()
			.map(MaintenanceRecord::getVehicleId)
			.distinct()
			.toList();
		Map<Long, String> registrations = vehicleIds.isEmpty()
			? Map.of()
			: vehicleRepository.findAllById(vehicleIds).stream()
				.collect(Collectors.toMap(Vehicle::getId, Vehicle::getRegistrationNumber));

		Page<MaintenanceRecordResponse> mapped = recordsPage.map(record ->
			MaintenanceRecordResponse.from(record, registrations.get(record.getVehicleId()))
		);
		return PagedResponse.from(mapped);
	}

	@Transactional(readOnly = true)
	public List<VehicleMaintenanceOverviewResponse> getMaintenanceOverview(
		Long vehicleId,
		ServiceDueStatus dueStatusFilter
	) {
		List<Vehicle> vehicles;
		if (vehicleId != null) {
			Vehicle single = vehicleRepository.findById(vehicleId)
				.orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));
			vehicles = single.isActive() ? List.of(single) : List.of();
		} else {
			vehicles = vehicleRepository.findByActiveTrueOrderByRegistrationNumberAsc();
		}

		if (vehicles.isEmpty()) {
			return List.of();
		}

		List<Long> vehicleIds = vehicles.stream().map(Vehicle::getId).toList();
		Map<Long, MaintenanceRecord> latestByVehicle = new HashMap<>();
		for (MaintenanceRecord rec : maintenanceRecordRepository
			.findByVehicleIdInOrderByServiceDateDescOdometerAtServiceKmDescIdDesc(vehicleIds)) {
			latestByVehicle.putIfAbsent(rec.getVehicleId(), rec);
		}

		return vehicles.stream()
			.map(vehicle -> toOverview(vehicle, latestByVehicle.get(vehicle.getId())))
			.filter(item -> dueStatusFilter == null || item.dueStatus() == dueStatusFilter)
			.toList();
	}

	private VehicleMaintenanceOverviewResponse toOverview(Vehicle vehicle, MaintenanceRecord latest) {
		if (latest == null) {
			return new VehicleMaintenanceOverviewResponse(
				vehicle.getId(),
				vehicle.getRegistrationNumber(),
				vehicle.getVehicleType(),
				vehicle.getStatus(),
				vehicle.getCurrentOdometerKm(),
				false,
				null,
				null,
				null,
				null,
				null,
				ServiceDueStatus.NO_SERVICE_RECORD,
				dueSoonThresholdKm,
				REMINDER_TYPE
			);
		}

		BigDecimal nextServiceOdometer = latest.getNextServiceOdometerKm().setScale(2, RoundingMode.HALF_UP);
		BigDecimal remainingKm = nextServiceOdometer
			.subtract(vehicle.getCurrentOdometerKm())
			.setScale(2, RoundingMode.HALF_UP);
		ServiceDueStatus dueStatus = computeDueStatus(remainingKm);

		return new VehicleMaintenanceOverviewResponse(
			vehicle.getId(),
			vehicle.getRegistrationNumber(),
			vehicle.getVehicleType(),
			vehicle.getStatus(),
			vehicle.getCurrentOdometerKm(),
			true,
			latest.getServiceDate(),
			latest.getOdometerAtServiceKm(),
			latest.getServiceIntervalKm(),
			nextServiceOdometer,
			remainingKm,
			dueStatus,
			dueSoonThresholdKm,
			REMINDER_TYPE
		);
	}

	private ServiceDueStatus computeDueStatus(BigDecimal remainingKm) {
		if (remainingKm.compareTo(BigDecimal.ZERO) < 0) {
			return ServiceDueStatus.OVERDUE;
		}
		if (remainingKm.compareTo(dueSoonThresholdKm) <= 0) {
			return ServiceDueStatus.DUE_SOON;
		}
		return ServiceDueStatus.NOT_DUE;
	}
}
