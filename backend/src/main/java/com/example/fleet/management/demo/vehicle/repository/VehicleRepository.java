package com.example.fleet.management.demo.vehicle.repository;

import com.example.fleet.management.demo.vehicle.model.Vehicle;
import com.example.fleet.management.demo.vehicle.model.VehicleStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

/**
 * Persistence access and dynamic filtering for fleet vehicles.
 */
public interface VehicleRepository extends JpaRepository<Vehicle, Long>, JpaSpecificationExecutor<Vehicle> {

	boolean existsByRegistrationNumber(String registrationNumber);

	boolean existsByRegistrationNumberAndIdNot(String registrationNumber, Long id);

	List<Vehicle> findByActiveTrueOrderByRegistrationNumberAsc();

	@Query("SELECT v.status AS status, COUNT(v) AS total FROM Vehicle v WHERE v.active = TRUE GROUP BY v.status")
	List<VehicleStatusCount> countActiveVehiclesByStatus();

	interface VehicleStatusCount {
		VehicleStatus getStatus();

		long getTotal();
	}
}
