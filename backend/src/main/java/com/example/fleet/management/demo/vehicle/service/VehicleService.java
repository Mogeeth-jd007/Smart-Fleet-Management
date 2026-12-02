package com.example.fleet.management.demo.vehicle.service;

import com.example.fleet.management.demo.common.exception.BusinessValidationException;
import com.example.fleet.management.demo.common.exception.ConflictException;
import com.example.fleet.management.demo.common.exception.ResourceNotFoundException;
import com.example.fleet.management.demo.common.response.PagedResponse;
import com.example.fleet.management.demo.vehicle.dto.CreateVehicleRequest;
import com.example.fleet.management.demo.vehicle.dto.UpdateVehicleRequest;
import com.example.fleet.management.demo.vehicle.dto.VehicleResponse;
import com.example.fleet.management.demo.vehicle.model.Vehicle;
import com.example.fleet.management.demo.vehicle.model.VehicleStatus;
import com.example.fleet.management.demo.vehicle.repository.VehicleRepository;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business logic and status transition enforcement for fleet vehicles.
 */
@Service
public class VehicleService {

	private static final int MAX_PAGE_SIZE = 100;

	private final VehicleRepository vehicleRepository;

	public VehicleService(VehicleRepository vehicleRepository) {
		this.vehicleRepository = vehicleRepository;
	}

	@Transactional(readOnly = true)
	public PagedResponse<VehicleResponse> listVehicles(
		String search,
		VehicleStatus status,
		String vehicleType,
		Boolean active,
		int page,
		int size
	) {
		if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
			throw new BusinessValidationException("Page must be >= 0 and size must be between 1 and 100");
		}

		Specification<Vehicle> spec = buildFilterSpecification(search, status, vehicleType, active);
		PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
		Page<VehicleResponse> result = vehicleRepository.findAll(spec, pageable).map(VehicleResponse::from);
		return PagedResponse.from(result);
	}

	@Transactional(readOnly = true)
	public VehicleResponse getVehicle(Long id) {
		return VehicleResponse.from(findVehicleOrThrow(id));
	}

	@Transactional
	public VehicleResponse createVehicle(CreateVehicleRequest request) {
		String normalizedReg = Vehicle.normalizeRegistrationNumber(request.registrationNumber());
		if (vehicleRepository.existsByRegistrationNumber(normalizedReg)) {
			throw new ConflictException("A vehicle with this registration number already exists");
		}

		VehicleStatus initialStatus = request.status() != null ? request.status() : VehicleStatus.AVAILABLE;
		validateManualTargetStatus(initialStatus);

		Vehicle vehicle = new Vehicle(
			normalizedReg,
			request.vehicleType(),
			request.make(),
			request.model(),
			request.capacityKg(),
			request.currentOdometerKm(),
			initialStatus
		);
		return VehicleResponse.from(vehicleRepository.save(vehicle));
	}

	@Transactional
	public VehicleResponse updateVehicle(Long id, UpdateVehicleRequest request) {
		Vehicle vehicle = findVehicleOrThrow(id);
		if (!vehicle.isActive() || vehicle.getStatus() == VehicleStatus.INACTIVE) {
			throw new ConflictException("Inactive vehicles cannot be modified");
		}

		String normalizedReg = Vehicle.normalizeRegistrationNumber(request.registrationNumber());
		if (vehicleRepository.existsByRegistrationNumberAndIdNot(normalizedReg, id)) {
			throw new ConflictException("A vehicle with this registration number already exists");
		}

		VehicleStatus targetStatus = request.status() != null ? request.status() : vehicle.getStatus();
		validateUpdateTransition(vehicle.getStatus(), targetStatus);

		vehicle.updateDetails(
			normalizedReg,
			request.vehicleType(),
			request.make(),
			request.model(),
			request.capacityKg(),
			request.currentOdometerKm(),
			targetStatus
		);
		return VehicleResponse.from(vehicleRepository.save(vehicle));
	}

	@Transactional
	public VehicleResponse deactivateVehicle(Long id) {
		Vehicle vehicle = findVehicleOrThrow(id);
		if (vehicle.getStatus() == VehicleStatus.ON_DELIVERY) {
			throw new ConflictException("Cannot deactivate a vehicle that is currently on delivery");
		}
		if (!vehicle.isActive()) {
			return VehicleResponse.from(vehicle);
		}
		vehicle.deactivate();
		return VehicleResponse.from(vehicleRepository.save(vehicle));
	}

	private Vehicle findVehicleOrThrow(Long id) {
		return vehicleRepository.findById(id)
			.orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));
	}

	private void validateManualTargetStatus(VehicleStatus status) {
		if (status != VehicleStatus.AVAILABLE && status != VehicleStatus.UNDER_MAINTENANCE) {
			throw new BusinessValidationException(
				"Invalid vehicle status",
				Map.of("status", "Status must be AVAILABLE or UNDER_MAINTENANCE")
			);
		}
	}

	private void validateUpdateTransition(VehicleStatus currentStatus, VehicleStatus targetStatus) {
		if (currentStatus == VehicleStatus.ON_DELIVERY && targetStatus != VehicleStatus.ON_DELIVERY) {
			throw new ConflictException("Cannot manually change status while vehicle is on delivery");
		}
		if (currentStatus != VehicleStatus.ON_DELIVERY) {
			validateManualTargetStatus(targetStatus);
		}
	}

	private Specification<Vehicle> buildFilterSpecification(
		String search,
		VehicleStatus status,
		String vehicleType,
		Boolean active
	) {
		return (root, query, cb) -> {
			List<Predicate> predicates = new ArrayList<>();
			if (search != null && !search.isBlank()) {
				String normalizedSearch = Vehicle.normalizeRegistrationNumber(search);
				predicates.add(cb.like(root.get("registrationNumber"), "%" + normalizedSearch + "%"));
			}
			if (status != null) {
				predicates.add(cb.equal(root.get("status"), status));
			}
			if (vehicleType != null && !vehicleType.isBlank()) {
				String normalizedType = Vehicle.normalizeVehicleType(vehicleType);
				predicates.add(cb.equal(root.get("vehicleType"), normalizedType));
			}
			if (active != null) {
				predicates.add(cb.equal(root.get("active"), active));
			}
			return cb.and(predicates.toArray(Predicate[]::new));
		};
	}
}
