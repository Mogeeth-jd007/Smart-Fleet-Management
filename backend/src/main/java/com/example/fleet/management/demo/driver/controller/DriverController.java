package com.example.fleet.management.demo.driver.controller;

import com.example.fleet.management.demo.common.response.PagedResponse;
import com.example.fleet.management.demo.driver.dto.CreateDriverRequest;
import com.example.fleet.management.demo.driver.dto.DriverResponse;
import com.example.fleet.management.demo.driver.dto.UpdateDriverRequest;
import com.example.fleet.management.demo.driver.service.DriverService;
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
 * REST endpoints for managing fleet drivers.
 */
@RestController
@RequestMapping("/api/drivers")
@PreAuthorize("hasAnyRole('ADMIN', 'FLEET_MANAGER')")
public class DriverController {

	private final DriverService driverService;

	public DriverController(DriverService driverService) {
		this.driverService = driverService;
	}

	@GetMapping
	public ResponseEntity<PagedResponse<DriverResponse>> listDrivers(
		@RequestParam(required = false) String search,
		@RequestParam(required = false) Boolean active,
		@RequestParam(required = false) Boolean eligibleOnly,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "20") int size
	) {
		return ResponseEntity.ok(driverService.listDrivers(search, active, eligibleOnly, page, size));
	}

	@PostMapping
	public ResponseEntity<DriverResponse> createDriver(@Valid @RequestBody CreateDriverRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(driverService.createDriver(request));
	}

	@GetMapping("/{id}")
	public ResponseEntity<DriverResponse> getDriver(@PathVariable Long id) {
		return ResponseEntity.ok(driverService.getDriver(id));
	}

	@PutMapping("/{id}")
	public ResponseEntity<DriverResponse> updateDriver(
		@PathVariable Long id,
		@Valid @RequestBody UpdateDriverRequest request
	) {
		return ResponseEntity.ok(driverService.updateDriver(id, request));
	}

	@PatchMapping("/{id}/deactivate")
	public ResponseEntity<DriverResponse> deactivateDriver(@PathVariable Long id) {
		return ResponseEntity.ok(driverService.deactivateDriver(id));
	}
}
