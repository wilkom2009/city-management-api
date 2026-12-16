package com.wilkom.citymanagementapi.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
@Import(SecurityTestClockConfiguration.class)
class MunicipalityRegistrationSecurityTest {

	@Container
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

	@Autowired
	MockMvc mockMvc;

	@DynamicPropertySource
	static void applicationProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", postgres::getJdbcUrl);
		registry.add("spring.datasource.username", postgres::getUsername);
		registry.add("spring.datasource.password", postgres::getPassword);
		registry.add("spring.flyway.enabled", () -> true);
		SecurityTestSupport.registerJwtProperties(registry);
	}

	@Test
	void rejectsRegistrationWithoutBearerToken() throws Exception {
		mockMvc.perform(registrationRequest(null))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith("application/problem+json"))
				.andExpect(jsonPath("$.errorCode").value("UNAUTHENTICATED"));
	}

	@Test
	void rejectsMalformedBearerToken() throws Exception {
		mockMvc.perform(registrationRequest("Bearer malformed.jwt.token"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith("application/problem+json"))
				.andExpect(jsonPath("$.errorCode").value("UNAUTHENTICATED"));
	}

	@Test
	void deniesRegistrationWhenRolesClaimIsMissing() throws Exception {
		assertForbidden(SecurityTestSupport.token(SecurityTestSupport.NOW.plusSeconds(60), Map.of()));
	}

	@Test
	void deniesRegistrationWhenRolesClaimIsMalformed() throws Exception {
		assertForbidden(SecurityTestSupport.token(SecurityTestSupport.NOW.plusSeconds(60),
				Map.of("roles", "ADMIN")));
	}

	@Test
	void deniesRegistrationToReader() throws Exception {
		assertForbidden(roleToken("READER"));
	}

	@Test
	void deniesRegistrationToUnrecognizedRole() throws Exception {
		assertForbidden(roleToken("OWNER"));
	}

	@Test
	void permitsRegistrationForAdmin() throws Exception {
		mockMvc.perform(registrationRequest(bearer(roleToken("ADMIN"))))
				.andExpect(status().isCreated());
	}

	private void assertForbidden(String token) throws Exception {
		mockMvc.perform(registrationRequest(bearer(token)))
				.andExpect(status().isForbidden())
				.andExpect(content().contentTypeCompatibleWith("application/problem+json"))
				.andExpect(jsonPath("$.errorCode").value("FORBIDDEN"));
	}

	private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder registrationRequest(
			String authorization) {
		var request = post("/api/v1/municipalities")
				.contentType("application/json")
				.content("""
						{"code":"AB1234","name":"Valid Name"}
						""");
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
