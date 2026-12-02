package com.example.fleet.management.demo.vehicle.repository;

import com.example.fleet.management.demo.vehicle.model.Vehicle;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * Persistence access and dynamic filtering for fleet vehicles.
 */
public interface VehicleRepository extends JpaRepository<Vehicle, Long>, JpaSpecificationExecutor<Vehicle> {

	boolean existsByRegistrationNumber(String registrationNumber);

	boolean existsByRegistrationNumberAndIdNot(String registrationNumber, Long id);

	List<Vehicle> findByActiveTrueOrderByRegistrationNumberAsc();
}
