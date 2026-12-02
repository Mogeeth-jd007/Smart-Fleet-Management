package com.example.fleet.management.demo;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.example.fleet.management.demo.dashboard.dto.DashboardSummaryResponse;
import com.example.fleet.management.demo.dashboard.service.DashboardService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "RUN_DB_TESTS", matches = "true")
class DemoApplicationTests {

	@Autowired
	private DashboardService dashboardService;

	@Test
	void contextLoadsAndDashboardAggregateQueriesExecuteAgainstMysql() {
		DashboardSummaryResponse summary = dashboardService.getSummary(null, null);
		assertNotNull(summary);
		assertNotNull(summary.vehicles());
		assertNotNull(summary.deliveries());
		assertNotNull(summary.fuel());
		assertNotNull(summary.maintenance());
	}

}
