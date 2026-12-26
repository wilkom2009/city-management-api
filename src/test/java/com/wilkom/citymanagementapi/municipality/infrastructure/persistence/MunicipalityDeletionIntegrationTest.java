package com.wilkom.citymanagementapi.municipality.infrastructure.persistence;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wilkom.citymanagementapi.security.SecurityTestClockConfiguration;
import com.wilkom.citymanagementapi.security.SecurityTestSupport;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Disabled("Successful execution waits for the mandatory audit schema and listener from T048-T054")
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
@Import(SecurityTestClockConfiguration.class)
class MunicipalityDeletionIntegrationTest {

	@Container
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

	@Autowired
	MockMvc mockMvc;

	@Autowired
	MunicipalityRepository municipalityRepository;

	@DynamicPropertySource
	static void databaseProperties(DynamicPropertyRegistry registry) {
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
	void physicallyDeletesAndPermitsRegistrationOfTheReleasedCodeAsANewUuid() throws Exception {
		UUID originalId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
		municipalityRepository.saveAndFlush(
				new MunicipalityEntity(originalId, "AB1234", "Sainte-Marie"));

		mockMvc.perform(delete("/api/v1/municipalities/by-code/{code}", "AB1234")
				.header("Authorization", adminAuthorization())
				.header("Deletion-Reason", "REGISTERED_BY_MISTAKE")
				.header("If-Match", "\"123e4567-e89b-12d3-a456-426614174000:0\""))
				.andExpect(status().isNoContent())
				.andExpect(content().string(""));

		mockMvc.perform(get("/api/v1/municipalities/by-code/{code}", "AB1234")
				.header("Authorization", adminAuthorization()))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/municipalities")
				.header("Authorization", adminAuthorization()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isEmpty());

		mockMvc.perform(post("/api/v1/municipalities")
				.header("Authorization", adminAuthorization())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"code":"AB1234","name":"New Municipality"}
						"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(not(originalId.toString())));
	}

	private String adminAuthorization() {
		return "Bearer " + SecurityTestSupport.token(
				SecurityTestSupport.NOW.plusSeconds(60),
				Map.of(
						"roles", new String[] { "ADMIN" },
						"sub", "administrator-123"));
	}
}
