package com.example.fleet.management.demo.fuel.repository;

import com.example.fleet.management.demo.fuel.model.FuelRecord;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Persistence access and filtering for vehicle fuel logs.
 */
public interface FuelRecordRepository
	extends JpaRepository<FuelRecord, Long>, JpaSpecificationExecutor<FuelRecord> {

	Optional<FuelRecord> findFirstByVehicleIdOrderByOdometerKmDesc(Long vehicleId);

	Optional<FuelRecord> findFirstByVehicleIdOrderByRecordedAtDescIdDesc(Long vehicleId);

	@Query("""
		SELECT COUNT(f) AS recordCount,
		       COALESCE(SUM(f.fuelLitres), 0) AS totalLitres,
		       COALESCE(SUM(f.totalCost), 0) AS totalCost
		FROM FuelRecord f
		WHERE f.recordedAt >= :from AND f.recordedAt <= :to
		""")
	FuelPeriodAggregate summarizeFuelInPeriod(@Param("from") Instant from, @Param("to") Instant to);

	interface FuelPeriodAggregate {
		long getRecordCount();

		BigDecimal getTotalLitres();

		BigDecimal getTotalCost();
	}
}
