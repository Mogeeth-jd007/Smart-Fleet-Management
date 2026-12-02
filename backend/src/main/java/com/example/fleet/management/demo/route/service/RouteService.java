package com.example.fleet.management.demo.route.service;

import com.example.fleet.management.demo.common.exception.BusinessValidationException;
import com.example.fleet.management.demo.common.exception.ConflictException;
import com.example.fleet.management.demo.common.exception.ResourceNotFoundException;
import com.example.fleet.management.demo.delivery.repository.DeliveryRepository;
import com.example.fleet.management.demo.route.dto.OptimizeRouteRequest;
import com.example.fleet.management.demo.route.dto.OptimizeRouteResponse;
import com.example.fleet.management.demo.route.dto.RoutePlanResponse;
import com.example.fleet.management.demo.route.dto.RoutePointDto;
import com.example.fleet.management.demo.route.dto.SaveRoutePlanRequest;
import com.example.fleet.management.demo.route.model.RoutePlan;
import com.example.fleet.management.demo.route.model.RouteStop;
import com.example.fleet.management.demo.route.repository.RoutePlanRepository;
import com.example.fleet.management.demo.route.repository.RouteStopRepository;
import com.example.fleet.management.demo.vehicle.model.Vehicle;
import com.example.fleet.management.demo.vehicle.repository.VehicleRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Heuristic single-vehicle multi-stop route planning and persistence service.
 */
@Service
public class RouteService {

	public static final String METHOD_HEURISTIC = "NEAREST_NEIGHBOUR_2OPT_HEURISTIC";
	public static final String METHOD_ORIGINAL = "ORIGINAL_ORDER_PRESERVED";
	public static final String METHOD_NO_COORDINATES = "ORIGINAL_ORDER_NO_COORDINATES";
	public static final String DISTANCE_UNAVAILABLE = "UNAVAILABLE_MISSING_COORDINATES";

	private static final int MAX_TWO_OPT_PASSES = 50;

	private final RoutePlanRepository routePlanRepository;
	private final RouteStopRepository routeStopRepository;
	private final VehicleRepository vehicleRepository;
	private final DeliveryRepository deliveryRepository;
	private final DistanceCalculator distanceCalculator;

	public RouteService(
		RoutePlanRepository routePlanRepository,
		RouteStopRepository routeStopRepository,
		VehicleRepository vehicleRepository,
		DeliveryRepository deliveryRepository,
		DistanceCalculator distanceCalculator
	) {
		this.routePlanRepository = routePlanRepository;
		this.routeStopRepository = routeStopRepository;
		this.vehicleRepository = vehicleRepository;
		this.deliveryRepository = deliveryRepository;
		this.distanceCalculator = distanceCalculator;
	}

	@Transactional(readOnly = true)
	public OptimizeRouteResponse optimizeRoute(OptimizeRouteRequest request) {
		validateAssociations(request.vehicleId(), request.deliveryId());
		validatePointCoordinates(request.origin(), "origin");
		List<RoutePointDto> normalizedOriginal = normalizeStops(request.stops());

		boolean coordsReady = allHaveCoordinates(request.origin(), normalizedOriginal);
		if (!coordsReady) {
			return new OptimizeRouteResponse(
				request.vehicleId(),
				request.deliveryId(),
				request.origin(),
				normalizedOriginal,
				normalizedOriginal,
				null,
				null,
				METHOD_NO_COORDINATES,
				DISTANCE_UNAVAILABLE,
				false,
				"Coordinates are missing on the origin or one or more stops. Straight-line heuristic ordering and distance estimates are unavailable."
			);
		}

		BigDecimal originalDistance = roundKm(computePathDistanceKm(request.origin(), normalizedOriginal));
		List<RoutePointDto> nearest = nearestNeighbour(request.origin(), normalizedOriginal);
		List<RoutePointDto> improved = twoOptImprove(request.origin(), nearest);
		List<RoutePointDto> finalOrder = resequence(improved);
		BigDecimal optimizedDistance = roundKm(computePathDistanceKm(request.origin(), finalOrder));

		return new OptimizeRouteResponse(
			request.vehicleId(),
			request.deliveryId(),
			request.origin(),
			normalizedOriginal,
			finalOrder,
			originalDistance,
			optimizedDistance,
			METHOD_HEURISTIC,
			distanceCalculator.distanceType(),
			true,
			"Calculated using a nearest-neighbour + 2-opt heuristic on straight-line (Haversine) distances. Not a road distance or traffic-aware global optimum."
		);
	}

