package com.example.fleet.management.demo.maintenance.model;

/**
 * Rule-based service reminder due states derived from odometer interval thresholds.
 */
public enum ServiceDueStatus {
	NOT_DUE,
	DUE_SOON,
	OVERDUE,
	NO_SERVICE_RECORD
}
