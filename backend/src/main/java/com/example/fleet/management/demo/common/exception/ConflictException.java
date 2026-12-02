package com.example.fleet.management.demo.common.exception;

/**
 * Thrown when an operation conflicts with current state or uniqueness constraints (maps to HTTP 409).
 */
public class ConflictException extends RuntimeException {

	public ConflictException(String message) {
		super(message);
	}
}
