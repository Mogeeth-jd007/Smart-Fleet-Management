package com.example.fleet.management.demo.delivery.repository;

import com.example.fleet.management.demo.delivery.model.DeliveryAssignment;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence access for delivery vehicle/driver assignments.
 */
public interface DeliveryAssignmentRepository extends JpaRepository<DeliveryAssignment, Long> {

	boolean existsByVehicleIdAndActiveTrue(Long vehicleId);

	Optional<DeliveryAssignment> findByDeliveryIdAndActiveTrue(Long deliveryId);

	Optional<DeliveryAssignment> findFirstByDeliveryIdOrderByAssignedAtDesc(Long deliveryId);

	List<DeliveryAssignment> findByDeliveryIdInOrderByAssignedAtDesc(Collection<Long> deliveryIds);
}
