package com.example.fleet.management.demo.common.validation;

import com.example.fleet.management.demo.common.exception.BusinessValidationException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.Map;

/**
 * Shared parser for date/timestamp query parameters (accepts YYYY-MM-DD or ISO-8601 UTC Instants).
 */
public final class DateFilterParser {

	private DateFilterParser() {
	}

	public static Instant parseStartInclusive(String value, String fieldName) {
		if (value == null || value.isBlank()) {
			return null;
		}
		String trimmed = value.trim();
		try {
			if (trimmed.length() == 10) {
				return LocalDate.parse(trimmed).atStartOfDay(ZoneOffset.UTC).toInstant();
			}
			return Instant.parse(trimmed);
		} catch (DateTimeParseException ex) {
			throw new BusinessValidationException(
				"Invalid date filter",
				Map.of(fieldName, "Expected YYYY-MM-DD or ISO-8601 UTC timestamp")
			);
		}
	}

	public static Instant parseEndInclusive(String value, String fieldName) {
		if (value == null || value.isBlank()) {
			return null;
		}
		String trimmed = value.trim();
		try {
			if (trimmed.length() == 10) {
				return LocalDate.parse(trimmed).plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().minusNanos(1);
			}
			return Instant.parse(trimmed);
		} catch (DateTimeParseException ex) {
			throw new BusinessValidationException(
				"Invalid date filter",
				Map.of(fieldName, "Expected YYYY-MM-DD or ISO-8601 UTC timestamp")
			);
		}
	}
}
