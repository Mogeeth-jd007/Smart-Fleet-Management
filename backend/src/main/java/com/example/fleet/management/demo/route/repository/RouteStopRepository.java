package com.example.fleet.management.demo.route.repository;

import com.example.fleet.management.demo.route.model.RouteStop;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence access for ordered route stops.
 */
public interface RouteStopRepository extends JpaRepository<RouteStop, Long> {

	List<RouteStop> findByRoutePlanIdOrderByStopOrderAsc(Long routePlanId);
}
