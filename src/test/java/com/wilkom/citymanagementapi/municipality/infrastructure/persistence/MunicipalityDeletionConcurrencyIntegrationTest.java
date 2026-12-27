package com.wilkom.citymanagementapi.municipality.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.wilkom.citymanagementapi.municipality.application.command.MunicipalityDeletionCommand;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityNotFoundException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityVersionMismatchException;
import com.wilkom.citymanagementapi.municipality.application.service.MunicipalityDeletionDependencyOutcome;
import com.wilkom.citymanagementapi.municipality.application.service.MunicipalityDeletionDependencyVerifier;
import com.wilkom.citymanagementapi.municipality.application.service.MunicipalityDeletionService;
import com.wilkom.citymanagementapi.municipality.domain.MunicipalityEtag;
import com.wilkom.citymanagementapi.security.SecurityTestSupport;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Disabled("Execution requires T039 and the complete audit integration from T048-T054")
@Testcontainers
@SpringBootTest
@ActiveProfiles("test")
class MunicipalityDeletionConcurrencyIntegrationTest {

	@Container
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

	@Autowired
	MunicipalityRepository municipalityRepository;

	@Autowired
	MunicipalityDeletionService deletionService;

	@Autowired
	JdbcTemplate jdbcTemplate;

	@MockitoBean
	MunicipalityDeletionDependencyVerifier verifier;

