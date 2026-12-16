package com.wilkom.citymanagementapi.municipality.api.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.wilkom.citymanagementapi.municipality.application.command.MunicipalityRegistrationCommand;
import com.wilkom.citymanagementapi.municipality.application.service.MunicipalityRegistrationService;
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
import org.springframework.http.MediaType;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
@Import(SecurityTestClockConfiguration.class)
class MunicipalityRegistrationApiTest {

	@Container
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

	@Autowired
	MockMvc mockMvc;

	@Autowired
	MunicipalityRepository municipalityRepository;

	@MockitoSpyBean
	MunicipalityRegistrationService registrationService;

	@DynamicPropertySource
	static void applicationProperties(DynamicPropertyRegistry registry) {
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

	@Test
	void registersMunicipalityAndReturnsLocationAndNormalizedResponse() throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/municipalities")
				.header("Authorization", bearer(adminToken()))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"code":"  ab1234 ","name":"  Sainte-Marie  "}
						"""))
				.andExpect(status().isCreated())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.id").isNotEmpty())
				.andExpect(jsonPath("$.code").value("AB1234"))
				.andExpect(jsonPath("$.name").value("Sainte-Marie"))
				.andExpect(header().exists("Location"))
				.andReturn();

		UUID id = UUID.fromString(
				JsonPath.read(result.getResponse().getContentAsString(), "$.id").toString());
		assertEquals("/api/v1/municipalities/" + id,
				URI.create(result.getResponse().getHeader("Location")).getPath());
		var persisted = municipalityRepository.findById(id).orElseThrow();
		assertEquals("AB1234", persisted.getCode());
		assertEquals("Sainte-Marie", persisted.getName());
	}

	@Test
	void validatesUnicodeNameBoundariesByCodePointAtTheApiBoundary() throws Exception {
		String supplementaryLetter = "\uD801\uDC00";
		String maximumName = "A".repeat(148) + supplementaryLetter + "B";
		assertEquals(150, maximumName.codePointCount(0, maximumName.length()));

		mockMvc.perform(post("/api/v1/municipalities")
				.header("Authorization", bearer(adminToken()))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"code":"ABCD12","name":"%s"}
						""".formatted(maximumName)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.name").value(maximumName));

		String overMaximumName = "A".repeat(149) + supplementaryLetter + "B";
		assertEquals(151, overMaximumName.codePointCount(0, overMaximumName.length()));
		mockMvc.perform(post("/api/v1/municipalities")
				.header("Authorization", bearer(adminToken()))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"code":"EFGH12","name":"%s"}
						""".formatted(overMaximumName)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errorCode").value("REQUEST_VALIDATION_FAILED"))
				.andExpect(jsonPath("$.errors[*].field").value(
						org.hamcrest.Matchers.contains("name")));
	}

	@Test
	void reportsFieldValidationErrorsWithoutEchoingSubmittedValues() throws Exception {
		mockMvc.perform(post("/api/v1/municipalities")
				.header("Authorization", bearer(adminToken()))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"code":"secre","name":"x"}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errorCode").value("REQUEST_VALIDATION_FAILED"))
				.andExpect(jsonPath("$.errors[*].field").value(org.hamcrest.Matchers.containsInAnyOrder(
						"code", "name")))
				.andExpect(result -> {
					String body = result.getResponse().getContentAsString();
					assertFalse(body.contains("secre"));
					assertFalse(body.contains("\"x\""));
				});
	}

	@Test
	void reportsMalformedJsonAsInvalidRequest() throws Exception {
		mockMvc.perform(post("/api/v1/municipalities")
				.header("Authorization", bearer(adminToken()))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));
	}

	@Test
	void rejectsDuplicateNormalizedCodeWithConflict() throws Exception {
		String request = """
				{"code":"ab1234","name":"First Name"}
				""";
		mockMvc.perform(post("/api/v1/municipalities")
				.header("Authorization", bearer(adminToken()))
				.contentType(MediaType.APPLICATION_JSON)
				.content(request))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/v1/municipalities")
				.header("Authorization", bearer(adminToken()))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"code":" AB1234 ","name":"Other Name"}
						"""))
				.andExpect(status().isConflict())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errorCode").value("MUNICIPALITY_CODE_CONFLICT"));
	}

	@Test
	void sanitizesUnexpectedRegistrationFailures() throws Exception {
		doThrow(new IllegalStateException("sensitive implementation detail"))
				.when(registrationService).register(any(MunicipalityRegistrationCommand.class));

		MvcResult result = mockMvc.perform(post("/api/v1/municipalities")
				.header("Authorization", bearer(adminToken()))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"code":"AB1234","name":"Valid Name"}
						"""))
				.andExpect(status().isInternalServerError())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errorCode").value("INTERNAL_ERROR"))
				.andExpect(jsonPath("$.detail").value("An unexpected error occurred."))
				.andReturn();

		assertFalse(result.getResponse().getContentAsString().contains("sensitive implementation detail"));
		assertTrue(result.getResponse().getContentAsString().contains("INTERNAL_ERROR"));
	}

	private String adminToken() {
		return SecurityTestSupport.token(SecurityTestSupport.NOW.plusSeconds(60),
				Map.of("roles", new String[] { "ADMIN" }));
	}

	private String bearer(String token) {
		return "Bearer " + token;
	}
}
