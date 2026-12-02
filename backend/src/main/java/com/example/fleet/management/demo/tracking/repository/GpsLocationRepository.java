package com.example.fleet.management.demo.tracking.repository;

import com.example.fleet.management.demo.tracking.model.GpsLocation;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Persistence access for simulated vehicle GPS history and latest samples.
 */
public interface GpsLocationRepository extends JpaRepository<GpsLocation, Long> {

	Page<GpsLocation> findByVehicleIdOrderByRecordedAtDescIdDesc(Long vehicleId, Pageable pageable);

	@Query("""
		SELECT g FROM GpsLocation g
		WHERE g.vehicleId IN :vehicleIds
		  AND g.recordedAt = (
			SELECT MAX(g2.recordedAt) FROM GpsLocation g2 WHERE g2.vehicleId = g.vehicleId
		  )
		""")
	List<GpsLocation> findLatestForVehicles(@Param("vehicleIds") Collection<Long> vehicleIds);
}
