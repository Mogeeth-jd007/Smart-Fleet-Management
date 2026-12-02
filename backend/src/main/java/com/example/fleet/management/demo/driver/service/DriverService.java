package com.example.fleet.management.demo.driver.service;

import com.example.fleet.management.demo.common.exception.BusinessValidationException;
import com.example.fleet.management.demo.common.exception.ConflictException;
import com.example.fleet.management.demo.common.exception.ResourceNotFoundException;
import com.example.fleet.management.demo.common.response.PagedResponse;
import com.example.fleet.management.demo.driver.dto.CreateDriverRequest;
import com.example.fleet.management.demo.driver.dto.DriverResponse;
import com.example.fleet.management.demo.driver.dto.UpdateDriverRequest;
import com.example.fleet.management.demo.driver.model.Driver;
import com.example.fleet.management.demo.driver.repository.DriverRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business logic and eligibility rules for fleet drivers.
 */
@Service
public class DriverService {

	private static final int MAX_PAGE_SIZE = 100;

	private final DriverRepository driverRepository;
	private final Clock clock;

	public DriverService(DriverRepository driverRepository, Clock clock) {
		this.driverRepository = driverRepository;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public PagedResponse<DriverResponse> listDrivers(
		String search,
		Boolean active,
		Boolean eligibleOnly,
		int page,
		int size
	) {
		if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
			throw new BusinessValidationException("Page must be >= 0 and size must be between 1 and 100");
		}

		LocalDate today = LocalDate.now(clock);
		Specification<Driver> spec = buildFilterSpecification(search, active, eligibleOnly, today);
		PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
		Page<DriverResponse> result = driverRepository.findAll(spec, pageable)
			.map(driver -> DriverResponse.from(driver, today));
		return PagedResponse.from(result);
	}

	@Transactional(readOnly = true)
	public DriverResponse getDriver(Long id) {
		Driver driver = findDriverOrThrow(id);
		return DriverResponse.from(driver, LocalDate.now(clock));
	}

	@Transactional
	public DriverResponse createDriver(CreateDriverRequest request) {
		String normalizedLicence = Driver.normalizeLicenceNumber(request.licenceNumber());
		if (driverRepository.existsByLicenceNumber(normalizedLicence)) {
			throw new ConflictException("A driver with this licence number already exists");
		}

		Driver driver = new Driver(
			request.fullName(),
			request.phone(),
			normalizedLicence,
			request.licenceExpiryDate(),
			true
		);
		Driver saved = driverRepository.save(driver);
		return DriverResponse.from(saved, LocalDate.now(clock));
	}

	@Transactional
	public DriverResponse updateDriver(Long id, UpdateDriverRequest request) {
		Driver driver = findDriverOrThrow(id);
		if (!driver.isActive()) {
			throw new ConflictException("Inactive drivers cannot be modified");
		}

		String normalizedLicence = Driver.normalizeLicenceNumber(request.licenceNumber());
		if (driverRepository.existsByLicenceNumberAndIdNot(normalizedLicence, id)) {
			throw new ConflictException("A driver with this licence number already exists");
		}

		driver.updateDetails(
			request.fullName(),
			request.phone(),
			normalizedLicence,
			request.licenceExpiryDate()
		);
		Driver saved = driverRepository.save(driver);
		return DriverResponse.from(saved, LocalDate.now(clock));
	}

	@Transactional
	public DriverResponse deactivateDriver(Long id) {
		Driver driver = findDriverOrThrow(id);
		if (!driver.isActive()) {
			return DriverResponse.from(driver, LocalDate.now(clock));
		}
		driver.deactivate();
		Driver saved = driverRepository.save(driver);
		return DriverResponse.from(saved, LocalDate.now(clock));
	}

	private Driver findDriverOrThrow(Long id) {
		return driverRepository.findById(id)
			.orElseThrow(() -> new ResourceNotFoundException("Driver not found"));
	}

	private Specification<Driver> buildFilterSpecification(
		String search,
		Boolean active,
		Boolean eligibleOnly,
		LocalDate today
	) {
		return (root, query, cb) -> {
			List<Predicate> predicates = new ArrayList<>();
			if (search != null && !search.isBlank()) {
				String trimmedLower = search.trim().toLowerCase(Locale.ROOT);
				String normalizedPhoneSearch = Driver.normalizePhone(search);
				Predicate nameMatch = cb.like(cb.lower(root.get("fullName")), "%" + trimmedLower + "%");
				if (normalizedPhoneSearch != null && !normalizedPhoneSearch.isBlank()) {
					Predicate phoneMatch = cb.like(root.get("phone"), "%" + normalizedPhoneSearch + "%");
					predicates.add(cb.or(nameMatch, phoneMatch));
				} else {
					predicates.add(nameMatch);
				}
			}
			if (active != null) {
				predicates.add(cb.equal(root.get("active"), active));
			}
			if (Boolean.TRUE.equals(eligibleOnly)) {
				predicates.add(cb.isTrue(root.get("active")));
				predicates.add(cb.greaterThanOrEqualTo(root.get("licenceExpiryDate"), today));
			}
			return cb.and(predicates.toArray(Predicate[]::new));
		};
	}
}
