package com.example.fleet.management.demo.fuel.controller;

import com.example.fleet.management.demo.common.response.PagedResponse;
import com.example.fleet.management.demo.fuel.dto.CreateFuelRecordRequest;
import com.example.fleet.management.demo.fuel.dto.FuelRecordResponse;
import com.example.fleet.management.demo.fuel.dto.VehicleFuelSummaryResponse;
import com.example.fleet.management.demo.fuel.service.FuelService;
import com.example.fleet.management.demo.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for vehicle fuel logs and interval-based mileage summaries.
 */
@RestController
@RequestMapping("/api")
@PreAuthorize("hasAnyRole('ADMIN', 'FLEET_MANAGER')")
public class FuelController {

	private final FuelService fuelService;

	public FuelController(FuelService fuelService) {
		this.fuelService = fuelService;
	}

	@PostMapping("/fuel-records")
	public ResponseEntity<FuelRecordResponse> createFuelRecord(
		@Valid @RequestBody CreateFuelRecordRequest request,
		@AuthenticationPrincipal UserPrincipal principal
	) {
		return ResponseEntity.status(HttpStatus.CREATED)
			.body(fuelService.createFuelRecord(request, principal.getId()));
	}

	@GetMapping("/fuel-records")
	public ResponseEntity<PagedResponse<FuelRecordResponse>> listFuelRecords(
		@RequestParam(required = false) Long vehicleId,
		@RequestParam(required = false) String dateFrom,
		@RequestParam(required = false) String dateTo,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "20") int size
	) {
		return ResponseEntity.ok(fuelService.listFuelRecords(vehicleId, dateFrom, dateTo, page, size));
	}

	@GetMapping("/vehicles/{vehicleId}/fuel-summary")
	public ResponseEntity<VehicleFuelSummaryResponse> getVehicleFuelSummary(
		@PathVariable Long vehicleId,
		@RequestParam(required = false) String dateFrom,
		@RequestParam(required = false) String dateTo
	) {
		return ResponseEntity.ok(fuelService.getVehicleFuelSummary(vehicleId, dateFrom, dateTo));
	}
}
