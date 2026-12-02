package com.example.fleet.management.demo.common.health;

import java.time.Instant;

/**
 * Health check response payload for M0 connectivity verification.
 */
public record HealthResponse(
	String status,
	String service,
	String database,
	Instant timestamp,
	String message
) {
}
