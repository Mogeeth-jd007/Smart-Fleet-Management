package com.example.fleet.management.demo.delivery.repository;

import com.example.fleet.management.demo.delivery.model.DeliveryStatusHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence access for delivery status transition audit history.
 */
public interface DeliveryStatusHistoryRepository extends JpaRepository<DeliveryStatusHistory, Long> {

	List<DeliveryStatusHistory> findByDeliveryIdOrderByChangedAtAsc(Long deliveryId);
}
