package com.example.fleet.management.demo.fuel.service;

import com.example.fleet.management.demo.common.exception.BusinessValidationException;
import com.example.fleet.management.demo.common.exception.ConflictException;
import com.example.fleet.management.demo.common.exception.ResourceNotFoundException;
import com.example.fleet.management.demo.common.response.PagedResponse;
import com.example.fleet.management.demo.common.validation.DateFilterParser;
import com.example.fleet.management.demo.fuel.dto.CreateFuelRecordRequest;
import com.example.fleet.management.demo.fuel.dto.FuelRecordResponse;
import com.example.fleet.management.demo.fuel.dto.VehicleFuelSummaryResponse;
import com.example.fleet.management.demo.fuel.model.FuelRecord;
import com.example.fleet.management.demo.fuel.repository.FuelRecordRepository;
import com.example.fleet.management.demo.vehicle.model.Vehicle;
import com.example.fleet.management.demo.vehicle.repository.VehicleRepository;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business logic for recording fuel logs and computing interval-only mileage and INR cost/km.
 */
@Service
public class FuelService {

	private static final int MAX_PAGE_SIZE = 100;
	private static final String CURRENCY = "INR";

	private final FuelRecordRepository fuelRecordRepository;
	private final VehicleRepository vehicleRepository;

	public FuelService(FuelRecordRepository fuelRecordRepository, VehicleRepository vehicleRepository) {
		this.fuelRecordRepository = fuelRecordRepository;
		this.vehicleRepository = vehicleRepository;
	}

