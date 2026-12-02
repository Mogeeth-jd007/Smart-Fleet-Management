package com.example.fleet.management.demo.route.repository;

import com.example.fleet.management.demo.route.model.RoutePlan;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence access for route plans.
 */
public interface RoutePlanRepository extends JpaRepository<RoutePlan, Long> {

	Optional<RoutePlan> findFirstByDeliveryIdOrderByCreatedAtDescIdDesc(Long deliveryId);
}
