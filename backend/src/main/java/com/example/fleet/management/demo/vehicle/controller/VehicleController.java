package com.example.fleet.management.demo.vehicle.controller;

import com.example.fleet.management.demo.common.response.PagedResponse;
import com.example.fleet.management.demo.vehicle.dto.CreateVehicleRequest;
import com.example.fleet.management.demo.vehicle.dto.UpdateVehicleRequest;
import com.example.fleet.management.demo.vehicle.dto.VehicleResponse;
import com.example.fleet.management.demo.vehicle.model.VehicleStatus;
import com.example.fleet.management.demo.vehicle.service.VehicleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for managing fleet vehicles.
 */
@RestController
@RequestMapping("/api/vehicles")
@PreAuthorize("hasAnyRole('ADMIN', 'FLEET_MANAGER')")
public class VehicleController {

	private final VehicleService vehicleService;

	public VehicleController(VehicleService vehicleService) {
		this.vehicleService = vehicleService;
	}

	@GetMapping
	public ResponseEntity<PagedResponse<VehicleResponse>> listVehicles(
		@RequestParam(required = false) String search,
		@RequestParam(required = false) VehicleStatus status,
		@RequestParam(required = false) String vehicleType,
		@RequestParam(required = false) Boolean active,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "20") int size
	) {
		return ResponseEntity.ok(vehicleService.listVehicles(search, status, vehicleType, active, page, size));
	}

	@PostMapping
	public ResponseEntity<VehicleResponse> createVehicle(@Valid @RequestBody CreateVehicleRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(vehicleService.createVehicle(request));
	}

	@GetMapping("/{id}")
	public ResponseEntity<VehicleResponse> getVehicle(@PathVariable Long id) {
		return ResponseEntity.ok(vehicleService.getVehicle(id));
	}

	@PutMapping("/{id}")
	public ResponseEntity<VehicleResponse> updateVehicle(
		@PathVariable Long id,
		@Valid @RequestBody UpdateVehicleRequest request
	) {
		return ResponseEntity.ok(vehicleService.updateVehicle(id, request));
	}

	@PatchMapping("/{id}/deactivate")
	public ResponseEntity<VehicleResponse> deactivateVehicle(@PathVariable Long id) {
		return ResponseEntity.ok(vehicleService.deactivateVehicle(id));
	}
}
