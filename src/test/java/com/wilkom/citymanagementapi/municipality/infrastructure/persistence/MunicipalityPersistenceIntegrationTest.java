package com.wilkom.citymanagementapi.municipality.infrastructure.persistence;

import com.wilkom.citymanagementapi.municipality.domain.MunicipalityEtag;
import com.wilkom.citymanagementapi.security.SecurityTestSupport;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;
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

	@Autowired
	EntityManager entityManager;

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
		assertEquals(0L, persisted.getVersion());
	}

	@Test
	void flywayAddsAnInitializedNonNullVersionColumn() {
		UUID id = UUID.randomUUID();
		jdbcTemplate.update(
				"insert into municipality (id, code, name) values (?, ?, ?)",
				id, uniqueCode(), "Sainte-Marie");

		Long version = jdbcTemplate.queryForObject(
				"select version from municipality where id = ?", Long.class, id);
		Boolean nullable = jdbcTemplate.queryForObject("""
				select is_nullable = 'YES'
				from information_schema.columns
				where table_schema = 'public'
				  and table_name = 'municipality'
				  and column_name = 'version'
				""", Boolean.class);

		assertEquals(0L, version);
		assertEquals(Boolean.FALSE, nullable);
	}

	@Test
	@Transactional
	void incrementsJpaVersionAndChangesEtagForEveryRepresentationRevision() {
		UUID id = UUID.randomUUID();
		MunicipalityEntity municipality =
				new MunicipalityEntity(id, uniqueCode(), "Original Name");
		municipalityRepository.saveAndFlush(municipality);
		entityManager.clear();

		MunicipalityEntity persisted = reload(id, "Original Name", 0L);
		String originalEtag = etag(persisted);

		persisted = modifyName(id, "First Revision", 1L);
		String firstEtag = etag(persisted);
		assertNotEquals(originalEtag, firstEtag);

		persisted = modifyName(id, "Second Revision", 2L);
		String secondEtag = etag(persisted);
		assertNotEquals(firstEtag, secondEtag);

		persisted = modifyName(id, "Original Name", 3L);
		String restoredNameEtag = etag(persisted);
		assertNotEquals(secondEtag, restoredNameEtag);
		assertNotEquals(originalEtag, restoredNameEtag);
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

	private MunicipalityEntity modifyName(UUID id, String name, long expectedVersion) {
		MunicipalityEntity managed = municipalityRepository.findById(id).orElseThrow();
		ReflectionTestUtils.setField(managed, "name", name);
		entityManager.flush();
		entityManager.clear();
		return reload(id, name, expectedVersion);
	}

	private MunicipalityEntity reload(UUID id, String expectedName, long expectedVersion) {
		MunicipalityEntity persisted = municipalityRepository.findById(id).orElseThrow();
		assertEquals(expectedName, persisted.getName());
		assertEquals(expectedVersion, persisted.getVersion());
		return persisted;
	}

	private String etag(MunicipalityEntity municipality) {
		return new MunicipalityEtag(
				municipality.getId(), municipality.getVersion()).value();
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
