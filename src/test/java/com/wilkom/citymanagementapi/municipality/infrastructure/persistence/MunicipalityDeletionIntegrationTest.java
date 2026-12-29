package com.wilkom.citymanagementapi.municipality.infrastructure.persistence;

import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wilkom.citymanagementapi.audit.infrastructure.persistence.MunicipalityDeletionAuditEntity;
import com.wilkom.citymanagementapi.audit.infrastructure.persistence.MunicipalityDeletionAuditRepository;
import com.wilkom.citymanagementapi.security.SecurityTestClockConfiguration;
import com.wilkom.citymanagementapi.security.SecurityTestSupport;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Import(SecurityTestClockConfiguration.class)
class MunicipalityDeletionIntegrationTest {

	@Container
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

	@Autowired
	MockMvc mockMvc;

	@Autowired
	MunicipalityRepository municipalityRepository;

	@Autowired
	JdbcTemplate jdbcTemplate;

	@MockitoSpyBean
	MunicipalityDeletionAuditRepository auditRepository;

	@DynamicPropertySource
	static void databaseProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", postgres::getJdbcUrl);
		registry.add("spring.datasource.username", postgres::getUsername);
		registry.add("spring.datasource.password", postgres::getPassword);
		registry.add("spring.flyway.enabled", () -> true);
		SecurityTestSupport.registerJwtProperties(registry);
	}

	@BeforeEach
	void clearMunicipalities() {
		municipalityRepository.deleteAll();
	}

	@AfterEach
	void cleanTestFixtures() {
		removeTestAuditFailureTrigger();
		municipalityRepository.deleteAll();
	}

	@Test
	void physicallyDeletesAndPermitsRegistrationOfTheReleasedCodeAsANewUuid() throws Exception {
		UUID originalId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
		municipalityRepository.saveAndFlush(
				new MunicipalityEntity(originalId, "AB1234", "Sainte-Marie"));

		mockMvc.perform(delete("/api/v1/municipalities/by-code/{code}", "AB1234")
				.header("Authorization", adminAuthorization())
				.header("Deletion-Reason", "REGISTERED_BY_MISTAKE")
				.header("If-Match", "\"123e4567-e89b-12d3-a456-426614174000:0\""))
				.andExpect(status().isNoContent())
				.andExpect(content().string(""));

		List<Map<String, Object>> audits = jdbcTemplate.queryForList("""
				select municipality_id, municipality_code, municipality_name,
				       administrator_issuer, administrator_subject, deletion_reason,
				       deleted_at
				from municipality_deletion_audit
				where municipality_id = ?
				""", originalId);
		assertEquals(1, audits.size());
		Map<String, Object> audit = audits.get(0);
		assertEquals(originalId, audit.get("municipality_id"));
		assertEquals("AB1234", audit.get("municipality_code"));
		assertEquals("Sainte-Marie", audit.get("municipality_name"));
		assertEquals("https://issuer.example.test", audit.get("administrator_issuer"));
		assertEquals("administrator-123", audit.get("administrator_subject"));
		assertEquals("REGISTERED_BY_MISTAKE", audit.get("deletion_reason"));
		assertEquals(SecurityTestSupport.NOW,
				((Timestamp) audit.get("deleted_at")).toInstant());

		mockMvc.perform(get("/api/v1/municipalities/{id}", originalId)
				.header("Authorization", adminAuthorization()))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/municipalities/by-code/{code}", "AB1234")
				.header("Authorization", adminAuthorization()))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/municipalities")
				.header("Authorization", adminAuthorization()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isEmpty());

		mockMvc.perform(delete("/api/v1/municipalities/by-code/{code}", "AB1234")
				.header("Authorization", adminAuthorization())
				.header("Deletion-Reason", "REGISTERED_BY_MISTAKE")
				.header("If-Match", "\"123e4567-e89b-12d3-a456-426614174000:0\""))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.errorCode").value("MUNICIPALITY_NOT_FOUND"));
		assertEquals(1, auditCount(originalId));

		mockMvc.perform(post("/api/v1/municipalities")
				.header("Authorization", adminAuthorization())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"code":"AB1234","name":"New Municipality"}
						"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(not(originalId.toString())));
	}

	@Test
	void referencedRejectionPreservesTheMunicipalityAndCreatesNoAuditRow() throws Exception {
		assertRejectedWithoutMutation("CD5678", "\"123e4567-e89b-12d3-a456-426614174000:0\"",
				409, "MUNICIPALITY_IN_USE");
	}

	@Test
	void unavailableDependencyRejectionPreservesTheMunicipalityAndCreatesNoAuditRow()
			throws Exception {
		assertRejectedWithoutMutation("EF9012", "\"123e4567-e89b-12d3-a456-426614174000:0\"",
				503, "DEPENDENCY_CHECK_UNAVAILABLE");
	}

	@Test
	void staleEtagRejectionPreservesTheMunicipalityAndCreatesNoAuditRow() throws Exception {
		assertRejectedWithoutMutation("AB1234", "\"stale\"",
				412, "MUNICIPALITY_VERSION_MISMATCH");
	}

	@Test
	void missingPreconditionRejectionPreservesTheMunicipalityAndCreatesNoAuditRow()
			throws Exception {
		assertRejectedWithoutMutation("AB1234", null, 428, "PRECONDITION_REQUIRED");
	}

	@Test
	void auditPersistenceFailureReturns500AndRollsBackDeletionAndAudit() throws Exception {
		UUID municipalityId = UUID.randomUUID();
		municipalityRepository.saveAndFlush(
				new MunicipalityEntity(municipalityId, "AB1234", "Sainte-Marie"));
		doThrow(new DataIntegrityViolationException("private audit failure"))
				.when(auditRepository).saveAndFlush(any(MunicipalityDeletionAuditEntity.class));

		try {
			mockMvc.perform(delete("/api/v1/municipalities/by-code/{code}", "AB1234")
					.header("Authorization", adminAuthorization())
					.header("Deletion-Reason", "REGISTERED_BY_MISTAKE")
					.header("If-Match", "\"" + municipalityId + ":0\""))
					.andExpect(status().isInternalServerError())
					.andExpect(jsonPath("$.errorCode").value("INTERNAL_ERROR"))
					.andExpect(jsonPath("$.detail").value("An unexpected error occurred."));

			assertEquals(municipalityId,
					municipalityRepository.findByCode("AB1234").orElseThrow().getId());
			assertEquals(0, auditCount(municipalityId));
		} finally {
			reset(auditRepository);
		}
	}

	@Test
	void databaseAuditInsertFailureReturnsSanitized500AndRollsBackBothWrites()
			throws Exception {
		UUID municipalityId = UUID.randomUUID();
		municipalityRepository.saveAndFlush(
				new MunicipalityEntity(municipalityId, "AB1234", "Sainte-Marie"));
		createTestAuditFailureTrigger();

		try {
			var response = mockMvc.perform(delete(
					"/api/v1/municipalities/by-code/{code}", "AB1234")
					.header("Authorization", adminAuthorization())
					.header("Deletion-Reason", "REGISTERED_BY_MISTAKE")
					.header("If-Match", "\"" + municipalityId + ":0\""))
					.andExpect(status().isInternalServerError())
					.andExpect(jsonPath("$.errorCode").value("INTERNAL_ERROR"))
					.andExpect(jsonPath("$.detail").value("An unexpected error occurred."))
					.andReturn();
			assertFalse(response.getResponse().getContentAsString()
					.contains("test-only audit insert failure"));

			MunicipalityEntity unchanged = municipalityRepository.findByCode("AB1234")
					.orElseThrow();
			assertEquals(municipalityId, unchanged.getId());
			assertEquals("AB1234", unchanged.getCode());
			assertEquals("Sainte-Marie", unchanged.getName());
			assertEquals(0L, unchanged.getVersion());
			assertEquals(0, auditCount(municipalityId));
			mockMvc.perform(get("/api/v1/municipalities/by-code/{code}", "AB1234")
					.header("Authorization", adminAuthorization()))
					.andExpect(status().isOk());
			mockMvc.perform(get("/api/v1/municipalities")
					.param("codePrefix", "AB1234")
					.header("Authorization", adminAuthorization()))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.content[0].code").value("AB1234"));
		} finally {
			removeTestAuditFailureTrigger();
		}
	}

	private void createTestAuditFailureTrigger() {
		jdbcTemplate.execute("""
				create function test_reject_municipality_deletion_audit_insert()
				returns trigger
				language plpgsql
				as $$
				begin
				    raise exception 'test-only audit insert failure';
				end;
				$$
				""");
		jdbcTemplate.execute("""
				create trigger test_reject_municipality_deletion_audit_insert
				before insert on municipality_deletion_audit
				for each row
				execute function test_reject_municipality_deletion_audit_insert()
				""");
	}

	private void removeTestAuditFailureTrigger() {
		jdbcTemplate.execute("""
				drop trigger if exists test_reject_municipality_deletion_audit_insert
				on municipality_deletion_audit
				""");
		jdbcTemplate.execute("""
				drop function if exists test_reject_municipality_deletion_audit_insert()
				""");
	}

	private void assertRejectedWithoutMutation(
			String code, String ifMatch, int expectedStatus, String expectedErrorCode)
			throws Exception {
		municipalityRepository.deleteAll();
		UUID municipalityId = UUID.randomUUID();
		municipalityRepository.saveAndFlush(
				new MunicipalityEntity(municipalityId, code, "Municipality Name"));
		int initialAuditCount = auditCount(municipalityId);

		var request = delete("/api/v1/municipalities/by-code/{code}", code)
				.header("Authorization", adminAuthorization())
				.header("Deletion-Reason", "REGISTERED_BY_MISTAKE");
		if (ifMatch != null) {
			request.header("If-Match", ifMatch);
		}

		mockMvc.perform(request)
				.andExpect(status().is(expectedStatus))
				.andExpect(jsonPath("$.errorCode").value(expectedErrorCode));

		assertEquals(municipalityId,
				municipalityRepository.findByCode(code).orElseThrow().getId());
		assertEquals(initialAuditCount, auditCount(municipalityId));
	}

	private int auditCount(UUID municipalityId) {
		return jdbcTemplate.queryForObject(
				"select count(*) from municipality_deletion_audit where municipality_id = ?",
				Integer.class, municipalityId);
	}

	private String adminAuthorization() {
		return "Bearer " + SecurityTestSupport.token(
				SecurityTestSupport.NOW.plusSeconds(60),
				Map.of(
						"roles", new String[] { "ADMIN" },
						"sub", "administrator-123"));
	}
}
