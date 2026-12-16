package com.wilkom.citymanagementapi.municipality.infrastructure.persistence;

import com.wilkom.citymanagementapi.security.SecurityTestSupport;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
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
class MunicipalityPersistenceIntegrationTest {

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
	JdbcTemplate jdbcTemplate;

	@Autowired
	MunicipalityRepository municipalityRepository;

	@Test
	void persistsUuidNormalizedCodeAndNameAndRejectsDuplicateCode() {
		UUID id = UUID.randomUUID();
		municipalityRepository.saveAndFlush(
				new MunicipalityEntity(id, "AB1234", "Sainte-Marie"));

		assertEquals(id, jdbcTemplate.queryForObject(
				"select id from municipality where code = ?",
				UUID.class, "AB1234"));

		DataIntegrityViolationException exception = assertThrows(DataIntegrityViolationException.class,
				() -> municipalityRepository.saveAndFlush(
						new MunicipalityEntity(UUID.randomUUID(), "AB1234", "Other Name")));

		assertEquals("municipality_code_unique",
				findCause(exception, ConstraintViolationException.class).getConstraintName());
	}

	@Test
	void jpaPersistsAndReloadsTheMunicipalityFields() {
		UUID id = UUID.randomUUID();
		MunicipalityEntity entity = new MunicipalityEntity(id, "ZXCV12", "Sainte-Marie");

		municipalityRepository.saveAndFlush(entity);

		MunicipalityEntity persisted = municipalityRepository.findById(id).orElseThrow();
		assertEquals(id, persisted.getId());
		assertEquals("ZXCV12", persisted.getCode());
		assertEquals("Sainte-Marie", persisted.getName());
	}

	@Test
	void allowsDifferentMunicipalitiesToShareTheSameName() {
		UUID firstId = UUID.randomUUID();
		UUID secondId = UUID.randomUUID();
		municipalityRepository.saveAndFlush(
				new MunicipalityEntity(firstId, uniqueCode(), "Shared Name"));
		municipalityRepository.saveAndFlush(
				new MunicipalityEntity(secondId, uniqueCode(), "Shared Name"));

		assertTrue(municipalityRepository.findById(firstId).isPresent());
		assertTrue(municipalityRepository.findById(secondId).isPresent());
	}

	@Test
	void rejectsInvalidCodeAndNameDatabaseConstraints() {
		assertThrows(DataIntegrityViolationException.class,
				() -> jdbcTemplate.update(
						"insert into municipality (id, code, name) values (?, ?, ?)",
						UUID.randomUUID(), "abc123", "Valid Name"));
		assertThrows(DataIntegrityViolationException.class,
				() -> jdbcTemplate.update(
						"insert into municipality (id, code, name) values (?, ?, ?)",
						UUID.randomUUID(), uniqueCode(), " "));
		assertThrows(DataIntegrityViolationException.class,
				() -> jdbcTemplate.update(
						"insert into municipality (id, code, name) values (?, ?, ?)",
						UUID.randomUUID(), uniqueCode(), "x".repeat(151)));
	}

	@Test
	void rejectsDuplicateIdentifiersAtTheDatabase() {
		UUID id = UUID.randomUUID();
		jdbcTemplate.update(
				"insert into municipality (id, code, name) values (?, ?, ?)",
				id, uniqueCode(), "First Name");

		assertThrows(DataIntegrityViolationException.class,
				() -> jdbcTemplate.update(
						"insert into municipality (id, code, name) values (?, ?, ?)",
						id, uniqueCode(), "Second Name"));
	}

	private String uniqueCode() {
		return UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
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
