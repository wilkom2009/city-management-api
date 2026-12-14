package com.wilkom.citymanagementapi;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.wilkom.citymanagementapi.support.PostgresTestSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Testcontainers
class CityManagementApiApplicationTests {

	@Container
	static final PostgreSQLContainer postgres = PostgresTestSupport.newPostgresContainer();

	@Autowired
	private DataSource dataSource;

	@DynamicPropertySource
	static void configureDataSource(DynamicPropertyRegistry registry) {
		PostgresTestSupport.configureDataSource(registry, postgres);
	}

	@Test
	void contextLoadsWithPostgresql() throws Exception {
		try (var connection = dataSource.getConnection()) {
			assertEquals("PostgreSQL", connection.getMetaData().getDatabaseProductName());
		}
	}
}
