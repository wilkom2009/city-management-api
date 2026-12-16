package com.wilkom.citymanagementapi.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
class JwtRoleConverterTest {

	private static final String MUNICIPALITY_ID = "00000000-0000-0000-0000-000000000001";

	@Autowired
	MockMvc mockMvc;

	@DynamicPropertySource
	static void securityProperties(DynamicPropertyRegistry registry) {
		SecurityTestSupport.registerJwtProperties(registry);
	}

	@Test
	void mapsExactAdminRoleToRegistrationAuthority() throws Exception {
		mockMvc.perform(post("/api/v1/municipalities")
				.header("Authorization", bearer(token(new String[] { "ADMIN" }))))
				.andExpect(status().isOk());
	}

	@Test
	void mapsExactReaderRoleToRetrievalAuthority() throws Exception {
		mockMvc.perform(get("/api/v1/municipalities/{id}", MUNICIPALITY_ID)
				.header("Authorization", bearer(token(new String[] { "READER" }))))
				.andExpect(status().isOk());
	}

	@Test
	void missingRolesGrantNoAuthority() throws Exception {
		assertRetrievalDenied(token(null));
	}

	@Test
	void malformedRolesClaimGrantsNoAuthority() throws Exception {
		assertRetrievalDenied(SecurityTestSupport.token(SecurityTestSupport.NOW.plusSeconds(60),
				Map.of("roles", "ADMIN")));
	}

	@Test
	void unrecognizedRolesGrantNoAuthority() throws Exception {
		assertRetrievalDenied(token(new String[] { "OWNER" }));
	}

	@Test
	void roleMatchingIsCaseSensitive() throws Exception {
		assertRetrievalDenied(token(new String[] { "admin" }));
	}

	private String token(String[] roles) {
		return SecurityTestSupport.token(SecurityTestSupport.NOW.plusSeconds(60),
				roles == null ? Map.of() : Map.of("roles", roles));
	}

	private void assertRetrievalDenied(String token) throws Exception {
		mockMvc.perform(get("/api/v1/municipalities/{id}", MUNICIPALITY_ID)
				.header("Authorization", bearer(token)))
				.andExpect(status().isForbidden());
	}

	private String bearer(String token) {
		return "Bearer " + token;
	}
}
