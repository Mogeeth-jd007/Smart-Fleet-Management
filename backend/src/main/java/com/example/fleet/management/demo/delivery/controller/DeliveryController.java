package com.example.fleet.management.demo.delivery.controller;

import com.example.fleet.management.demo.common.response.PagedResponse;
import com.example.fleet.management.demo.delivery.dto.AssignDeliveryRequest;
import com.example.fleet.management.demo.delivery.dto.CreateDeliveryRequest;
import com.example.fleet.management.demo.delivery.dto.DeliveryResponse;
import com.example.fleet.management.demo.delivery.dto.UpdateDeliveryStatusRequest;
import com.example.fleet.management.demo.delivery.model.DeliveryStatus;
import com.example.fleet.management.demo.delivery.service.DeliveryService;
import com.example.fleet.management.demo.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for delivery creation, assignment, and lifecycle status updates.
 */
@RestController
@RequestMapping("/api/deliveries")
@PreAuthorize("hasAnyRole('ADMIN', 'FLEET_MANAGER')")
public class DeliveryController {

	private final DeliveryService deliveryService;

	public DeliveryController(DeliveryService deliveryService) {
		this.deliveryService = deliveryService;
	}

	@GetMapping
	public ResponseEntity<PagedResponse<DeliveryResponse>> listDeliveries(
		@RequestParam(required = false) String search,
		@RequestParam(required = false) DeliveryStatus status,
		@RequestParam(required = false) String dateFrom,
		@RequestParam(required = false) String dateTo,
		@RequestParam(required = false) Long vehicleId,
		@RequestParam(required = false) Long driverId,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "20") int size
	) {
		return ResponseEntity.ok(
			deliveryService.listDeliveries(search, status, dateFrom, dateTo, vehicleId, driverId, page, size)
		);
	}

	@PostMapping
	public ResponseEntity<DeliveryResponse> createDelivery(
		@Valid @RequestBody CreateDeliveryRequest request,
		@AuthenticationPrincipal UserPrincipal principal
	) {
		return ResponseEntity.status(HttpStatus.CREATED)
			.body(deliveryService.createDelivery(request, principal.getId()));
	}

	@GetMapping("/{id}")
	public ResponseEntity<DeliveryResponse> getDelivery(@PathVariable Long id) {
		return ResponseEntity.ok(deliveryService.getDelivery(id));
	}

	@PostMapping("/{id}/assign")
	public ResponseEntity<DeliveryResponse> assignDelivery(
		@PathVariable Long id,
		@Valid @RequestBody AssignDeliveryRequest request,
		@AuthenticationPrincipal UserPrincipal principal
	) {
		return ResponseEntity.ok(deliveryService.assignDelivery(id, request, principal.getId()));
	}

	@PatchMapping("/{id}/status")
	public ResponseEntity<DeliveryResponse> updateStatus(
		@PathVariable Long id,
		@Valid @RequestBody UpdateDeliveryStatusRequest request,
		@AuthenticationPrincipal UserPrincipal principal
	) {
		return ResponseEntity.ok(deliveryService.updateStatus(id, request, principal.getId()));
	}
}
