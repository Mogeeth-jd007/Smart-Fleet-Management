package com.example.fleet.management.demo.tracking.controller;

import com.example.fleet.management.demo.common.response.PagedResponse;
import com.example.fleet.management.demo.tracking.dto.GpsLocationResponse;
import com.example.fleet.management.demo.tracking.dto.IngestLocationRequest;
import com.example.fleet.management.demo.tracking.dto.LatestVehicleLocationResponse;
import com.example.fleet.management.demo.tracking.service.TrackingService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for simulated GPS ingestion, latest vehicle positions, and location history.
 */
@RestController
@RequestMapping("/api/tracking")
@PreAuthorize("hasAnyRole('ADMIN', 'FLEET_MANAGER')")
public class TrackingController {

	private final TrackingService trackingService;

	public TrackingController(TrackingService trackingService) {
		this.trackingService = trackingService;
	}

	@PostMapping("/locations")
	public ResponseEntity<GpsLocationResponse> ingestLocation(@Valid @RequestBody IngestLocationRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(trackingService.ingestLocation(request));
	}

	@GetMapping("/latest")
	public ResponseEntity<List<LatestVehicleLocationResponse>> getLatestLocations() {
		return ResponseEntity.ok(trackingService.getLatestLocations());
	}

	@GetMapping("/vehicles/{vehicleId}/history")
	public ResponseEntity<PagedResponse<GpsLocationResponse>> getVehicleHistory(
		@PathVariable Long vehicleId,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "20") int size
	) {
		return ResponseEntity.ok(trackingService.getVehicleHistory(vehicleId, page, size));
	}
}
