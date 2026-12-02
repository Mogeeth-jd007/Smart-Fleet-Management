package com.example.fleet.management.demo.common.health;

import java.time.Clock;
import java.time.Instant;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Verifies backend and MySQL database readiness for M0 foundation checks.
 */
@Service
public class HealthService {

	private static final String SERVICE_NAME = "smart-fleet-backend";

	private final JdbcTemplate jdbcTemplate;
	private final Clock clock;

	public HealthService(JdbcTemplate jdbcTemplate, Clock clock) {
		this.jdbcTemplate = jdbcTemplate;
		this.clock = clock;
	}

	public HealthResponse checkHealth() {
		Instant now = Instant.now(clock);
		try {
			Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
			if (result != null && result == 1) {
				return new HealthResponse(
					"UP",
					SERVICE_NAME,
					"UP",
					now,
					"Backend and MySQL connection are healthy"
				);
			}
		} catch (DataAccessException ex) {
			return new HealthResponse(
				"DOWN",
				SERVICE_NAME,
				"DOWN",
				now,
				"MySQL connection check failed"
			);
		}
		return new HealthResponse(
			"DOWN",
			SERVICE_NAME,
			"DOWN",
			now,
			"Unexpected database check response"
		);
	}
}
