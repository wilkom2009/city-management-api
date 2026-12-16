package com.wilkom.citymanagementapi.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(controllers = SecurityTestMvcConfiguration.SecurityTestController.class)
@AutoConfigureMockMvc
@Import({ SecurityTestMvcConfiguration.class, SecurityConfiguration.class, ApiSecurityHandlers.class })
class SecurityConfigurationTest {

	private static final String MUNICIPALITY_ID = "00000000-0000-0000-0000-000000000001";

	@Autowired
	MockMvc mockMvc;

	@Autowired
	ApiSecurityHandlers apiSecurityHandlers;

	@DynamicPropertySource
	static void securityProperties(DynamicPropertyRegistry registry) {
		SecurityTestSupport.registerJwtProperties(registry);
	}

	@Test
	void authenticatedRequestsDoNotCreateHttpSessions() throws Exception {
		MvcResult result = mockMvc.perform(get("/api/v1/municipalities/{id}", MUNICIPALITY_ID)
				.header("Authorization", bearer(validAdminToken())))
				.andExpect(status().isOk())
				.andReturn();

		assertNull(result.getRequest().getSession(false));
	}

	@Test
	void deniesUnlistedRoutesByDefault() throws Exception {
		mockMvc.perform(get("/unlisted")
				.header("Authorization", bearer(validAdminToken())))
				.andExpect(status().isForbidden())
				.andExpect(content().contentTypeCompatibleWith("application/problem+json"))
				.andExpect(jsonPath("$.errorCode").value("FORBIDDEN"));
	}

	@Test
	void returnsSanitizedUnauthorizedProblemAndPreservesBearerChallenge() throws Exception {
		mockMvc.perform(get("/api/v1/municipalities/{id}", MUNICIPALITY_ID))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith("application/problem+json"))
				.andExpect(jsonPath("$.errorCode").value("UNAUTHENTICATED"))
				.andExpect(jsonPath("$.detail").value("Authentication is required."))
				.andExpect(header().string("WWW-Authenticate",
						org.hamcrest.Matchers.startsWith("Bearer")));
	}

	@Test
	void doesNotExposeMalformedTokenDetailsInBearerChallenge() throws Exception {
		mockMvc.perform(get("/api/v1/municipalities/{id}", MUNICIPALITY_ID)
				.header("Authorization", "Bearer malformed.jwt.token"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith("application/problem+json"))
				.andExpect(jsonPath("$.errorCode").value("UNAUTHENTICATED"))
				.andExpect(header().string("WWW-Authenticate", "Bearer error=\"invalid_token\""));
	}

	@Test
	void returnsBadRequestForInvalidBearerRequest() throws Exception {
		var request = new MockHttpServletRequest();
		var response = new MockHttpServletResponse();
		var exception = new OAuth2AuthenticationException(new OAuth2Error("invalid_request"));

		apiSecurityHandlers.commence(request, response, exception);

		assertEquals(HttpStatus.BAD_REQUEST.value(), response.getStatus());
		assertEquals("Bearer error=\"invalid_request\"",
				response.getHeader(HttpHeaders.WWW_AUTHENTICATE));
		assertTrue(response.getContentAsString().contains("\"errorCode\":\"INVALID_REQUEST\""));
	}

	@Test
	void returnsSanitizedForbiddenProblemAndPreservesBearerChallenge() throws Exception {
		String readerToken = SecurityTestSupport.token(SecurityTestSupport.NOW.plusSeconds(60),
				Map.of("roles", new String[] { "READER" }));

		mockMvc.perform(post("/api/v1/municipalities")
				.header("Authorization", bearer(readerToken)))
				.andExpect(status().isForbidden())
				.andExpect(content().contentTypeCompatibleWith("application/problem+json"))
				.andExpect(jsonPath("$.errorCode").value("FORBIDDEN"))
				.andExpect(jsonPath("$.detail").value("You are not authorized to perform this operation."))
				.andExpect(header().string("WWW-Authenticate",
						org.hamcrest.Matchers.startsWith("Bearer")));
	}

	private String validAdminToken() {
		return SecurityTestSupport.token(SecurityTestSupport.NOW.plusSeconds(60),
				Map.of("roles", new String[] { "ADMIN" }));
	}

	private String bearer(String token) {
		return "Bearer " + token;
	}
}
