package com.example.fleet.management.demo.config;

import jakarta.annotation.PostConstruct;
import java.time.Clock;
import java.util.TimeZone;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures application-wide UTC time handling as required by the MVP architecture.
 */
@Configuration
public class TimeConfig {

	@PostConstruct
	public void setUtcTimeZone() {
		TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
	}

	@Bean
	public Clock utcClock() {
		return Clock.systemUTC();
	}
}
