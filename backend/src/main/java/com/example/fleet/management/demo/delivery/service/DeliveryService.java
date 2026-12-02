package com.example.fleet.management.demo.delivery.service;

import com.example.fleet.management.demo.auth.model.User;
import com.example.fleet.management.demo.auth.repository.UserRepository;
import com.example.fleet.management.demo.common.exception.BusinessValidationException;
import com.example.fleet.management.demo.common.exception.ConflictException;
import com.example.fleet.management.demo.common.exception.ResourceNotFoundException;
import com.example.fleet.management.demo.common.response.PagedResponse;
import com.example.fleet.management.demo.common.validation.DateFilterParser;
import com.example.fleet.management.demo.delivery.dto.AssignDeliveryRequest;
import com.example.fleet.management.demo.delivery.dto.CreateDeliveryRequest;
import com.example.fleet.management.demo.delivery.dto.DeliveryResponse;
import com.example.fleet.management.demo.delivery.dto.DeliveryStatusHistoryResponse;
import com.example.fleet.management.demo.delivery.dto.LocationDto;
import com.example.fleet.management.demo.delivery.dto.UpdateDeliveryStatusRequest;
import com.example.fleet.management.demo.delivery.model.Delivery;
import com.example.fleet.management.demo.delivery.model.DeliveryAssignment;
import com.example.fleet.management.demo.delivery.model.DeliveryStatus;
import com.example.fleet.management.demo.delivery.model.DeliveryStatusHistory;
import com.example.fleet.management.demo.delivery.repository.DeliveryAssignmentRepository;
import com.example.fleet.management.demo.delivery.repository.DeliveryRepository;
import com.example.fleet.management.demo.delivery.repository.DeliveryStatusHistoryRepository;
import com.example.fleet.management.demo.driver.model.Driver;
import com.example.fleet.management.demo.driver.repository.DriverRepository;
import com.example.fleet.management.demo.vehicle.model.Vehicle;
import com.example.fleet.management.demo.vehicle.model.VehicleStatus;
import com.example.fleet.management.demo.vehicle.repository.VehicleRepository;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business rules, assignment validation, and status lifecycle orchestration for deliveries.
 */
@Service
public class DeliveryService {

	private static final int MAX_PAGE_SIZE = 100;

	private static final Map<DeliveryStatus, Set<DeliveryStatus>> ALLOWED_STATUS_TRANSITIONS = Map.of(
		DeliveryStatus.PENDING, EnumSet.of(DeliveryStatus.CANCELLED),
		DeliveryStatus.ASSIGNED, EnumSet.of(DeliveryStatus.IN_TRANSIT, DeliveryStatus.CANCELLED),
		DeliveryStatus.IN_TRANSIT, EnumSet.of(DeliveryStatus.DELIVERED, DeliveryStatus.CANCELLED),
		DeliveryStatus.DELIVERED, EnumSet.noneOf(DeliveryStatus.class),
		DeliveryStatus.CANCELLED, EnumSet.noneOf(DeliveryStatus.class)
	);

	private final DeliveryRepository deliveryRepository;
	private final DeliveryAssignmentRepository assignmentRepository;
	private final DeliveryStatusHistoryRepository historyRepository;
	private final VehicleRepository vehicleRepository;
	private final DriverRepository driverRepository;
	private final UserRepository userRepository;
	private final Clock clock;

