package com.wilkom.citymanagementapi.municipality.infrastructure.persistence;

import com.wilkom.citymanagementapi.security.SecurityTestSupport;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.wilkom.citymanagementapi.municipality.domain.Municipality;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest
class MunicipalityConcurrencyIntegrationTest {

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

	@Autowired
	MunicipalityRepository municipalityRepository;

	@Autowired
	JdbcTemplate jdbcTemplate;

	@Test
	void onlyOneConcurrentRegistrationOfEquivalentCodesSucceeds() throws Exception {
		String code = "c" + UUID.randomUUID().toString().replace("-", "").substring(0, 5);
		Municipality first = Municipality.create(UUID.randomUUID(), " " + code + " ", "First Name");
		Municipality second = Municipality.create(UUID.randomUUID(), code.toUpperCase(), "Second Name");
		CountDownLatch ready = new CountDownLatch(2);
		CountDownLatch start = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);

		try {
			Future<DataIntegrityViolationException> firstAttempt =
					submitRegistration(executor, ready, start, first);
			Future<DataIntegrityViolationException> secondAttempt =
					submitRegistration(executor, ready, start, second);

			assertTrue(ready.await(10, TimeUnit.SECONDS));
			start.countDown();

			DataIntegrityViolationException firstFailure = firstAttempt.get(10, TimeUnit.SECONDS);
			DataIntegrityViolationException secondFailure = secondAttempt.get(10, TimeUnit.SECONDS);
			int successfulAttempts = (firstFailure == null ? 1 : 0) + (secondFailure == null ? 1 : 0);
			DataIntegrityViolationException duplicate = firstFailure == null ? secondFailure : firstFailure;

			assertEquals(1, successfulAttempts);
			assertNotNull(duplicate);
			ConstraintViolationException constraintViolation =
					findCause(duplicate, ConstraintViolationException.class);
			assertEquals("23505", constraintViolation.getSQLState());
			assertEquals("municipality_code_unique", constraintViolation.getConstraintName());
			assertEquals(1, jdbcTemplate.queryForObject(
					"select count(*) from municipality where code = ?",
					Integer.class, first.code()));
		} finally {
			executor.shutdownNow();
		}
	}

	private Future<DataIntegrityViolationException> submitRegistration(
			ExecutorService executor, CountDownLatch ready, CountDownLatch start, Municipality municipality) {
		return executor.submit(() -> {
			ready.countDown();
			if (!start.await(10, TimeUnit.SECONDS)) {
				throw new IllegalStateException("Concurrent registration did not start");
			}
			try {
				municipalityRepository.saveAndFlush(
						new MunicipalityEntity(municipality.id(), municipality.code(), municipality.name()));
				return null;
			} catch (DataIntegrityViolationException exception) {
				return exception;
			}
		});
	}

	private <T extends Throwable> T findCause(Throwable exception, Class<T> causeType) {
		Throwable current = exception;
		while (current != null) {
			if (causeType.isInstance(current)) {
				return causeType.cast(current);
			}
			current = current.getCause();
		}
		throw new AssertionError("Expected cause of type " + causeType.getName(), exception);
	}
}
