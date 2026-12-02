package com.example.fleet.management.demo.common.exception;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Thrown when a domain validation rule fails (maps to HTTP 400).
 */
public class BusinessValidationException extends RuntimeException {

	private final Map<String, String> fieldErrors;

	public BusinessValidationException(String message) {
		this(message, Collections.emptyMap());
	}

	public BusinessValidationException(String message, Map<String, String> fieldErrors) {
		super(message);
		this.fieldErrors = fieldErrors == null
			? Collections.emptyMap()
			: Collections.unmodifiableMap(new LinkedHashMap<>(fieldErrors));
	}

	public Map<String, String> getFieldErrors() {
		return fieldErrors;
	}
}
