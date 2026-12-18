package com.wilkom.citymanagementapi.municipality.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.wilkom.citymanagementapi.municipality.application.command.MunicipalityRegistrationCommand;
import com.wilkom.citymanagementapi.municipality.application.exception.InvalidMunicipalityCodeException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityNotFoundException;
import com.wilkom.citymanagementapi.municipality.application.service.MunicipalityRegistrationService;
import com.wilkom.citymanagementapi.municipality.application.service.MunicipalityRetrievalService;
import com.wilkom.citymanagementapi.security.SecurityTestSupport;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest
class MunicipalityRetrievalIntegrationTest {

	@Container
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

	@Autowired
	MunicipalityRegistrationService registrationService;

	@Autowired
	MunicipalityRetrievalService retrievalService;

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

	@Test
	void retrievesPersistedUuidNormalizedCodeAndCasePreservedName() {
		var registered = registrationService.register(
				new MunicipalityRegistrationCommand("  ab1234  ", "  Sainte-Marie  "));
		long countBeforeLookup = municipalityRepository.count();

		MunicipalityEntity retrievedByCode = municipalityRepository.findByCode("AB1234").orElseThrow();
		MunicipalityEntity retrievedById = municipalityRepository.findById(registered.id()).orElseThrow();

		assertEquals(retrievedById.getId(), retrievedByCode.getId());
		assertEquals(retrievedById.getCode(), retrievedByCode.getCode());
		assertEquals(retrievedById.getName(), retrievedByCode.getName());
		assertEquals("AB1234", retrievedByCode.getCode());
		assertEquals("Sainte-Marie", retrievedByCode.getName());
		assertEquals(countBeforeLookup, municipalityRepository.count());
	}

	@Test
	void keepsPersistedMunicipalityUnchangedAcrossAllCodeLookupOutcomes() {
		var registered = registrationService.register(
				new MunicipalityRegistrationCommand("CD5678", "Port-Royal"));
		long countBeforeLookups = municipalityRepository.count();

		retrievalService.retrieveByCode("  cd5678  ");
		assertPersistedMunicipalityUnchanged(
				registered.id(), "CD5678", "Port-Royal", countBeforeLookups);

		assertThrows(InvalidMunicipalityCodeException.class,
				() -> retrievalService.retrieveByCode("CD12"));
		assertPersistedMunicipalityUnchanged(
				registered.id(), "CD5678", "Port-Royal", countBeforeLookups);

		assertThrows(MunicipalityNotFoundException.class,
				() -> retrievalService.retrieveByCode("ZZ9998"));
		assertPersistedMunicipalityUnchanged(
				registered.id(), "CD5678", "Port-Royal", countBeforeLookups);
	}

	private void assertPersistedMunicipalityUnchanged(
			UUID id, String code, String name, long expectedCount) {
		MunicipalityEntity persisted = municipalityRepository.findById(id).orElseThrow();

		assertEquals(expectedCount, municipalityRepository.count());
		assertEquals(id, persisted.getId());
		assertEquals(code, persisted.getCode());
		assertEquals(name, persisted.getName());
	}
}
