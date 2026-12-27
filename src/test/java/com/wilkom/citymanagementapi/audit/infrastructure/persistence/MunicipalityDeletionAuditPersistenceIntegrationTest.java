package com.wilkom.citymanagementapi.audit.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.wilkom.citymanagementapi.audit.domain.MunicipalityDeletionAudit;
import com.wilkom.citymanagementapi.security.SecurityTestSupport;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest
class MunicipalityDeletionAuditPersistenceIntegrationTest {

	private static final Instant DELETED_AT = Instant.parse("2026-12-27T12:30:00Z");

	@Container
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

	@Autowired
	MunicipalityDeletionAuditRepository auditRepository;

	@Autowired
	JdbcTemplate jdbcTemplate;

	@DynamicPropertySource
	static void databaseProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", postgres::getJdbcUrl);
		registry.add("spring.datasource.username", postgres::getUsername);
		registry.add("spring.datasource.password", postgres::getPassword);
		registry.add("spring.flyway.enabled", () -> true);
		SecurityTestSupport.registerJwtProperties(registry);
	}

	@Test
	void persistsTheCompleteSnapshotAndUtcTimestamp() {
		UUID auditId = UUID.randomUUID();
		UUID municipalityId = UUID.randomUUID();
		MunicipalityDeletionAudit audit = audit(
				auditId, municipalityId, "AB1234", "Sainte-Marie");

		auditRepository.saveAndFlush(new MunicipalityDeletionAuditEntity(audit));

		var persisted = jdbcTemplate.queryForMap(
				"""
				select id, municipality_id, municipality_code, municipality_name,
				       administrator_issuer, administrator_subject, deletion_reason,
				       deleted_at
				from municipality_deletion_audit
				where id = ?
				""",
				auditId);
		assertEquals(auditId, persisted.get("id"));
		assertEquals(municipalityId, persisted.get("municipality_id"));
		assertEquals("AB1234", persisted.get("municipality_code"));
		assertEquals("Sainte-Marie", persisted.get("municipality_name"));
		assertEquals("https://issuer.example.test", persisted.get("administrator_issuer"));
		assertEquals("administrator-123", persisted.get("administrator_subject"));
		assertEquals("REGISTERED_BY_MISTAKE", persisted.get("deletion_reason"));
		assertEquals(DELETED_AT, ((Timestamp) persisted.get("deleted_at")).toInstant());
	}

	@Test
	void hasNoMunicipalityForeignKeyAndSurvivesPhysicalDeletion() {
		UUID municipalityId = UUID.randomUUID();
		UUID auditId = UUID.randomUUID();
		String municipalityCode = uniqueCode();
		jdbcTemplate.update(
				"insert into municipality (id, code, name) values (?, ?, ?)",
				municipalityId, municipalityCode, "Sainte-Marie");
		auditRepository.saveAndFlush(new MunicipalityDeletionAuditEntity(
				audit(auditId, municipalityId, municipalityCode, "Sainte-Marie")));

		int foreignKeyCount = jdbcTemplate.queryForObject("""
				select count(*)
				from information_schema.table_constraints
				where table_schema = 'public'
				  and table_name = 'municipality_deletion_audit'
				  and constraint_type = 'FOREIGN KEY'
				""", Integer.class);
		jdbcTemplate.update("delete from municipality where id = ?", municipalityId);

		assertNotNull(foreignKeyCount);
		assertEquals(0, foreignKeyCount);
		assertEquals(1, countAuditRows(auditId));
	}

	@Test
	void rejectsDirectAuditUpdates() {
		UUID auditId = persistAudit(UUID.randomUUID(), uniqueCode());

		assertThrows(DataAccessException.class, () -> jdbcTemplate.update(
				"update municipality_deletion_audit set municipality_name = ? where id = ?",
				"Altered Name", auditId));

		assertEquals("Sainte-Marie", jdbcTemplate.queryForObject(
				"select municipality_name from municipality_deletion_audit where id = ?",
				String.class, auditId));
	}

	@Test
	void rejectsDirectAuditDeletes() {
		UUID auditId = persistAudit(UUID.randomUUID(), uniqueCode());

		assertThrows(DataAccessException.class, () -> jdbcTemplate.update(
				"delete from municipality_deletion_audit where id = ?", auditId));

		assertEquals(1, countAuditRows(auditId));
	}

	private UUID persistAudit(UUID municipalityId, String code) {
		UUID auditId = UUID.randomUUID();
		auditRepository.saveAndFlush(new MunicipalityDeletionAuditEntity(
				audit(auditId, municipalityId, code, "Sainte-Marie")));
		return auditId;
	}

	private MunicipalityDeletionAudit audit(
			UUID auditId, UUID municipalityId, String code, String name) {
		return new MunicipalityDeletionAudit(
				auditId,
				municipalityId,
				code,
				name,
				"https://issuer.example.test",
				"administrator-123",
				"REGISTERED_BY_MISTAKE",
				DELETED_AT);
	}

	private int countAuditRows(UUID auditId) {
		return jdbcTemplate.queryForObject(
				"select count(*) from municipality_deletion_audit where id = ?",
				Integer.class, auditId);
	}

	private String uniqueCode() {
		return "A" + UUID.randomUUID().toString().replace("-", "")
				.substring(0, 7).toUpperCase();
	}
}
