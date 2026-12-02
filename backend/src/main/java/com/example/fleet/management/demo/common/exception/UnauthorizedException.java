package com.example.fleet.management.demo.common.exception;

/**
 * Thrown when authentication fails or a valid authenticated session is missing (maps to HTTP 401).
 */
public class UnauthorizedException extends RuntimeException {

	public UnauthorizedException(String message) {
		super(message);
	}
}
