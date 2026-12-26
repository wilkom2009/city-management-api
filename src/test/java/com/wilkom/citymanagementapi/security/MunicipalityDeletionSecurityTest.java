package com.wilkom.citymanagementapi.security;

import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wilkom.citymanagementapi.municipality.application.service.MunicipalityDeletionService;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
@Import(SecurityTestClockConfiguration.class)
class MunicipalityDeletionSecurityTest {

	@Container
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

	@Autowired
	MockMvc mockMvc;

	@MockitoBean
	MunicipalityDeletionService deletionService;

	@DynamicPropertySource
	static void applicationProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", postgres::getJdbcUrl);
		registry.add("spring.datasource.username", postgres::getUsername);
		registry.add("spring.datasource.password", postgres::getPassword);
		registry.add("spring.flyway.enabled", () -> true);
		SecurityTestSupport.registerJwtProperties(registry);
	}

	@BeforeEach
	void resetServiceInteractions() {
		clearInvocations(deletionService);
	}

	@Test
	void rejectsAnUnauthenticatedRequestBeforeBusinessValidation() throws Exception {
		mockMvc.perform(delete("/api/v1/municipalities/by-code/{code}", "bad!")
				.header("Deletion-Reason", "unsupported"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith("application/problem+json"))
				.andExpect(jsonPath("$.errorCode").value("UNAUTHENTICATED"));

		verifyNoInteractions(deletionService);
	}

	@Test
	void rejectsAMissingOrBlankIssuerAndSubjectBeforeBusinessValidation() throws Exception {
		for (String token : new String[] {
				tokenWithoutIssuer(),
				token(Map.of(
						"roles", new String[] { "ADMIN" },
						"sub", "administrator-123",
						"iss", " ")),
				token(Map.of("roles", new String[] { "ADMIN" })),
				token(Map.of("roles", new String[] { "ADMIN" }, "sub", " "))
		}) {
			mockMvc.perform(delete("/api/v1/municipalities/by-code/{code}", "invalid")
					.header("Authorization", bearer(token))
					.header("Deletion-Reason", "unsupported"))
					.andExpect(status().isUnauthorized())
					.andExpect(jsonPath("$.errorCode").value("UNAUTHENTICATED"));
		}

		verifyNoInteractions(deletionService);
	}

	@Test
	void rejectsAReaderBeforeBusinessValidation() throws Exception {
		mockMvc.perform(delete("/api/v1/municipalities/by-code/{code}", "invalid")
				.header("Authorization", bearer(token(Map.of(
						"roles", new String[] { "READER" },
						"sub", "reader-123"))))
				.header("Deletion-Reason", "unsupported"))
				.andExpect(status().isForbidden())
				.andExpect(content().contentTypeCompatibleWith("application/problem+json"))
				.andExpect(jsonPath("$.errorCode").value("FORBIDDEN"));

		verifyNoInteractions(deletionService);
	}

	@Test
	void anAuthenticatedAdminReachesBusinessValidationInPrecedenceOrder() throws Exception {
		mockMvc.perform(delete("/api/v1/municipalities/by-code/{code}", "bad!")
				.header("Authorization", bearer(adminToken()))
				.header("Deletion-Reason", "unsupported"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errorCode").value("INVALID_MUNICIPALITY_CODE"));

		verifyNoInteractions(deletionService);
	}

	private String adminToken() {
		return token(Map.of(
				"roles", new String[] { "ADMIN" },
				"sub", "administrator-123"));
	}

	private String token(Map<String, Object> claims) {
		return SecurityTestSupport.token(
				SecurityTestSupport.NOW.plusSeconds(60), new HashMap<>(claims));
	}

	private String tokenWithoutIssuer() {
		try {
			JWTClaimsSet claims = new JWTClaimsSet.Builder()
					.issueTime(Date.from(SecurityTestSupport.NOW))
					.expirationTime(Date.from(SecurityTestSupport.NOW.plusSeconds(60)))
					.audience(SecurityTestSupport.AUDIENCE)
					.claim("roles", new String[] { "ADMIN" })
					.subject("administrator-123")
					.build();
			SignedJWT token = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims);
			token.sign(new RSASSASigner(SecurityTestSupport.SIGNING_KEY.getPrivate()));
			return token.serialize();
		} catch (Exception exception) {
			throw new IllegalStateException("Could not sign token without issuer", exception);
		}
	}

	private String bearer(String token) {
		return "Bearer " + token;
	}
}