	@DynamicPropertySource
	static void databaseProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", postgres::getJdbcUrl);
		registry.add("spring.datasource.username", postgres::getUsername);
		registry.add("spring.datasource.password", postgres::getPassword);
		registry.add("spring.flyway.enabled", () -> true);
		SecurityTestSupport.registerJwtProperties(registry);
	}

	@Test
	void twoConcurrentDeletesCommitOnlyOneAuditRow() throws Exception {
		String code = uniqueCode();
		MunicipalityEntity municipality = persist(code);
		String etag = etag(municipality);
		CountDownLatch bothVerified = new CountDownLatch(2);
		CountDownLatch proceed = new CountDownLatch(1);
		blockVerifierAtBarrier(code, bothVerified, proceed);
		ExecutorService executor = Executors.newFixedThreadPool(2);

		try {
			Future<RuntimeException> first = deleteAsync(executor, code, etag);
			Future<RuntimeException> second = deleteAsync(executor, code, etag);
			assertTrue(bothVerified.await(10, TimeUnit.SECONDS));
			proceed.countDown();

			RuntimeException firstFailure = first.get(10, TimeUnit.SECONDS);
			RuntimeException secondFailure = second.get(10, TimeUnit.SECONDS);

			assertEquals(1, (firstFailure == null ? 1 : 0) + (secondFailure == null ? 1 : 0));
			RuntimeException losingFailure = firstFailure == null ? secondFailure : firstFailure;
			assertTrue(losingFailure instanceof MunicipalityNotFoundException
					|| losingFailure instanceof MunicipalityVersionMismatchException);
			assertEquals(1, auditCount(municipality.getId()));
			assertTrue(municipalityRepository.findByCode(code).isEmpty());
			verify(verifier, times(2)).verify(code);
		} finally {
			proceed.countDown();
			executor.shutdownNow();
		}
	}

	@Test
	void concurrentVersionChangeCauses412WithoutRetryOrAudit() throws Exception {
		String code = uniqueCode();
		MunicipalityEntity municipality = persist(code);
		String etag = etag(municipality);
		CountDownLatch verificationStarted = new CountDownLatch(1);
		CountDownLatch proceed = new CountDownLatch(1);
		blockVerifierAtBarrier(code, verificationStarted, proceed);
		ExecutorService executor = Executors.newSingleThreadExecutor();

		try {
			Future<RuntimeException> deletion =
					deleteAsync(executor, code, etag);
			assertTrue(verificationStarted.await(10, TimeUnit.SECONDS));

			jdbcTemplate.update(
					"update municipality set name = ?, version = version + 1 where code = ?",
					"Updated Name", code);
			proceed.countDown();

			assertInstanceOf(MunicipalityVersionMismatchException.class,
					deletion.get(10, TimeUnit.SECONDS));
			assertEquals(1, municipalityRepository.findByCode(code).orElseThrow().getVersion());
			assertEquals(0, auditCount(municipality.getId()));
			verify(verifier, times(1)).verify(code);
		} finally {
			proceed.countDown();
			executor.shutdownNow();
		}
	}

	@Test
	void reusedCodeDoesNotAcceptThePreviousMunicipalityEtag() {
		String code = uniqueCode();
		MunicipalityEntity original = persist(code);
		String previousEtag = etag(original);
		when(verifier.verify(code)).thenReturn(MunicipalityDeletionDependencyOutcome.UNREFERENCED);

		deletionService.delete(command(code, previousEtag));
		MunicipalityEntity replacement = municipalityRepository.saveAndFlush(
				new MunicipalityEntity(UUID.randomUUID(), code, "Replacement Municipality"));

		assertThrows(MunicipalityVersionMismatchException.class,
				() -> deletionService.delete(command(code, previousEtag)));

		assertEquals(replacement.getId(),
				municipalityRepository.findByCode(code).orElseThrow().getId());
		assertEquals(1, auditCount(original.getId()));
		verify(verifier, times(2)).verify(code);
	}

	@Test
	void deletionClassifiesCommittedConcurrentDeleteAs404AfterRollback() throws Exception {
		String code = uniqueCode();
		MunicipalityEntity municipality = persist(code);
		String etag = etag(municipality);
		CountDownLatch bothVerified = new CountDownLatch(2);
		CountDownLatch proceed = new CountDownLatch(1);
		blockVerifierAtBarrier(code, bothVerified, proceed);
		ExecutorService executor = Executors.newFixedThreadPool(2);

		try {
			Future<RuntimeException> first = deleteAsync(executor, code, etag);
			Future<RuntimeException> second = deleteAsync(executor, code, etag);
			assertTrue(bothVerified.await(10, TimeUnit.SECONDS));
			proceed.countDown();

			RuntimeException firstFailure = first.get(10, TimeUnit.SECONDS);
			RuntimeException secondFailure = second.get(10, TimeUnit.SECONDS);
			RuntimeException losingFailure = firstFailure == null ? secondFailure : firstFailure;

			assertNotNull(losingFailure);
			assertInstanceOf(MunicipalityNotFoundException.class, losingFailure);
			assertEquals(1, auditCount(municipality.getId()));
		} finally {
			proceed.countDown();
			executor.shutdownNow();
		}
	}

	private void blockVerifierAtBarrier(
			String code, CountDownLatch arrived, CountDownLatch proceed) {
		doAnswer(invocation -> {
			arrived.countDown();
			if (!proceed.await(10, TimeUnit.SECONDS)) {
				throw new IllegalStateException("Concurrent deletion was not released");
			}
			return MunicipalityDeletionDependencyOutcome.UNREFERENCED;
		}).when(verifier).verify(code);
	}

	private Future<RuntimeException> deleteAsync(
			ExecutorService executor, String code, String etag) {
		return executor.submit(() -> {
			try {
				deletionService.delete(command(code, etag));
				return null;
			} catch (RuntimeException exception) {
				return exception;
			}
		});
	}

	private MunicipalityEntity persist(String code) {
		return municipalityRepository.saveAndFlush(
				new MunicipalityEntity(UUID.randomUUID(), code, "Municipality Name"));
	}

	private MunicipalityDeletionCommand command(String code, String etag) {
		return new MunicipalityDeletionCommand(
				code, "REGISTERED_BY_MISTAKE", etag,
				"https://issuer.example.test", "admin-123");
	}

	private String etag(MunicipalityEntity municipality) {
		return new MunicipalityEtag(municipality.getId(), municipality.getVersion()).value();
	}

	private int auditCount(UUID municipalityId) {
		return jdbcTemplate.queryForObject(
				"select count(*) from municipality_deletion_audit where municipality_id = ?",
				Integer.class, municipalityId);
	}

	private String uniqueCode() {
		return "M" + UUID.randomUUID().toString().replace("-", "")
				.substring(0, 7).toUpperCase();
	}
}
