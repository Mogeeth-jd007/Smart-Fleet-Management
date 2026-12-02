package com.example.fleet.management.demo.tracking.model;

/**
 * Derived freshness and movement state for a vehicle's latest GPS sample.
 */
public enum TrackingStatus {
	MOVING,
	STOPPED,
	NO_RECENT_UPDATE
}
