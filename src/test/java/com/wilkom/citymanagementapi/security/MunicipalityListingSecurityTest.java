package com.wilkom.citymanagementapi.security;

import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wilkom.citymanagementapi.municipality.application.service.MunicipalityRetrievalService;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityEntity;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityRepository;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
@Import(SecurityTestClockConfiguration.class)
class MunicipalityListingSecurityTest {

	@Container
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

	@Autowired
	MockMvc mockMvc;

	@Autowired
	MunicipalityRepository municipalityRepository;

	@MockitoSpyBean
	MunicipalityRetrievalService retrievalService;

	@MockitoSpyBean
	MunicipalityRepository repositorySpy;

	@DynamicPropertySource
	static void applicationProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", postgres::getJdbcUrl);
		registry.add("spring.datasource.username", postgres::getUsername);
		registry.add("spring.datasource.password", postgres::getPassword);
		registry.add("spring.flyway.enabled", () -> true);
		SecurityTestSupport.registerJwtProperties(registry);
	}

	@BeforeEach
	void persistMunicipalityAndResetInteractions() {
		municipalityRepository.deleteAll();
		municipalityRepository.saveAndFlush(new MunicipalityEntity(
				UUID.fromString("123e4567-e89b-12d3-a456-426614174000"),
				"AB1234",
				"Sainte-Marie"));
		clearInvocations(retrievalService, repositorySpy);
	}

	@Test
	void permitsListingForAdminAndReader() throws Exception {
		for (String role : new String[] { "ADMIN", "READER" }) {
			mockMvc.perform(get("/api/v1/municipalities")
							.header("Authorization", bearer(roleToken(role))))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.content[0].id").exists())
					.andExpect(jsonPath("$.content[0].code").exists())
					.andExpect(jsonPath("$.content[0].name").exists())
					.andExpect(jsonPath("$.page").value(0))
					.andExpect(jsonPath("$.size").value(20));
		}
	}

	@Test
	void rejectsMissingBearerTokenWithoutDisclosureOrDataAccess() throws Exception {
		assertDeniedWithoutDataAccess(null, 401, "UNAUTHENTICATED");
	}

	@Test
	void rejectsMalformedBearerTokenWithoutDisclosureOrDataAccess() throws Exception {
		assertDeniedWithoutDataAccess("Bearer malformed.jwt.token", 401, "UNAUTHENTICATED");
	}

	@Test
	void deniesAuthenticatedUsersWithoutAdminOrReaderBeforeParsing() throws Exception {
		assertDeniedWithoutDataAccess(bearer(roleToken("OWNER")), 403, "FORBIDDEN");
	}

	@Test
	void securityPrecedesMalformedListingParameters() throws Exception {
		assertDeniedWithoutDataAccess(
				bearer(SecurityTestSupport.token(
						SecurityTestSupport.NOW.plusSeconds(60), Map.of())),
				403,
				"FORBIDDEN");
	}

	@Test
	void securityPrecedesMalformedCombinedListingParameters() throws Exception {
		assertDeniedWithoutDataAccess(
				null,
				401,
				"UNAUTHENTICATED",
				"population,asc",
				"sensitive-code",
				"sensitive-name");
		assertDeniedWithoutDataAccess(
				bearer(SecurityTestSupport.token(
						SecurityTestSupport.NOW.plusSeconds(60), Map.of())),
				403,
				"FORBIDDEN",
				"code,asc,extra",
				"sensitive-code",
				"sensitive-name");
	}

	private void assertDeniedWithoutDataAccess(
			String authorization, int expectedStatus, String expectedErrorCode) throws Exception {
		assertDeniedWithoutDataAccess(
				authorization,
				expectedStatus,
				expectedErrorCode,
				"code,sideways",
				"sensitive-code",
				"sensitive-name");
	}

	private void assertDeniedWithoutDataAccess(
			String authorization,
			int expectedStatus,
			String expectedErrorCode,
			String sort,
			String codePrefix,
			String nameContains) throws Exception {
		var request = get("/api/v1/municipalities")
				.param("page", "sensitive-invalid-page")
				.param("size", "0")
				.param("sort", sort)
				.param("codePrefix", codePrefix)
				.param("nameContains", nameContains);
		if (authorization != null) {
			request.header("Authorization", authorization);
		}

		mockMvc.perform(request)
				.andExpect(status().is(expectedStatus))
				.andExpect(content().contentTypeCompatibleWith("application/problem+json"))
				.andExpect(jsonPath("$.errorCode").value(expectedErrorCode))
				.andExpect(jsonPath("$.id").doesNotExist())
				.andExpect(jsonPath("$.code").doesNotExist())
				.andExpect(jsonPath("$.name").doesNotExist())
				.andExpect(content().string(org.hamcrest.Matchers.not(
						org.hamcrest.Matchers.containsString("sensitive-invalid-page"))))
				.andExpect(content().string(org.hamcrest.Matchers.not(
						org.hamcrest.Matchers.containsString(sort))))
				.andExpect(content().string(org.hamcrest.Matchers.not(
						org.hamcrest.Matchers.containsString(codePrefix))))
				.andExpect(content().string(org.hamcrest.Matchers.not(
						org.hamcrest.Matchers.containsString(nameContains))));

		verifyNoInteractions(retrievalService, repositorySpy);
	}

	private String roleToken(String role) {
		return SecurityTestSupport.token(SecurityTestSupport.NOW.plusSeconds(60),
				Map.of("roles", new String[] { role }));
	}

	private String bearer(String token) {
		return "Bearer " + token;
	}
}
