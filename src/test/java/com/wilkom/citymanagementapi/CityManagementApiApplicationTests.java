package com.wilkom.citymanagementapi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.wilkom.citymanagementapi.audit.application.listener.MunicipalityDeletionAuditListenerRegistrationVerifier;
import com.wilkom.citymanagementapi.security.SecurityTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest
class CityManagementApiApplicationTests {

	@Container
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

	@DynamicPropertySource
	static void databaseProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", postgres::getJdbcUrl);
		registry.add("spring.datasource.username", postgres::getUsername);
		registry.add("spring.datasource.password", postgres::getPassword);
		registry.add("spring.flyway.enabled", () -> true);
		SecurityTestSupport.registerJwtProperties(registry);
	}

	@Test
	void contextLoads() {
	}

	@Test
	void contextFailsWhenTheMandatoryAuditListenerIsMissing() {
		new ApplicationContextRunner()
				.withUserConfiguration(
						MunicipalityDeletionAuditListenerRegistrationVerifier.class)
				.run(context -> {
					Throwable failure = context.getStartupFailure();
					assertNotNull(failure);
					Throwable rootCause = rootCause(failure);
					assertInstanceOf(IllegalStateException.class, rootCause);
					assertEquals(
							"Mandatory municipality deletion audit listener is not registered",
							rootCause.getMessage());
				});
	}

	private Throwable rootCause(Throwable failure) {
		Throwable current = failure;
		while (current.getCause() != null) {
			current = current.getCause();
		}
		return current;
	}

}
