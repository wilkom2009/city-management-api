package com.wilkom.citymanagementapi.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = SecurityTestMvcConfiguration.SecurityTestController.class)
@AutoConfigureMockMvc
@Import({ SecurityTestMvcConfiguration.class, SecurityConfiguration.class, ApiSecurityHandlers.class })
class JwtValidationTest {

	private static final String MUNICIPALITY_ID = "00000000-0000-0000-0000-000000000001";

	@Autowired
	MockMvc mockMvc;

	@DynamicPropertySource
	static void securityProperties(DynamicPropertyRegistry registry) {
		SecurityTestSupport.registerJwtProperties(registry);
	}

	@Test
	void acceptsValidRs256Signature() throws Exception {
		mockMvc.perform(get("/api/v1/municipalities/{id}", MUNICIPALITY_ID)
				.header("Authorization", bearer(validToken())))
				.andExpect(status().isOk());
	}

	@Test
	void rejectsInvalidSignature() throws Exception {
		String token = SecurityTestSupport.token(
				SecurityTestSupport.generateKeyPair(), SecurityTestSupport.NOW.plusSeconds(60),
				Map.of("roles", new String[] { "ADMIN" }));

		assertUnauthenticated(token);
	}

	@Test
	void rejectsInvalidIssuer() throws Exception {
		String token = SecurityTestSupport.token(SecurityTestSupport.NOW.plusSeconds(60),
				Map.of("iss", "https://wrong-issuer.example.test", "roles", new String[] { "ADMIN" }));

		assertUnauthenticated(token);
	}

	@Test
	void rejectsInvalidAudience() throws Exception {
		String token = SecurityTestSupport.token(SecurityTestSupport.NOW.plusSeconds(60),
				Map.of("aud", "another-api", "roles", new String[] { "ADMIN" }));

		assertUnauthenticated(token);
	}

	@Test
	void rejectsMissingAudience() throws Exception {
		String token = SecurityTestSupport.tokenWithoutAudience(SecurityTestSupport.NOW.plusSeconds(60),
				Map.of("roles", new String[] { "ADMIN" }));

		assertUnauthenticated(token);
	}

	@Test
	void rejectsMissingExpiration() throws Exception {
		String token = SecurityTestSupport.token(null, Map.of("roles", new String[] { "ADMIN" }));

		assertUnauthenticated(token);
	}

	@Test
	void acceptsExpirationAtTheSixtySecondClockSkewBoundary() throws Exception {
		String token = SecurityTestSupport.token(SecurityTestSupport.NOW.minusSeconds(60),
				Map.of("roles", new String[] { "ADMIN" }));

		mockMvc.perform(get("/api/v1/municipalities/{id}", MUNICIPALITY_ID)
				.header("Authorization", bearer(token)))
				.andExpect(status().isOk());
	}

	@Test
	void rejectsExpirationBeyondTheSixtySecondClockSkewBoundary() throws Exception {
		String token = SecurityTestSupport.token(SecurityTestSupport.NOW.minusSeconds(61),
				Map.of("roles", new String[] { "ADMIN" }));

		assertUnauthenticated(token);
	}

	private String validToken() {
		return SecurityTestSupport.token(SecurityTestSupport.NOW.plusSeconds(60),
				Map.of("roles", new String[] { "ADMIN" }));
	}

	private void assertUnauthenticated(String token) throws Exception {
		mockMvc.perform(get("/api/v1/municipalities/{id}", MUNICIPALITY_ID)
				.header("Authorization", bearer(token)))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith("application/problem+json"))
				.andExpect(jsonPath("$.errorCode").value("UNAUTHENTICATED"))
				.andExpect(header().string("WWW-Authenticate", "Bearer error=\"invalid_token\""));
	}

	private String bearer(String token) {
		return "Bearer " + token;
	}
}