	@Transactional
	public RoutePlanResponse saveRoutePlan(SaveRoutePlanRequest request) {
		Vehicle vehicle = validateAssociations(request.vehicleId(), request.deliveryId());
		validatePointCoordinates(request.origin(), "origin");
		List<RoutePointDto> stops = normalizeStops(request.stops());

		boolean coordsReady = allHaveCoordinates(request.origin(), stops);
		BigDecimal estimatedDistance = coordsReady
			? roundKm(computePathDistanceKm(request.origin(), stops))
			: null;

		String distanceType = coordsReady ? distanceCalculator.distanceType() : DISTANCE_UNAVAILABLE;
		String calculationMethod = resolveSavedMethod(request.calculationMethod(), coordsReady);

		RoutePlan plan = routePlanRepository.save(new RoutePlan(
			request.deliveryId(),
			vehicle.getId(),
			request.origin().label(),
			request.origin().address(),
			request.origin().latitude(),
			request.origin().longitude(),
			estimatedDistance,
			calculationMethod,
			distanceType
		));

		List<RouteStop> savedStops = new ArrayList<>(stops.size());
		for (int i = 0; i < stops.size(); i++) {
			RoutePointDto stop = stops.get(i);
			savedStops.add(new RouteStop(
				plan.getId(),
				stop.stopId(),
				i + 1,
				stop.originalOrder() != null ? stop.originalOrder() : i + 1,
				stop.label(),
				stop.address(),
				stop.latitude(),
				stop.longitude()
			));
		}
		routeStopRepository.saveAll(savedStops);

		return toResponse(plan, vehicle.getRegistrationNumber(), savedStops);
	}

	@Transactional(readOnly = true)
	public RoutePlanResponse getRoutePlan(Long id) {
		RoutePlan plan = routePlanRepository.findById(id)
			.orElseThrow(() -> new ResourceNotFoundException("Route plan not found"));
		return buildResponseForPlan(plan);
	}

	@Transactional(readOnly = true)
	public RoutePlanResponse getRoutePlanByDelivery(Long deliveryId) {
		if (!deliveryRepository.existsById(deliveryId)) {
			throw new ResourceNotFoundException("Delivery not found");
		}
		RoutePlan plan = routePlanRepository.findFirstByDeliveryIdOrderByCreatedAtDescIdDesc(deliveryId)
			.orElseThrow(() -> new ResourceNotFoundException("No route plan saved for this delivery"));
		return buildResponseForPlan(plan);
	}

	private RoutePlanResponse buildResponseForPlan(RoutePlan plan) {
		String registration = vehicleRepository.findById(plan.getVehicleId())
			.map(Vehicle::getRegistrationNumber)
			.orElse(null);
		List<RouteStop> stops = routeStopRepository.findByRoutePlanIdOrderByStopOrderAsc(plan.getId());
		return toResponse(plan, registration, stops);
	}

