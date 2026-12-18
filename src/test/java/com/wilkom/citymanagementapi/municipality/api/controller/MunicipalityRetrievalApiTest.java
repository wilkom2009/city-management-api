package com.wilkom.citymanagementapi.municipality.api.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wilkom.citymanagementapi.municipality.application.service.MunicipalityRetrievalService;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityEntity;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityRepository;
import com.wilkom.citymanagementapi.security.SecurityTestClockConfiguration;
import com.wilkom.citymanagementapi.security.SecurityTestSupport;
import java.net.URI;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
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
class MunicipalityRetrievalApiTest {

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
	void retrievesMunicipalityAsAdminAndReader() throws Exception {
		assertMunicipalityRetrieved("ADMIN");
		assertMunicipalityRetrieved("READER");
	}

	@Test
	void retrievesTheSameMunicipalityByCodeForAdminAndReader() throws Exception {
		String uuidResponse = municipalityResponseByUuid("ADMIN");

		assertEquals(uuidResponse, municipalityResponseByCode("ADMIN", "ab1234"));
		assertEquals(uuidResponse, municipalityResponseByCode("READER", "ab1234"));
		verify(retrievalService, times(2)).retrieveByCode("ab1234");
	}

	@Test
	void retrievesByCodeWithEncodedSurroundingWhitespace() throws Exception {
		String uuidResponse = municipalityResponseByUuid("READER");

		String codeResponse = mockMvc.perform(get(URI.create(
				"/api/v1/municipalities/by-code/%20ab1234%20"))
				.header("Authorization", bearer(roleToken("READER"))))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andReturn()
				.getResponse()
				.getContentAsString();

		assertEquals(uuidResponse, codeResponse);
		verify(retrievalService).retrieveByCode(" ab1234 ");
	}

	@Test
	void reportsInvalidCompleteCodeRoutesAsBadRequestWithoutEchoingInput() throws Exception {
		for (String encodedCode : new String[] {
				"AB123",
				"ABC12345678",
				"ABC-123",
				"ABC%20123",
				"%C3%85BC123",
				"%20%20%20"
		}) {
			var result = mockMvc.perform(get(URI.create(
					"/api/v1/municipalities/by-code/" + encodedCode))
					.header("Authorization", bearer(roleToken("ADMIN"))))
					.andExpect(status().isBadRequest())
					.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
					.andExpect(jsonPath("$.errorCode").value("INVALID_MUNICIPALITY_CODE"))
					.andReturn();

			assertFalse(result.getResponse().getContentAsString().contains(encodedCode));
		}
	}

	@Test
	void reportsValidUnknownCodeAsNotFound() throws Exception {
		mockMvc.perform(get("/api/v1/municipalities/by-code/{code}", "ZZ9999")
				.header("Authorization", bearer(roleToken("READER"))))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errorCode").value("MUNICIPALITY_NOT_FOUND"));
	}

	@Test
	void preservesMissingCodeSegmentAsInvalidUuidBehavior() throws Exception {
		mockMvc.perform(get("/api/v1/municipalities/by-code")
				.header("Authorization", bearer(roleToken("ADMIN"))))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errorCode").value("INVALID_MUNICIPALITY_ID"));
	}

	@Test
	void reportsUnknownUuidAsNotFound() throws Exception {
		mockMvc.perform(get("/api/v1/municipalities/{id}", UUID.randomUUID())
				.header("Authorization", bearer(roleToken("READER"))))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errorCode").value("MUNICIPALITY_NOT_FOUND"));
	}

	@Test
	void reportsInvalidUuidAsBadRequest() throws Exception {
		mockMvc.perform(get("/api/v1/municipalities/not-a-uuid")
				.header("Authorization", bearer(roleToken("ADMIN"))))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errorCode").value("INVALID_MUNICIPALITY_ID"));
	}

	@Test
	void sanitizesUnexpectedRetrievalFailures() throws Exception {
		doThrow(new IllegalStateException("sensitive implementation detail"))
				.when(retrievalService).retrieve(MUNICIPALITY_ID);

		var result = mockMvc.perform(get("/api/v1/municipalities/{id}", MUNICIPALITY_ID)
				.header("Authorization", bearer(roleToken("ADMIN"))))
				.andExpect(status().isInternalServerError())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errorCode").value("INTERNAL_ERROR"))
				.andExpect(jsonPath("$.detail").value("An unexpected error occurred."))
				.andReturn();

		assertFalse(result.getResponse().getContentAsString().contains("sensitive implementation detail"));
	}

	private void assertMunicipalityRetrieved(String role) throws Exception {
		mockMvc.perform(get("/api/v1/municipalities/{id}", MUNICIPALITY_ID)
				.header("Authorization", bearer(roleToken(role))))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.id").value(MUNICIPALITY_ID.toString()))
				.andExpect(jsonPath("$.code").value("AB1234"))
				.andExpect(jsonPath("$.name").value("Sainte-Marie"));
	}

	private String municipalityResponseByUuid(String role) throws Exception {
		return mockMvc.perform(get("/api/v1/municipalities/{id}", MUNICIPALITY_ID)
				.header("Authorization", bearer(roleToken(role))))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
	}

	private String municipalityResponseByCode(String role, String code) throws Exception {
		return mockMvc.perform(get("/api/v1/municipalities/by-code/{code}", code)
				.header("Authorization", bearer(roleToken(role))))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
	}

	private String roleToken(String role) {
		return SecurityTestSupport.token(SecurityTestSupport.NOW.plusSeconds(60),
				Map.of("roles", new String[] { role }));
	}

	private String bearer(String token) {
		return "Bearer " + token;
	}
}