	public DeliveryService(
		DeliveryRepository deliveryRepository,
		DeliveryAssignmentRepository assignmentRepository,
		DeliveryStatusHistoryRepository historyRepository,
		VehicleRepository vehicleRepository,
		DriverRepository driverRepository,
		UserRepository userRepository,
		Clock clock
	) {
		this.deliveryRepository = deliveryRepository;
		this.assignmentRepository = assignmentRepository;
		this.historyRepository = historyRepository;
		this.vehicleRepository = vehicleRepository;
		this.driverRepository = driverRepository;
		this.userRepository = userRepository;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public PagedResponse<DeliveryResponse> listDeliveries(
		String search,
		DeliveryStatus status,
		String dateFrom,
		String dateTo,
		Long vehicleId,
		Long driverId,
		int page,
		int size
	) {
		if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
			throw new BusinessValidationException("Page must be >= 0 and size must be between 1 and 100");
		}

		Instant fromInstant = DateFilterParser.parseStartInclusive(dateFrom, "dateFrom");
		Instant toInstant = DateFilterParser.parseEndInclusive(dateTo, "dateTo");
		if (fromInstant != null && toInstant != null && fromInstant.isAfter(toInstant)) {
			throw new BusinessValidationException(
				"Invalid date range",
				Map.of("dateTo", "End date must be on or after start date")
			);
		}

		Specification<Delivery> spec = buildSpecification(search, status, fromInstant, toInstant, vehicleId, driverId);
		PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "scheduledAt", "id"));
		Page<Delivery> deliveriesPage = deliveryRepository.findAll(spec, pageable);

		List<Long> deliveryIds = deliveriesPage.getContent().stream().map(Delivery::getId).toList();
		Map<Long, DeliveryAssignment> latestAssignments = loadLatestAssignments(deliveryIds);
		Map<Long, Vehicle> vehiclesById = loadVehiclesById(latestAssignments.values());
		Map<Long, Driver> driversById = loadDriversById(latestAssignments.values());

		Page<DeliveryResponse> mapped = deliveriesPage.map(delivery -> {
			DeliveryAssignment assignment = latestAssignments.get(delivery.getId());
			Vehicle vehicle = assignment != null ? vehiclesById.get(assignment.getVehicleId()) : null;
			Driver driver = assignment != null ? driversById.get(assignment.getDriverId()) : null;
			return toResponse(delivery, assignment, vehicle, driver, Collections.emptyList());
		});

		return PagedResponse.from(mapped);
	}

	@Transactional(readOnly = true)
	public DeliveryResponse getDelivery(Long id) {
		Delivery delivery = findDeliveryOrThrow(id);
		return buildDetailedResponse(delivery);
	}

	@Transactional
	public DeliveryResponse createDelivery(CreateDeliveryRequest request, Long userId) {
		Instant now = Instant.now(clock);
		String tempNumber = "TMP-" + UUID.randomUUID().toString().replace("-", "").substring(0, 24);

		Delivery delivery = new Delivery(
			tempNumber,
			request.pickup().toEntity(),
			request.destination().toEntity(),
			request.packageDescription(),
			request.weightKg(),
			request.scheduledAt(),
			DeliveryStatus.PENDING
		);

		Delivery saved = deliveryRepository.saveAndFlush(delivery);
		saved.assignDeliveryNumber(String.format("DEL-%06d", saved.getId()));
		saved = deliveryRepository.save(saved);

		historyRepository.save(new DeliveryStatusHistory(
			saved.getId(),
			null,
			DeliveryStatus.PENDING,
			userId,
			now
		));

		return buildDetailedResponse(saved);
	}

	@Transactional
	public DeliveryResponse assignDelivery(Long deliveryId, AssignDeliveryRequest request, Long userId) {
		Delivery delivery = findDeliveryOrThrow(deliveryId);
		if (delivery.getStatus() != DeliveryStatus.PENDING) {
			throw new ConflictException("Only pending deliveries can be assigned");
		}

		Vehicle vehicle = vehicleRepository.findById(request.vehicleId())
			.orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));
		Driver driver = driverRepository.findById(request.driverId())
			.orElseThrow(() -> new ResourceNotFoundException("Driver not found"));

		validateVehicleEligibility(vehicle, delivery);
		validateDriverEligibility(driver);

		Instant now = Instant.now(clock);
		assignmentRepository.save(new DeliveryAssignment(
			delivery.getId(),
			vehicle.getId(),
			driver.getId(),
			now
		));

		vehicle.markOnDelivery();
		vehicleRepository.save(vehicle);

		delivery.transitionTo(DeliveryStatus.ASSIGNED);
		deliveryRepository.save(delivery);

		historyRepository.save(new DeliveryStatusHistory(
			delivery.getId(),
			DeliveryStatus.PENDING,
			DeliveryStatus.ASSIGNED,
			userId,
			now
		));

		return buildDetailedResponse(delivery);
	}

	@Transactional
	public DeliveryResponse updateStatus(Long deliveryId, UpdateDeliveryStatusRequest request, Long userId) {
		Delivery delivery = findDeliveryOrThrow(deliveryId);
		DeliveryStatus currentStatus = delivery.getStatus();
		DeliveryStatus targetStatus = request.status();

		if (currentStatus == DeliveryStatus.PENDING && targetStatus == DeliveryStatus.ASSIGNED) {
			throw new ConflictException("Assign a vehicle and driver using /assign before moving to ASSIGNED");
		}
		if (!ALLOWED_STATUS_TRANSITIONS.getOrDefault(currentStatus, Set.of()).contains(targetStatus)) {
			throw new ConflictException(
				"Invalid delivery status transition from " + currentStatus + " to " + targetStatus
			);
		}

		Instant now = Instant.now(clock);
		if (targetStatus == DeliveryStatus.DELIVERED || targetStatus == DeliveryStatus.CANCELLED) {
			releaseActiveAssignment(delivery.getId(), now);
		}

		delivery.transitionTo(targetStatus);
		deliveryRepository.save(delivery);

		historyRepository.save(new DeliveryStatusHistory(
			delivery.getId(),
			currentStatus,
			targetStatus,
			userId,
			now
		));

		return buildDetailedResponse(delivery);
	}

	private void validateVehicleEligibility(Vehicle vehicle, Delivery delivery) {
		if (!vehicle.isActive() || vehicle.getStatus() != VehicleStatus.AVAILABLE) {
			throw new ConflictException("Selected vehicle is not active or available for assignment");
		}
		if (assignmentRepository.existsByVehicleIdAndActiveTrue(vehicle.getId())) {
			throw new ConflictException("Vehicle is already assigned to another active delivery");
		}
		if (vehicle.getCapacityKg().compareTo(delivery.getWeightKg()) < 0) {
			throw new BusinessValidationException(
				"Vehicle capacity is insufficient for delivery weight",
				Map.of("vehicleId", "Vehicle capacity must be at least " + delivery.getWeightKg() + " kg")
			);
		}
	}

	private void validateDriverEligibility(Driver driver) {
		LocalDate today = LocalDate.now(clock);
		if (!driver.isEligibleForAssignment(today)) {
			throw new BusinessValidationException(
				"Selected driver is inactive or has an expired licence",
				Map.of("driverId", "Driver must be active with an unexpired licence")
			);
		}
	}

	private void releaseActiveAssignment(Long deliveryId, Instant releasedAt) {
		assignmentRepository.findByDeliveryIdAndActiveTrue(deliveryId).ifPresent(assignment -> {
			assignment.release(releasedAt);
			assignmentRepository.save(assignment);

			vehicleRepository.findById(assignment.getVehicleId()).ifPresent(vehicle -> {
				if (vehicle.isActive() && vehicle.getStatus() == VehicleStatus.ON_DELIVERY) {
					vehicle.markAvailable();
					vehicleRepository.save(vehicle);
				}
			});
		});
	}

	private Delivery findDeliveryOrThrow(Long id) {
		return deliveryRepository.findById(id)
			.orElseThrow(() -> new ResourceNotFoundException("Delivery not found"));
	}

	private DeliveryResponse buildDetailedResponse(Delivery delivery) {
		DeliveryAssignment assignment = assignmentRepository
			.findFirstByDeliveryIdOrderByAssignedAtDesc(delivery.getId())
			.orElse(null);

		Vehicle vehicle = assignment != null
			? vehicleRepository.findById(assignment.getVehicleId()).orElse(null)
			: null;
		Driver driver = assignment != null
			? driverRepository.findById(assignment.getDriverId()).orElse(null)
			: null;

		List<DeliveryStatusHistory> historyRows = historyRepository
			.findByDeliveryIdOrderByChangedAtAsc(delivery.getId());
		List<Long> userIds = historyRows.stream()
			.map(DeliveryStatusHistory::getChangedByUserId)
			.distinct()
			.toList();
		Map<Long, String> userNames = userIds.isEmpty()
			? Map.of()
			: userRepository.findAllById(userIds).stream()
				.collect(Collectors.toMap(User::getId, User::getName));

		List<DeliveryStatusHistoryResponse> historyResponses = historyRows.stream()
			.map(row -> DeliveryStatusHistoryResponse.from(
				row,
				userNames.getOrDefault(row.getChangedByUserId(), "User #" + row.getChangedByUserId())
			))
			.toList();

		return toResponse(delivery, assignment, vehicle, driver, historyResponses);
	}

	private DeliveryResponse toResponse(
		Delivery delivery,
		DeliveryAssignment assignment,
		Vehicle vehicle,
		Driver driver,
		List<DeliveryStatusHistoryResponse> history
	) {
		return new DeliveryResponse(
			delivery.getId(),
			delivery.getDeliveryNumber(),
			LocationDto.from(delivery.getPickup()),
			LocationDto.from(delivery.getDestination()),
			delivery.getPackageDescription(),
			delivery.getWeightKg(),
			delivery.getScheduledAt(),
			assignment != null ? assignment.getVehicleId() : null,
			vehicle != null ? vehicle.getRegistrationNumber() : null,
			assignment != null ? assignment.getDriverId() : null,
			driver != null ? driver.getFullName() : null,
			delivery.getStatus(),
			delivery.getCreatedAt(),
			delivery.getUpdatedAt(),
			history
		);
	}

	private Map<Long, DeliveryAssignment> loadLatestAssignments(List<Long> deliveryIds) {
		if (deliveryIds.isEmpty()) {
			return Map.of();
		}
		Map<Long, DeliveryAssignment> map = new HashMap<>();
		for (DeliveryAssignment assignment : assignmentRepository.findByDeliveryIdInOrderByAssignedAtDesc(deliveryIds)) {
			map.putIfAbsent(assignment.getDeliveryId(), assignment);
		}
		return map;
	}

	private Map<Long, Vehicle> loadVehiclesById(Iterable<DeliveryAssignment> assignments) {
		List<Long> ids = new ArrayList<>();
		for (DeliveryAssignment assignment : assignments) {
			ids.add(assignment.getVehicleId());
		}
		if (ids.isEmpty()) {
			return Map.of();
		}
		return vehicleRepository.findAllById(ids).stream()
			.collect(Collectors.toMap(Vehicle::getId, Function.identity()));
	}

	private Map<Long, Driver> loadDriversById(Iterable<DeliveryAssignment> assignments) {
		List<Long> ids = new ArrayList<>();
		for (DeliveryAssignment assignment : assignments) {
			ids.add(assignment.getDriverId());
		}
		if (ids.isEmpty()) {
			return Map.of();
		}
		return driverRepository.findAllById(ids).stream()
			.collect(Collectors.toMap(Driver::getId, Function.identity()));
	}

	private Specification<Delivery> buildSpecification(
		String search,
		DeliveryStatus status,
		Instant fromInstant,
		Instant toInstant,
		Long vehicleId,
		Long driverId
	) {
		return (root, query, cb) -> {
			List<Predicate> predicates = new ArrayList<>();
			if (search != null && !search.isBlank()) {
				String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
				predicates.add(cb.like(cb.lower(root.get("deliveryNumber")), pattern));
			}
			if (status != null) {
				predicates.add(cb.equal(root.get("status"), status));
			}
			if (fromInstant != null) {
				predicates.add(cb.greaterThanOrEqualTo(root.get("scheduledAt"), fromInstant));
			}
			if (toInstant != null) {
				predicates.add(cb.lessThanOrEqualTo(root.get("scheduledAt"), toInstant));
			}
			if (vehicleId != null || driverId != null) {
				Subquery<Long> subquery = query.subquery(Long.class);
				Root<DeliveryAssignment> assignmentRoot = subquery.from(DeliveryAssignment.class);
				List<Predicate> subPredicates = new ArrayList<>();
				subPredicates.add(cb.equal(assignmentRoot.get("deliveryId"), root.get("id")));
				if (vehicleId != null) {
					subPredicates.add(cb.equal(assignmentRoot.get("vehicleId"), vehicleId));
				}
				if (driverId != null) {
					subPredicates.add(cb.equal(assignmentRoot.get("driverId"), driverId));
				}
				subquery.select(assignmentRoot.get("deliveryId")).where(subPredicates.toArray(Predicate[]::new));
				predicates.add(cb.exists(subquery));
			}
			return cb.and(predicates.toArray(Predicate[]::new));
		};
	}
}
