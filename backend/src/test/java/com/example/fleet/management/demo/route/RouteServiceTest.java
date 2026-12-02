package com.example.fleet.management.demo.route;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.example.fleet.management.demo.common.exception.BusinessValidationException;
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
import com.example.fleet.management.demo.route.service.HaversineDistanceCalculator;
import com.example.fleet.management.demo.route.service.RouteService;
import com.example.fleet.management.demo.vehicle.model.Vehicle;
import com.example.fleet.management.demo.vehicle.model.VehicleStatus;
import com.example.fleet.management.demo.vehicle.repository.VehicleRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class RouteServiceTest {

	private RoutePlanRepository routePlanRepository;
	private RouteStopRepository routeStopRepository;
	private VehicleRepository vehicleRepository;
	private DeliveryRepository deliveryRepository;
	private RouteService service;

	@BeforeEach
	void setUp() {
		routePlanRepository = mock(RoutePlanRepository.class);
		routeStopRepository = mock(RouteStopRepository.class);
		vehicleRepository = mock(VehicleRepository.class);
		deliveryRepository = mock(DeliveryRepository.class);
		service = new RouteService(
			routePlanRepository,
			routeStopRepository,
			vehicleRepository,
			deliveryRepository,
			new HaversineDistanceCalculator()
		);

		Vehicle v = new Vehicle(
			"TN09AB1234", "TRUCK", "Tata", "Prima",
			new BigDecimal("2000"), new BigDecimal("1000"), VehicleStatus.AVAILABLE
		);
		ReflectionTestUtils.setField(v, "id", 1L);
		when(vehicleRepository.findById(1L)).thenReturn(Optional.of(v));
	}

	@Test
	void optimizeRouteReordersStopsAndPreservesEveryStopOnce() {
		RoutePointDto origin = point("origin", "Depot", 13.0827, 80.2707);
		// Intentionally out of order along southward corridor
		RoutePointDto farStop = point("s1", "Tambaram", 12.9249, 80.1000);
		RoutePointDto nearStop = point("s2", "Guindy", 13.0067, 80.2206);
		RoutePointDto midStop = point("s3", "Chromepet", 12.9516, 80.1462);

		OptimizeRouteResponse response = service.optimizeRoute(new OptimizeRouteRequest(
			1L, null, origin, List.of(farStop, nearStop, midStop)
		));

		assertEquals(3, response.optimizedStopOrder().size());
		Set<String> returnedIds = response.optimizedStopOrder().stream()
			.map(RoutePointDto::stopId)
			.collect(Collectors.toSet());
		assertEquals(Set.of("s1", "s2", "s3"), returnedIds);

		assertEquals("s2", response.optimizedStopOrder().get(0).stopId());
		assertEquals("s3", response.optimizedStopOrder().get(1).stopId());
		assertEquals("s1", response.optimizedStopOrder().get(2).stopId());

		assertEquals(RouteService.METHOD_HEURISTIC, response.calculationMethod());
		assertEquals("STRAIGHT_LINE_HAVERSINE", response.distanceType());
		assertTrue(response.estimatedDistanceKm().compareTo(response.originalEstimatedDistanceKm()) <= 0);
	}

	@Test
	void optimizeRouteWithoutCoordinatesDoesNotFabricateDistance() {
		RoutePointDto origin = new RoutePointDto("origin", "Depot", "Chennai", null, null, null, null);
		RoutePointDto stop1 = new RoutePointDto("s1", "Stop 1", "Guindy", null, null, null, null);
		RoutePointDto stop2 = new RoutePointDto("s2", "Stop 2", "Tambaram", null, null, null, null);

		OptimizeRouteResponse response = service.optimizeRoute(new OptimizeRouteRequest(
			1L, null, origin, List.of(stop1, stop2)
		));

		assertFalse(response.coordinatesAvailable());
		assertNull(response.estimatedDistanceKm());
		assertEquals(RouteService.DISTANCE_UNAVAILABLE, response.distanceType());
		assertEquals(RouteService.METHOD_NO_COORDINATES, response.calculationMethod());
		assertEquals("s1", response.optimizedStopOrder().get(0).stopId());
	}

	@Test
	void optimizeRouteRejectsHalfCoordinates() {
		RoutePointDto origin = point("origin", "Depot", 13.0827, 80.2707);
		RoutePointDto badStop = new RoutePointDto(
			"s1", "Bad", "Addr", new BigDecimal("13.0"), null, null, null
		);

		assertThrows(BusinessValidationException.class, () ->
			service.optimizeRoute(new OptimizeRouteRequest(1L, null, origin, List.of(badStop)))
		);
	}

	@Test
	void saveAndRetrieveRoutePlanPersistsAndComputesDistance() {
		RoutePointDto origin = point("origin", "Depot", 13.0827, 80.2707);
		RoutePointDto stop = point("s1", "Guindy", 13.0067, 80.2206);

		when(routePlanRepository.save(any(RoutePlan.class))).thenAnswer(inv -> {
			RoutePlan p = inv.getArgument(0);
			ReflectionTestUtils.setField(p, "id", 5L);
			return p;
		});
		when(routeStopRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

		RoutePlanResponse saved = service.saveRoutePlan(new SaveRoutePlanRequest(
			1L, null, origin, List.of(stop), RouteService.METHOD_HEURISTIC
		));

		assertEquals(5L, saved.id());
		assertEquals("TN09AB1234", saved.vehicleRegistrationNumber());
		assertEquals("STRAIGHT_LINE_HAVERSINE", saved.distanceType());
		assertTrue(saved.estimatedDistanceKm().compareTo(BigDecimal.ZERO) > 0);

		RoutePlan persisted = new RoutePlan(
			null, 1L, "Depot", "Chennai",
			origin.latitude(), origin.longitude(),
			saved.estimatedDistanceKm(),
			RouteService.METHOD_HEURISTIC,
			"STRAIGHT_LINE_HAVERSINE"
		);
		ReflectionTestUtils.setField(persisted, "id", 5L);
		when(routePlanRepository.findById(5L)).thenReturn(Optional.of(persisted));
		when(routeStopRepository.findByRoutePlanIdOrderByStopOrderAsc(5L)).thenReturn(List.of(
			new RouteStop(5L, "s1", 1, 1, "Guindy", "Addr", stop.latitude(), stop.longitude())
		));

		RoutePlanResponse fetched = service.getRoutePlan(5L);
		assertEquals(1, fetched.stops().size());
		assertEquals("Guindy", fetched.stops().get(0).label());
	}

	private RoutePointDto point(String id, String label, double lat, double lng) {
		return new RoutePointDto(
			id, label, label + " Address",
			BigDecimal.valueOf(lat), BigDecimal.valueOf(lng),
			null, null
		);
	}
}
