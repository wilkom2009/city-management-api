package com.wilkom.citymanagementapi.support;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.postgresql.PostgreSQLContainer;

public final class PostgresTestSupport {

	private PostgresTestSupport() {
	}

	public static PostgreSQLContainer newPostgresContainer() {
		return new PostgreSQLContainer("postgres:16-alpine");
	}

	public static void configureDataSource(
			DynamicPropertyRegistry registry,
			PostgreSQLContainer postgres) {
		registry.add("spring.datasource.url", postgres::getJdbcUrl);
		registry.add("spring.datasource.username", postgres::getUsername);
		registry.add("spring.datasource.password", postgres::getPassword);
	}
}
