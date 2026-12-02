package com.example.fleet.management.demo.driver.repository;

import com.example.fleet.management.demo.driver.model.Driver;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * Persistence access and dynamic filtering for fleet drivers.
 */
public interface DriverRepository extends JpaRepository<Driver, Long>, JpaSpecificationExecutor<Driver> {

	boolean existsByLicenceNumber(String licenceNumber);

	boolean existsByLicenceNumberAndIdNot(String licenceNumber, Long id);
}
