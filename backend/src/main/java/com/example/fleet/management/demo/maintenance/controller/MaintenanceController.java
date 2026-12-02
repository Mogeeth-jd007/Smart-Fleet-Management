package com.example.fleet.management.demo.maintenance.controller;

import com.example.fleet.management.demo.common.response.PagedResponse;
import com.example.fleet.management.demo.maintenance.dto.CreateMaintenanceRecordRequest;
import com.example.fleet.management.demo.maintenance.dto.MaintenanceRecordResponse;
import com.example.fleet.management.demo.maintenance.dto.VehicleMaintenanceOverviewResponse;
import com.example.fleet.management.demo.maintenance.model.ServiceDueStatus;
import com.example.fleet.management.demo.maintenance.service.MaintenanceService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for vehicle maintenance records and service interval reminders.
 */
@RestController
@RequestMapping("/api")
@PreAuthorize("hasAnyRole('ADMIN', 'FLEET_MANAGER')")
public class MaintenanceController {

	private final MaintenanceService maintenanceService;

	public MaintenanceController(MaintenanceService maintenanceService) {
		this.maintenanceService = maintenanceService;
	}

	@PostMapping("/maintenance-records")
	public ResponseEntity<MaintenanceRecordResponse> createMaintenanceRecord(
		@Valid @RequestBody CreateMaintenanceRecordRequest request
	) {
		return ResponseEntity.status(HttpStatus.CREATED)
			.body(maintenanceService.createMaintenanceRecord(request));
	}

	@GetMapping("/maintenance-records")
	public ResponseEntity<PagedResponse<MaintenanceRecordResponse>> listMaintenanceRecords(
		@RequestParam(required = false) Long vehicleId,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "20") int size
	) {
		return ResponseEntity.ok(maintenanceService.listMaintenanceRecords(vehicleId, page, size));
	}

	@GetMapping("/maintenance/overview")
	public ResponseEntity<List<VehicleMaintenanceOverviewResponse>> getMaintenanceOverview(
		@RequestParam(required = false) Long vehicleId,
		@RequestParam(required = false) ServiceDueStatus dueStatus
	) {
		return ResponseEntity.ok(maintenanceService.getMaintenanceOverview(vehicleId, dueStatus));
	}
}
