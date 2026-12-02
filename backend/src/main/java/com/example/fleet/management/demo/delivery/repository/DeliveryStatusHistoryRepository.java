package com.example.fleet.management.demo.delivery.repository;

import com.example.fleet.management.demo.delivery.model.DeliveryStatusHistory;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Persistence access for delivery status transition audit history.
 */
public interface DeliveryStatusHistoryRepository extends JpaRepository<DeliveryStatusHistory, Long> {

	List<DeliveryStatusHistory> findByDeliveryIdOrderByChangedAtAsc(Long deliveryId);

	@Query("""
		SELECT COUNT(DISTINCT h.deliveryId)
		FROM DeliveryStatusHistory h
		JOIN Delivery d ON d.id = h.deliveryId
		WHERE h.newStatus = com.example.fleet.management.demo.delivery.model.DeliveryStatus.DELIVERED
		  AND d.status = com.example.fleet.management.demo.delivery.model.DeliveryStatus.DELIVERED
		  AND h.changedAt >= :from
		  AND h.changedAt <= :to
		""")
	long countCompletedDeliveriesInPeriod(@Param("from") Instant from, @Param("to") Instant to);
}
