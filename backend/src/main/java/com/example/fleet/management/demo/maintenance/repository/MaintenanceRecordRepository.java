package com.example.fleet.management.demo.maintenance.repository;

import com.example.fleet.management.demo.maintenance.model.MaintenanceRecord;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Persistence access for vehicle maintenance records.
 */
public interface MaintenanceRecordRepository extends JpaRepository<MaintenanceRecord, Long> {

	Page<MaintenanceRecord> findAllByOrderByServiceDateDescOdometerAtServiceKmDescIdDesc(Pageable pageable);

	Page<MaintenanceRecord> findByVehicleIdOrderByServiceDateDescOdometerAtServiceKmDescIdDesc(
		Long vehicleId,
		Pageable pageable
	);

	List<MaintenanceRecord> findByVehicleIdInOrderByServiceDateDescOdometerAtServiceKmDescIdDesc(
		Collection<Long> vehicleIds
	);

	@Query(
		value = """
			SELECT
			  CAST(COALESCE(SUM(CASE WHEN (latest.next_odo - v.current_odometer_km) < 0 THEN 1 ELSE 0 END), 0) AS SIGNED) AS overdueCount,
			  CAST(COALESCE(SUM(CASE WHEN (latest.next_odo - v.current_odometer_km) >= 0
			                     AND (latest.next_odo - v.current_odometer_km) <= :thresholdKm THEN 1 ELSE 0 END), 0) AS SIGNED) AS dueSoonCount
			FROM vehicles v
			INNER JOIN (
			  SELECT
			    m.vehicle_id,
			    (m.odometer_at_service_km + m.service_interval_km) AS next_odo,
			    ROW_NUMBER() OVER (
			      PARTITION BY m.vehicle_id
			      ORDER BY m.service_date DESC, m.odometer_at_service_km DESC, m.id DESC
			    ) AS rn
			  FROM maintenance_records m
			) latest ON latest.vehicle_id = v.id AND latest.rn = 1
			WHERE v.active = TRUE
			""",
		nativeQuery = true
	)
	MaintenanceReminderCounts countActiveVehicleReminders(@Param("thresholdKm") BigDecimal thresholdKm);

	interface MaintenanceReminderCounts {
		long getOverdueCount();

		long getDueSoonCount();
	}
}
