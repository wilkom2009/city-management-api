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
import java.net.URI;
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
class MunicipalityRetrievalSecurityTest {

	private static final UUID MUNICIPALITY_ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

	@Container
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

	@Autowired
	MockMvc mockMvc;

	@Autowired
	MunicipalityRepository municipalityRepository;

	@MockitoSpyBean
	MunicipalityRetrievalService retrievalService;

	@DynamicPropertySource
	static void applicationProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", postgres::getJdbcUrl);
		registry.add("spring.datasource.username", postgres::getUsername);
		registry.add("spring.datasource.password", postgres::getPassword);
		registry.add("spring.flyway.enabled", () -> true);
		SecurityTestSupport.registerJwtProperties(registry);
	}

	@BeforeEach
	void persistMunicipality() {
		municipalityRepository.deleteAll();
		municipalityRepository.saveAndFlush(
				new MunicipalityEntity(MUNICIPALITY_ID, "AB1234", "Sainte-Marie"));
	}

	@Test
	void permitsAdminAndReaderRetrieval() throws Exception {
		assertRetrievalAllowed(roleToken("ADMIN"));
		assertRetrievalAllowed(roleToken("READER"));
	}

	@Test
	void rejectsRetrievalWithoutBearerToken() throws Exception {
		mockMvc.perform(retrievalRequest(null))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith("application/problem+json"))
				.andExpect(jsonPath("$.errorCode").value("UNAUTHENTICATED"));
	}

	@Test
	void rejectsMalformedBearerToken() throws Exception {
		mockMvc.perform(retrievalRequest("Bearer malformed.jwt.token"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith("application/problem+json"))
				.andExpect(jsonPath("$.errorCode").value("UNAUTHENTICATED"));
	}

	@Test
	void deniesRetrievalWhenRolesClaimIsMissing() throws Exception {
		assertForbidden(SecurityTestSupport.token(SecurityTestSupport.NOW.plusSeconds(60), Map.of()));
	}

	@Test
	void deniesRetrievalWhenRolesClaimIsMalformed() throws Exception {
		assertForbidden(SecurityTestSupport.token(SecurityTestSupport.NOW.plusSeconds(60),
				Map.of("roles", "READER")));
	}

	@Test
	void deniesRetrievalForUnrecognizedRole() throws Exception {
		assertForbidden(roleToken("OWNER"));
	}

	@Test
	void permitsAdminAndReaderRetrievalByCode() throws Exception {
		for (String role : new String[] { "ADMIN", "READER" }) {
			assertCodeRetrievalAllowed(roleToken(role), "AB1234");
			assertCodeRetrievalAllowed(roleToken(role), "ZZ9999");
		}
	}

	@Test
	void rejectsCodeRetrievalWithoutBearerTokenWithoutDisclosure() throws Exception {
		for (String code : new String[] { "AB1234", "ZZ9999" }) {
			mockMvc.perform(codeRetrievalRequest(code, null))
					.andExpect(status().isUnauthorized())
					.andExpect(content().contentTypeCompatibleWith("application/problem+json"))
					.andExpect(jsonPath("$.errorCode").value("UNAUTHENTICATED"))
					.andExpect(jsonPath("$.id").doesNotExist())
					.andExpect(jsonPath("$.code").doesNotExist())
					.andExpect(jsonPath("$.name").doesNotExist());
		}
	}

	@Test
	void rejectsMalformedBearerTokenForCodeRetrievalWithoutDisclosure() throws Exception {
		for (String code : new String[] { "AB1234", "ZZ9999" }) {
			mockMvc.perform(codeRetrievalRequest(code, "Bearer malformed.jwt.token"))
					.andExpect(status().isUnauthorized())
					.andExpect(content().contentTypeCompatibleWith("application/problem+json"))
					.andExpect(jsonPath("$.errorCode").value("UNAUTHENTICATED"))
					.andExpect(jsonPath("$.id").doesNotExist())
					.andExpect(jsonPath("$.code").doesNotExist())
					.andExpect(jsonPath("$.name").doesNotExist());
		}
	}

	@Test
	void deniesCodeRetrievalForMissingOrMalformedRolesWithoutDisclosure() throws Exception {
		assertCodeRetrievalForbidden(
				SecurityTestSupport.token(SecurityTestSupport.NOW.plusSeconds(60), Map.of()));
		assertCodeRetrievalForbidden(SecurityTestSupport.token(
				SecurityTestSupport.NOW.plusSeconds(60), Map.of("roles", "READER")));
	}

	@Test
	void deniesCodeRetrievalForUnrecognizedRoleWithoutDisclosure() throws Exception {
		assertCodeRetrievalForbidden(roleToken("OWNER"));
	}

	@Test
	void rejectsSemicolonBearingCodePathsAtTheFirewallBeforeApplicationHandling() throws Exception {
		clearInvocations(retrievalService);

		for (String encodedCode : new String[] { "AB1234;ignored", "AB1234%3Bignored" }) {
			mockMvc.perform(get(URI.create("/api/v1/municipalities/by-code/" + encodedCode))
					.header("Authorization", bearer(roleToken("ADMIN"))))
					.andExpect(status().isBadRequest())
					.andExpect(content().string(""));
		}

		verifyNoInteractions(retrievalService);
	}

	private void assertRetrievalAllowed(String token) throws Exception {
		mockMvc.perform(retrievalRequest(bearer(token)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(MUNICIPALITY_ID.toString()));
	}

	private void assertForbidden(String token) throws Exception {
		mockMvc.perform(retrievalRequest(bearer(token)))
				.andExpect(status().isForbidden())
				.andExpect(content().contentTypeCompatibleWith("application/problem+json"))
				.andExpect(jsonPath("$.errorCode").value("FORBIDDEN"));
	}

	private void assertCodeRetrievalAllowed(String token, String code) throws Exception {
		if ("AB1234".equals(code)) {
			mockMvc.perform(codeRetrievalRequest(code, bearer(token)))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.id").value(MUNICIPALITY_ID.toString()));
		} else {
			mockMvc.perform(codeRetrievalRequest(code, bearer(token)))
					.andExpect(status().isNotFound())
					.andExpect(jsonPath("$.errorCode").value("MUNICIPALITY_NOT_FOUND"));
		}
	}

	private void assertCodeRetrievalForbidden(String token) throws Exception {
		for (String code : new String[] { "AB1234", "ZZ9999" }) {
			mockMvc.perform(codeRetrievalRequest(code, bearer(token)))
					.andExpect(status().isForbidden())
					.andExpect(content().contentTypeCompatibleWith("application/problem+json"))
					.andExpect(jsonPath("$.errorCode").value("FORBIDDEN"))
					.andExpect(jsonPath("$.id").doesNotExist())
					.andExpect(jsonPath("$.code").doesNotExist())
					.andExpect(jsonPath("$.name").doesNotExist());
		}
	}

	private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder retrievalRequest(
			String authorization) {
		var request = get("/api/v1/municipalities/{id}", MUNICIPALITY_ID);
		return authorization == null ? request : request.header("Authorization", authorization);
	}

	private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder codeRetrievalRequest(
			String code, String authorization) {
		var request = get("/api/v1/municipalities/by-code/{code}", code);
		return authorization == null ? request : request.header("Authorization", authorization);
	}

	private String roleToken(String role) {
		return SecurityTestSupport.token(SecurityTestSupport.NOW.plusSeconds(60),
				Map.of("roles", new String[] { role }));
	}

	private String bearer(String token) {
		return "Bearer " + token;
	}
}
