package com.example.fleet.management.demo.common.response;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Standard API error payload shared across all REST endpoints.
 */
public record ApiErrorResponse(
	Instant timestamp,
	int status,
	String code,
	String message,
	Map<String, String> fieldErrors
) {
	public ApiErrorResponse {
		fieldErrors = fieldErrors == null
			? Collections.emptyMap()
			: Collections.unmodifiableMap(new LinkedHashMap<>(fieldErrors));
	}

	public static ApiErrorResponse of(Instant timestamp, int status, String code, String message) {
		return new ApiErrorResponse(timestamp, status, code, message, Collections.emptyMap());
	}
}
