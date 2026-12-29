package com.wilkom.citymanagementapi.municipality.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wilkom.citymanagementapi.security.SecurityTestClockConfiguration;
import com.wilkom.citymanagementapi.security.SecurityTestSupport;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Import(SecurityTestClockConfiguration.class)
class MunicipalityDeletionLocalIssuerIntegrationTest {

	private static final String ISSUER = "local-development";

	@Container
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

	@Autowired
	MockMvc mockMvc;

	@Autowired
	MunicipalityRepository municipalityRepository;

	@Autowired
	JdbcTemplate jdbcTemplate;

	@DynamicPropertySource
	static void applicationProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", postgres::getJdbcUrl);
		registry.add("spring.datasource.username", postgres::getUsername);
		registry.add("spring.datasource.password", postgres::getPassword);
		registry.add("spring.flyway.enabled", () -> true);
		SecurityTestSupport.registerJwtProperties(registry, ISSUER);
	}

	@BeforeEach
	void clearMunicipalities() {
		municipalityRepository.deleteAll();
	}

	@Test
	void validReaderWithNonUrlIssuerIsForbidden() throws Exception {
		mockMvc.perform(delete("/api/v1/municipalities/by-code/{code}", "AB1234")
				.header("Authorization", bearer("READER", "reader-local")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.errorCode").value("FORBIDDEN"));
	}

	@Test
	void validReaderWithNonUrlIssuerCannotDeleteEligibleMunicipality() throws Exception {
		UUID municipalityId = UUID.randomUUID();
		MunicipalityEntity municipality = municipalityRepository.saveAndFlush(
				new MunicipalityEntity(municipalityId, "CD5678", "Reader Protected"));

		mockMvc.perform(validDelete(
						"CD5678", municipalityId, "reader-local", "READER",
						municipality.getVersion()))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.errorCode").value("FORBIDDEN"));

		MunicipalityEntity unchanged = municipalityRepository.findById(municipalityId)
				.orElseThrow();
		assertEquals(municipalityId, unchanged.getId());
		assertEquals(municipality.getVersion(), unchanged.getVersion());
		assertEquals(0, jdbcTemplate.queryForObject(
				"select count(*) from municipality_deletion_audit where municipality_id = ?",
				Integer.class, municipalityId));
	}

	@Test
	void validAdminWithUnavailableVerifierReceivesServiceUnavailable() throws Exception {
		UUID municipalityId = UUID.randomUUID();
		municipalityRepository.saveAndFlush(
				new MunicipalityEntity(municipalityId, "EF9012", "Verifier Unavailable"));

		mockMvc.perform(validDelete("EF9012", municipalityId, "administrator-local"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.errorCode").value("DEPENDENCY_CHECK_UNAVAILABLE"));
	}

	@Test
	void validAdminDeletesAndAuditPreservesNonUrlIssuerAndSubject() throws Exception {
		UUID municipalityId = UUID.randomUUID();
		String subject = "administrator-local";
		municipalityRepository.saveAndFlush(
				new MunicipalityEntity(municipalityId, "AB1234", "Eligible Municipality"));

		mockMvc.perform(validDelete("AB1234", municipalityId, subject))
				.andExpect(status().isNoContent());

		Map<String, Object> audit = jdbcTemplate.queryForMap("""
				select administrator_issuer, administrator_subject
				from municipality_deletion_audit
				where municipality_id = ?
				""", municipalityId);
		assertEquals(ISSUER, audit.get("administrator_issuer"));
		assertEquals(subject, audit.get("administrator_subject"));
	}

	private MockHttpServletRequestBuilder validDelete(
			String code, UUID municipalityId, String subject) {
		return validDelete(code, municipalityId, subject, "ADMIN");
	}

	private MockHttpServletRequestBuilder validDelete(
			String code, UUID municipalityId, String subject, String role) {
		return validDelete(code, municipalityId, subject, role, 0);
	}

	private MockHttpServletRequestBuilder validDelete(
			String code, UUID municipalityId, String subject, String role, long version) {
		return delete("/api/v1/municipalities/by-code/{code}", code)
				.header("Authorization", bearer(role, subject))
				.header("Deletion-Reason", "REGISTERED_BY_MISTAKE")
				.header("If-Match", "\"" + municipalityId + ":" + version + "\"");
	}

	private String bearer(String role, String subject) {
		return "Bearer " + SecurityTestSupport.token(
				ISSUER,
				SecurityTestSupport.NOW.plusSeconds(60),
				Map.of("roles", new String[] { role }, "sub", subject));
	}
}
