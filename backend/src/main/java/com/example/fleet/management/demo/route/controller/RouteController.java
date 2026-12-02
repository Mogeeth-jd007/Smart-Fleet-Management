package com.example.fleet.management.demo.route.controller;

import com.example.fleet.management.demo.route.dto.OptimizeRouteRequest;
import com.example.fleet.management.demo.route.dto.OptimizeRouteResponse;
import com.example.fleet.management.demo.route.dto.RoutePlanResponse;
import com.example.fleet.management.demo.route.dto.SaveRoutePlanRequest;
import com.example.fleet.management.demo.route.service.RouteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for single-vehicle multi-stop route optimization and saved route plans.
 */
@RestController
@RequestMapping("/api")
@PreAuthorize("hasAnyRole('ADMIN', 'FLEET_MANAGER')")
public class RouteController {

	private final RouteService routeService;

	public RouteController(RouteService routeService) {
		this.routeService = routeService;
	}

	@PostMapping("/routes/optimize")
	public ResponseEntity<OptimizeRouteResponse> optimizeRoute(@Valid @RequestBody OptimizeRouteRequest request) {
		return ResponseEntity.ok(routeService.optimizeRoute(request));
	}

	@PostMapping("/routes")
	public ResponseEntity<RoutePlanResponse> saveRoutePlan(@Valid @RequestBody SaveRoutePlanRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(routeService.saveRoutePlan(request));
	}

	@GetMapping("/routes/{id}")
	public ResponseEntity<RoutePlanResponse> getRoutePlan(@PathVariable Long id) {
		return ResponseEntity.ok(routeService.getRoutePlan(id));
	}

	@GetMapping("/deliveries/{deliveryId}/route")
	public ResponseEntity<RoutePlanResponse> getRoutePlanByDelivery(@PathVariable Long deliveryId) {
		return ResponseEntity.ok(routeService.getRoutePlanByDelivery(deliveryId));
	}
}
