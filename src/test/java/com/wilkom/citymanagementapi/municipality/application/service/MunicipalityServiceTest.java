package com.wilkom.citymanagementapi.municipality.application.service;

import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.wilkom.citymanagementapi.municipality.application.command.CreateMunicipalityCommand;
import com.wilkom.citymanagementapi.municipality.application.exception.DuplicateMunicipalityCodeException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityNotFoundException;
import com.wilkom.citymanagementapi.municipality.application.result.MunicipalityResult;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityRepository;
import com.wilkom.citymanagementapi.support.PostgresTestSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Testcontainers
class MunicipalityServiceTest {

	@Container
	static final PostgreSQLContainer postgres = PostgresTestSupport.newPostgresContainer();

	@Autowired
	private MunicipalityService municipalityService;

	@Autowired
	private MunicipalityRepository municipalityRepository;

	@DynamicPropertySource
	static void configureDataSource(DynamicPropertyRegistry registry) {
		PostgresTestSupport.configureDataSource(registry, postgres);
	}

	@BeforeEach
	void cleanDatabase() {
		municipalityRepository.deleteAll();
	}

	@Test
	void createsMunicipalityWithGeneratedImmutableUuidAndNormalizedState() {
		MunicipalityResult result = municipalityService.create(
				new CreateMunicipalityCommand(" ab12cd ", "  São José  "));

		assertTrue(result.id() != null);
		assertEquals("AB12CD", result.code());
		assertEquals("São José", result.name());
		assertEquals(result, municipalityService.retrieve(result.id()));
	}

	@ParameterizedTest
	@ValueSource(ints = {6, 7, 8, 9, 10})
	void rejectsDuplicateNormalizedCodeAtEveryValidLength(int length) {
		String lowercaseCode = "a".repeat(length);
		String normalizedCode = lowercaseCode.toUpperCase(Locale.ROOT);
		municipalityService.create(new CreateMunicipalityCommand(" " + lowercaseCode + " ", "First municipality"));

		assertThrows(DuplicateMunicipalityCodeException.class,
				() -> municipalityService.create(new CreateMunicipalityCommand(
						" " + normalizedCode + " ", "Second municipality")));
	}

	@Test
	void retrievesExistingMunicipalityAndRejectsUnknownUuid() {
		MunicipalityResult created = municipalityService.create(
				new CreateMunicipalityCommand("GET123", "Retrievable municipality"));

		assertEquals(created, municipalityService.retrieve(created.id()));
		assertThrows(MunicipalityNotFoundException.class,
				() -> municipalityService.retrieve(UUID.randomUUID()));
	}

	@ParameterizedTest
	@ValueSource(ints = {6, 7, 8, 9, 10})
	void concurrentDuplicateCreationLeavesOnePersistedMunicipalityAtEveryValidLength(int length) throws Exception {
		String lowercaseCode = "a".repeat(length);
		ExecutorService executor = Executors.newFixedThreadPool(6);
		CountDownLatch ready = new CountDownLatch(6);
		CountDownLatch start = new CountDownLatch(1);
		List<Callable<Boolean>> attempts = new ArrayList<>();

		for (int index = 0; index < 6; index++) {
			attempts.add(() -> {
				ready.countDown();
				if (!start.await(5, TimeUnit.SECONDS)) {
					throw new IllegalStateException("Timed out waiting to start concurrent municipality creation");
				}
				try {
					municipalityService.create(
							new CreateMunicipalityCommand(" " + lowercaseCode + " ", "Concurrent municipality"));
					return true;
				} catch (DuplicateMunicipalityCodeException exception) {
					return false;
				}
			});
		}

		try {
			List<Future<Boolean>> futures = new ArrayList<>();
			for (Callable<Boolean> attempt : attempts) {
				futures.add(executor.submit(attempt));
			}
			assertTrue(ready.await(5, TimeUnit.SECONDS), "Concurrent attempts did not become ready");
			start.countDown();

			int successes = 0;
			for (Future<Boolean> future : futures) {
				if (future.get(10, TimeUnit.SECONDS)) {
					successes++;
				}
			}
			assertEquals(1, successes);
			assertEquals(1, municipalityRepository.count());
		} finally {
			start.countDown();
			executor.shutdownNow();
			assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS), "Executor did not terminate");
		}
	}
}
