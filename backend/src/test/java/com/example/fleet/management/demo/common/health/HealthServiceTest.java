package com.example.fleet.management.demo.common.health;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;

class HealthServiceTest {

	private static final Clock FIXED_CLOCK =
		Clock.fixed(Instant.parse("2026-12-01T14:00:00Z"), ZoneOffset.UTC);

	@Test
	void returnsUpWhenSelectOneSucceeds() {
		JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
		when(jdbcTemplate.queryForObject("SELECT 1", Integer.class)).thenReturn(1);

		HealthService service = new HealthService(jdbcTemplate, FIXED_CLOCK);
		HealthResponse response = service.checkHealth();

		assertEquals("UP", response.status());
		assertEquals("UP", response.database());
		assertEquals(Instant.parse("2026-12-01T14:00:00Z"), response.timestamp());
	}

	@Test
	void returnsDownWhenDatabaseQueryThrows() {
		JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
		when(jdbcTemplate.queryForObject("SELECT 1", Integer.class))
			.thenThrow(new DataAccessResourceFailureException("Connection refused"));

		HealthService service = new HealthService(jdbcTemplate, FIXED_CLOCK);
		HealthResponse response = service.checkHealth();

		assertEquals("DOWN", response.status());
		assertEquals("DOWN", response.database());
		assertEquals("MySQL connection check failed", response.message());
	}
}
