package com.example.fleet.management.demo.dashboard.controller;

import com.example.fleet.management.demo.dashboard.dto.DashboardSummaryResponse;
import com.example.fleet.management.demo.dashboard.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint for aggregated operational dashboard metrics.
 */
@RestController
@RequestMapping("/api/dashboard")
@PreAuthorize("hasAnyRole('ADMIN', 'FLEET_MANAGER')")
public class DashboardController {

	private final DashboardService dashboardService;

	public DashboardController(DashboardService dashboardService) {
		this.dashboardService = dashboardService;
	}

	@GetMapping("/summary")
	public ResponseEntity<DashboardSummaryResponse> getSummary(
		@RequestParam(required = false) String dateFrom,
		@RequestParam(required = false) String dateTo
	) {
		return ResponseEntity.ok(dashboardService.getSummary(dateFrom, dateTo));
	}
}
