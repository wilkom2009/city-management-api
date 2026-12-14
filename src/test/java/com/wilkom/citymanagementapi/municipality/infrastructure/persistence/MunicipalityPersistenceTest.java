package com.wilkom.citymanagementapi.municipality.infrastructure.persistence;

import java.util.UUID;
import java.util.Locale;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import org.hibernate.JDBCException;
import org.hibernate.exception.ConstraintViolationException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.wilkom.citymanagementapi.support.PostgresTestSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Testcontainers
@Transactional
class MunicipalityPersistenceTest {

	@Container
	static final PostgreSQLContainer postgres = PostgresTestSupport.newPostgresContainer();

	@Autowired
	private EntityManager entityManager;

	@DynamicPropertySource
	static void configureDataSource(DynamicPropertyRegistry registry) {
		PostgresTestSupport.configureDataSource(registry, postgres);
	}

	@Test
	void storesNormalizedUuidCodeAndName() {
		MunicipalityEntity municipality = new MunicipalityEntity(UUID.randomUUID(), "AB12CD", "São José");

		entityManager.persist(municipality);
		entityManager.flush();
		entityManager.clear();

		MunicipalityEntity stored = entityManager.find(MunicipalityEntity.class, municipality.getId());

		assertEquals("AB12CD", stored.getCode());
		assertEquals("São José", stored.getName());
	}

	@Test
	void storesNameAtMaximumLength() {
		MunicipalityEntity municipality = new MunicipalityEntity(UUID.randomUUID(), "MAX150", "A".repeat(150));

		entityManager.persist(municipality);
		entityManager.flush();

		assertEquals(150, entityManager.find(MunicipalityEntity.class, municipality.getId()).getName().length());
	}

	@Test
	void rejectsNameOverMaximumLength() {
		MunicipalityEntity municipality = new MunicipalityEntity(UUID.randomUUID(), "MAX151", "A".repeat(151));

		entityManager.persist(municipality);

		PersistenceException exception = assertThrows(PersistenceException.class, entityManager::flush);
		assertEquals("22001", jdbcException(exception).getSQLState());
	}

	@ParameterizedTest
	@ValueSource(ints = {6, 7, 8, 9, 10})
	void rejectsDuplicateNormalizedCodeAtEveryValidLength(int length) {
		String code = "a".repeat(length).toUpperCase(Locale.ROOT);
		entityManager.persist(new MunicipalityEntity(UUID.randomUUID(), code, "First municipality"));
		entityManager.flush();

		entityManager.persist(new MunicipalityEntity(UUID.randomUUID(), code, "Second municipality"));

		PersistenceException exception = assertThrows(PersistenceException.class, entityManager::flush);
		ConstraintViolationException constraintViolation = constraintViolation(exception);
		assertEquals("23505", constraintViolation.getSQLState());
		assertEquals("uk_municipalities_code", constraintViolation.getConstraintName());
	}

	@Test
	void rejectsInvalidCodeFormatAtDatabaseBoundary() {
		entityManager.persist(new MunicipalityEntity(UUID.randomUUID(), "ABC12!", "Invalid format"));

		PersistenceException exception = assertThrows(PersistenceException.class, entityManager::flush);
		ConstraintViolationException constraintViolation = constraintViolation(exception);
		assertEquals("23514", constraintViolation.getSQLState());
		assertEquals("ck_municipalities_code_format", constraintViolation.getConstraintName());
	}

	@Test
	void rejectsLowercaseCodeAtDatabaseBoundary() {
		entityManager.persist(new MunicipalityEntity(UUID.randomUUID(), "abc123", "Lowercase code"));

		PersistenceException exception = assertThrows(PersistenceException.class, entityManager::flush);
		ConstraintViolationException constraintViolation = constraintViolation(exception);
		assertEquals("23514", constraintViolation.getSQLState());
		assertEquals("ck_municipalities_code_format", constraintViolation.getConstraintName());
	}

	@Test
	void rejectsNonAsciiCodeAtDatabaseBoundary() {
		entityManager.persist(new MunicipalityEntity(UUID.randomUUID(), "ÁBC123", "Non-ASCII code"));

		PersistenceException exception = assertThrows(PersistenceException.class, entityManager::flush);
		ConstraintViolationException constraintViolation = constraintViolation(exception);
		assertEquals("23514", constraintViolation.getSQLState());
		assertEquals("ck_municipalities_code_format", constraintViolation.getConstraintName());
	}

	@Test
	void rejectsShortCodeAtDatabaseBoundary() {
		entityManager.persist(new MunicipalityEntity(UUID.randomUUID(), "ABC12", "Short code"));

		PersistenceException exception = assertThrows(PersistenceException.class, entityManager::flush);
		ConstraintViolationException constraintViolation = constraintViolation(exception);
		assertEquals("23514", constraintViolation.getSQLState());
		assertEquals("ck_municipalities_code_format", constraintViolation.getConstraintName());
	}

	@Test
	void rejectsOverMaximumLengthCodeAtDatabaseBoundary() {
		entityManager.persist(new MunicipalityEntity(UUID.randomUUID(), "ABC12345678", "Long code"));

		PersistenceException exception = assertThrows(PersistenceException.class, entityManager::flush);
		assertEquals("22001", jdbcException(exception).getSQLState());
	}

	@Test
	void storesEveryAcceptedCodeLengthAtDatabaseBoundary() {
		for (int length = 6; length <= 10; length++) {
			MunicipalityEntity municipality = new MunicipalityEntity(
					UUID.randomUUID(), "A".repeat(length), "Valid municipality " + length);
			entityManager.persist(municipality);
		}

		entityManager.flush();
		assertEquals(5L, entityManager.createQuery(
						"select count(m) from MunicipalityEntity m")
				.getSingleResult());
	}

	private ConstraintViolationException constraintViolation(PersistenceException exception) {
		Throwable cause = exception;
		while (cause != null) {
			if (cause instanceof ConstraintViolationException constraintViolation) {
				return constraintViolation;
			}
			cause = cause.getCause();
		}
		throw new AssertionError("Expected Hibernate constraint violation in persistence exception", exception);
	}

	private JDBCException jdbcException(PersistenceException exception) {
		Throwable cause = exception;
		while (cause != null) {
			if (cause instanceof JDBCException jdbcException) {
				return jdbcException;
			}
			cause = cause.getCause();
		}
		throw new AssertionError("Expected Hibernate JDBC exception in persistence exception", exception);
	}
}