	@Transactional
	public FuelRecordResponse createFuelRecord(CreateFuelRecordRequest request, Long userId) {
		Vehicle vehicle = vehicleRepository.findById(request.vehicleId())
			.orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));
		if (!vehicle.isActive()) {
			throw new ConflictException("Cannot record fuel for an inactive vehicle");
		}

		BigDecimal minimumAllowedOdometer = fuelRecordRepository
			.findFirstByVehicleIdOrderByOdometerKmDesc(vehicle.getId())
			.map(FuelRecord::getOdometerKm)
			.map(latestFuelOdo -> latestFuelOdo.max(vehicle.getCurrentOdometerKm()))
			.orElse(vehicle.getCurrentOdometerKm());

		if (request.odometerKm().compareTo(minimumAllowedOdometer) < 0) {
			throw new BusinessValidationException(
				"Odometer reading cannot be lower than the latest accepted reading",
				Map.of(
					"odometerKm",
					"Must be at least " + minimumAllowedOdometer + " km"
				)
			);
		}

		FuelRecord latestByTime = fuelRecordRepository
			.findFirstByVehicleIdOrderByRecordedAtDescIdDesc(vehicle.getId())
			.orElse(null);

		FuelRecord saved = fuelRecordRepository.save(new FuelRecord(
			vehicle.getId(),
			request.recordedAt(),
			request.odometerKm(),
			request.fuelLitres(),
			request.totalCost(),
			userId
		));

		boolean isNewestTimestamp = latestByTime == null
			|| !request.recordedAt().isBefore(latestByTime.getRecordedAt());
		if (isNewestTimestamp) {
			vehicle.updateOdometerIfNewer(request.odometerKm());
			vehicleRepository.save(vehicle);
		}

		return FuelRecordResponse.from(saved, vehicle.getRegistrationNumber());
	}

	@Transactional(readOnly = true)
	public PagedResponse<FuelRecordResponse> listFuelRecords(
		Long vehicleId,
		String dateFrom,
		String dateTo,
		int page,
		int size
	) {
		if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
			throw new BusinessValidationException("Page must be >= 0 and size must be between 1 and 100");
		}

		Instant fromInstant = DateFilterParser.parseStartInclusive(dateFrom, "dateFrom");
		Instant toInstant = DateFilterParser.parseEndInclusive(dateTo, "dateTo");
		validateDateRange(fromInstant, toInstant);

		Specification<FuelRecord> spec = buildFilterSpecification(vehicleId, fromInstant, toInstant);
		PageRequest pageable = PageRequest.of(
			page,
			size,
			Sort.by(Sort.Order.desc("recordedAt"), Sort.Order.desc("id"))
		);
		Page<FuelRecord> pageData = fuelRecordRepository.findAll(spec, pageable);

		List<Long> vehicleIds = pageData.getContent().stream()
			.map(FuelRecord::getVehicleId)
			.distinct()
			.toList();
		Map<Long, String> registrations = vehicleIds.isEmpty()
			? Map.of()
			: vehicleRepository.findAllById(vehicleIds).stream()
				.collect(Collectors.toMap(Vehicle::getId, Vehicle::getRegistrationNumber));

		Page<FuelRecordResponse> mapped = pageData.map(record ->
			FuelRecordResponse.from(record, registrations.get(record.getVehicleId()))
		);
		return PagedResponse.from(mapped);
	}

	@Transactional(readOnly = true)
	public VehicleFuelSummaryResponse getVehicleFuelSummary(Long vehicleId, String dateFrom, String dateTo) {
		Vehicle vehicle = vehicleRepository.findById(vehicleId)
			.orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));

		Instant fromInstant = DateFilterParser.parseStartInclusive(dateFrom, "dateFrom");
		Instant toInstant = DateFilterParser.parseEndInclusive(dateTo, "dateTo");
		validateDateRange(fromInstant, toInstant);

		Specification<FuelRecord> spec = buildFilterSpecification(vehicleId, fromInstant, toInstant);
		List<FuelRecord> records = fuelRecordRepository.findAll(
			spec,
			Sort.by(Sort.Order.asc("odometerKm"), Sort.Order.asc("recordedAt"), Sort.Order.asc("id"))
		);

		if (records.isEmpty()) {
			return new VehicleFuelSummaryResponse(
				vehicle.getId(),
				vehicle.getRegistrationNumber(),
				0,
				BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
				BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
				CURRENCY,
				null,
				null,
				null,
				false,
				null,
				null,
				"No fuel records found for the selected period."
			);
		}

		BigDecimal totalLitres = records.stream()
			.map(FuelRecord::getFuelLitres)
			.reduce(BigDecimal.ZERO, BigDecimal::add)
			.setScale(2, RoundingMode.HALF_UP);

		BigDecimal totalCost = records.stream()
			.map(FuelRecord::getTotalCost)
			.reduce(BigDecimal.ZERO, BigDecimal::add)
			.setScale(2, RoundingMode.HALF_UP);

		BigDecimal firstOdo = records.get(0).getOdometerKm();
		BigDecimal lastOdo = records.get(records.size() - 1).getOdometerKm();
		BigDecimal distanceKm = lastOdo.subtract(firstOdo).setScale(2, RoundingMode.HALF_UP);

		if (records.size() < 2 || distanceKm.compareTo(BigDecimal.ZERO) <= 0) {
			return new VehicleFuelSummaryResponse(
				vehicle.getId(),
				vehicle.getRegistrationNumber(),
				records.size(),
				totalLitres,
				totalCost,
				CURRENCY,
				firstOdo,
				lastOdo,
				BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
				false,
				null,
				null,
				"At least two fuel records with a positive odometer distance interval are required to calculate mileage and cost per km."
			);
		}

		// Convention: baseline record sets starting odometer; fuel & cost for the covered interval
		// come from subsequent fills across (firstOdometerKm -> lastOdometerKm].
		BigDecimal intervalFuelLitres = records.subList(1, records.size()).stream()
			.map(FuelRecord::getFuelLitres)
			.reduce(BigDecimal.ZERO, BigDecimal::add);

		BigDecimal intervalCost = records.subList(1, records.size()).stream()
			.map(FuelRecord::getTotalCost)
			.reduce(BigDecimal.ZERO, BigDecimal::add);

		BigDecimal mileageKmPerLitre = intervalFuelLitres.compareTo(BigDecimal.ZERO) > 0
			? distanceKm.divide(intervalFuelLitres, 2, RoundingMode.HALF_UP)
			: null;

		BigDecimal costPerKm = intervalCost.divide(distanceKm, 2, RoundingMode.HALF_UP);

		return new VehicleFuelSummaryResponse(
			vehicle.getId(),
			vehicle.getRegistrationNumber(),
			records.size(),
			totalLitres,
			totalCost,
			CURRENCY,
			firstOdo,
			lastOdo,
			distanceKm,
			mileageKmPerLitre != null,
			mileageKmPerLitre,
			costPerKm,
			"Mileage and cost per km are computed across the odometer interval (" + firstOdo + " km to " + lastOdo + " km)."
		);
	}

	private void validateDateRange(Instant fromInstant, Instant toInstant) {
		if (fromInstant != null && toInstant != null && fromInstant.isAfter(toInstant)) {
			throw new BusinessValidationException(
				"Invalid date range",
				Map.of("dateTo", "End date must be on or after start date")
			);
		}
	}

	private Specification<FuelRecord> buildFilterSpecification(
		Long vehicleId,
		Instant fromInstant,
		Instant toInstant
	) {
		return (root, query, cb) -> {
			List<Predicate> predicates = new ArrayList<>();
			if (vehicleId != null) {
				predicates.add(cb.equal(root.get("vehicleId"), vehicleId));
			}
			if (fromInstant != null) {
				predicates.add(cb.greaterThanOrEqualTo(root.get("recordedAt"), fromInstant));
			}
			if (toInstant != null) {
				predicates.add(cb.lessThanOrEqualTo(root.get("recordedAt"), toInstant));
			}
			return cb.and(predicates.toArray(Predicate[]::new));
		};
	}
}