	private Vehicle validateAssociations(Long vehicleId, Long deliveryId) {
		Vehicle vehicle = vehicleRepository.findById(vehicleId)
			.orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));
		if (!vehicle.isActive()) {
			throw new ConflictException("Cannot plan a route for an inactive vehicle");
		}
		if (deliveryId != null && !deliveryRepository.existsById(deliveryId)) {
			throw new ResourceNotFoundException("Delivery not found");
		}
		return vehicle;
	}

	private List<RoutePointDto> normalizeStops(List<RoutePointDto> stops) {
		List<RoutePointDto> normalized = new ArrayList<>(stops.size());
		for (int i = 0; i < stops.size(); i++) {
			RoutePointDto stop = stops.get(i);
			validatePointCoordinates(stop, "stops[" + i + "]");
			String stopId = (stop.stopId() != null && !stop.stopId().isBlank())
				? stop.stopId().trim()
				: "stop-" + (i + 1);
			int originalOrder = stop.originalOrder() != null ? stop.originalOrder() : i + 1;
			normalized.add(new RoutePointDto(
				stopId,
				stop.label().trim(),
				stop.address().trim(),
				stop.latitude(),
				stop.longitude(),
				i + 1,
				originalOrder
			));
		}
		return normalized;
	}

	private void validatePointCoordinates(RoutePointDto point, String fieldPrefix) {
		boolean hasLat = point.latitude() != null;
		boolean hasLng = point.longitude() != null;
		if (hasLat != hasLng) {
			throw new BusinessValidationException(
				"Incomplete coordinates",
				Map.of(fieldPrefix, "Both latitude and longitude must be provided together")
			);
		}
	}

	private boolean allHaveCoordinates(RoutePointDto origin, List<RoutePointDto> stops) {
		return origin.hasCoordinates() && stops.stream().allMatch(RoutePointDto::hasCoordinates);
	}

	private List<RoutePointDto> nearestNeighbour(RoutePointDto origin, List<RoutePointDto> stops) {
		List<RoutePointDto> remaining = new ArrayList<>(stops);
		List<RoutePointDto> ordered = new ArrayList<>(stops.size());
		RoutePointDto current = origin;

		while (!remaining.isEmpty()) {
			int bestIdx = 0;
			double bestDist = Double.MAX_VALUE;
			for (int i = 0; i < remaining.size(); i++) {
				RoutePointDto candidate = remaining.get(i);
				double dist = distanceCalculator.distanceKm(
					current.latitude(), current.longitude(),
					candidate.latitude(), candidate.longitude()
				);
				if (dist < bestDist) {
					bestDist = dist;
					bestIdx = i;
				}
			}
			RoutePointDto chosen = remaining.remove(bestIdx);
			ordered.add(chosen);
			current = chosen;
		}
		return ordered;
	}

	private List<RoutePointDto> twoOptImprove(RoutePointDto origin, List<RoutePointDto> initialOrder) {
		if (initialOrder.size() < 3) {
			return initialOrder;
		}
		List<RoutePointDto> best = new ArrayList<>(initialOrder);
		double bestDistance = computePathDistanceKm(origin, best);
		boolean improved = true;
		int pass = 0;

		while (improved && pass < MAX_TWO_OPT_PASSES) {
			improved = false;
			pass++;
			for (int i = 0; i < best.size() - 1; i++) {
				for (int j = i + 1; j < best.size(); j++) {
					List<RoutePointDto> candidate = new ArrayList<>(best);
					Collections.reverse(candidate.subList(i, j + 1));
					double candidateDistance = computePathDistanceKm(origin, candidate);
					if (candidateDistance + 1e-6 < bestDistance) {
						best = candidate;
						bestDistance = candidateDistance;
						improved = true;
					}
				}
			}
		}
		return best;
	}

	private List<RoutePointDto> resequence(List<RoutePointDto> stops) {
		List<RoutePointDto> result = new ArrayList<>(stops.size());
		for (int i = 0; i < stops.size(); i++) {
			RoutePointDto s = stops.get(i);
			result.add(new RoutePointDto(
				s.stopId(),
				s.label(),
				s.address(),
				s.latitude(),
				s.longitude(),
				i + 1,
				s.originalOrder()
			));
		}
		return result;
	}

	private double computePathDistanceKm(RoutePointDto origin, List<RoutePointDto> stops) {
		double total = 0.0;
		RoutePointDto prev = origin;
		for (RoutePointDto stop : stops) {
			total += distanceCalculator.distanceKm(
				prev.latitude(), prev.longitude(),
				stop.latitude(), stop.longitude()
			);
			prev = stop;
		}
		return total;
	}

	private BigDecimal roundKm(double km) {
		return BigDecimal.valueOf(km).setScale(2, RoundingMode.HALF_UP);
	}

	private String resolveSavedMethod(String requestedMethod, boolean coordsReady) {
		if (!coordsReady) {
			return METHOD_NO_COORDINATES;
		}
		if (METHOD_HEURISTIC.equals(requestedMethod)) {
			return METHOD_HEURISTIC;
		}
		return METHOD_ORIGINAL;
	}

	private RoutePlanResponse toResponse(RoutePlan plan, String registration, List<RouteStop> stops) {
		RoutePointDto origin = new RoutePointDto(
			"origin",
			plan.getOriginLabel(),
			plan.getOriginAddress(),
			plan.getOriginLatitude(),
			plan.getOriginLongitude(),
			0,
			0
		);
		List<RoutePointDto> stopDtos = stops.stream()
			.map(s -> new RoutePointDto(
				s.getStopId(),
				s.getLabel(),
				s.getAddress(),
				s.getLatitude(),
				s.getLongitude(),
				s.getStopOrder(),
				s.getOriginalOrder()
			))
			.toList();

		return new RoutePlanResponse(
			plan.getId(),
			plan.getDeliveryId(),
			plan.getVehicleId(),
			registration,
			origin,
			stopDtos,
			plan.getEstimatedDistanceKm(),
			plan.getCalculationMethod(),
			plan.getDistanceType(),
			plan.getCreatedAt(),
			plan.getUpdatedAt()
		);
	}
}
