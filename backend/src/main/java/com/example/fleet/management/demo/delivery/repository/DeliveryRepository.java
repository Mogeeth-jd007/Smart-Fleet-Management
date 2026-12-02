package com.example.fleet.management.demo.delivery.repository;

import com.example.fleet.management.demo.delivery.model.Delivery;
import com.example.fleet.management.demo.delivery.model.DeliveryStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

/**
 * Persistence access and dynamic filtering for deliveries.
 */
public interface DeliveryRepository extends JpaRepository<Delivery, Long>, JpaSpecificationExecutor<Delivery> {

	@Query("SELECT d.status AS status, COUNT(d) AS total FROM Delivery d GROUP BY d.status")
	List<DeliveryStatusCount> countDeliveriesByStatus();

	interface DeliveryStatusCount {
		DeliveryStatus getStatus();

		long getTotal();
	}
}
