package com.wilkom.citymanagementapi.municipality.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.wilkom.citymanagementapi.municipality.application.command.MunicipalityRegistrationCommand;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityCodeConflictException;
import com.wilkom.citymanagementapi.municipality.application.result.MunicipalityRegistrationResult;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityEntity;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityRepository;
import java.sql.SQLException;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

class MunicipalityRegistrationServiceTest {

	private MunicipalityRepository municipalityRepository;
	private MunicipalityRegistrationService municipalityRegistrationService;

	@BeforeEach
	void setUp() {
		municipalityRepository = org.mockito.Mockito.mock(MunicipalityRepository.class);
		municipalityRegistrationService =
				new MunicipalityRegistrationService(municipalityRepository, new MunicipalityMapper());
	}

	@Test
	void validatesRegistrationBeforePersisting() {
		assertThrows(IllegalArgumentException.class,
				() -> municipalityRegistrationService.register(
						new MunicipalityRegistrationCommand("ABC12", "Valid Name")));

		verifyNoInteractions(municipalityRepository);
	}

	@Test
	void generatesAnIdentifierAndPersistsTheNormalizedMunicipality() {
		when(municipalityRepository.saveAndFlush(any(MunicipalityEntity.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		MunicipalityRegistrationResult result = municipalityRegistrationService.register(
				new MunicipalityRegistrationCommand("  ab1234  ", "  Sainte-Marie  "));

		assertNotNull(result.id());
		assertEquals("AB1234", result.code());
		assertEquals("Sainte-Marie", result.name());
		verify(municipalityRepository).saveAndFlush(org.mockito.ArgumentMatchers.argThat(entity ->
				result.id().equals(entity.getId())
						&& "AB1234".equals(entity.getCode())
						&& "Sainte-Marie".equals(entity.getName())));
	}

	@Test
	void translatesTheMunicipalityCodeUniqueViolation() {
		when(municipalityRepository.saveAndFlush(any(MunicipalityEntity.class)))
				.thenThrow(dataIntegrityViolation("23505", "municipality_code_unique"));

		assertThrows(MunicipalityCodeConflictException.class,
				() -> municipalityRegistrationService.register(
						new MunicipalityRegistrationCommand("AB1234", "Valid Name")));
	}

	@Test
	void doesNotTranslateUnrelatedDatabaseFailures() {
		DataIntegrityViolationException failure =
				dataIntegrityViolation("23514", "municipality_name_length");
		when(municipalityRepository.saveAndFlush(any(MunicipalityEntity.class))).thenThrow(failure);

		DataIntegrityViolationException thrown = assertThrows(DataIntegrityViolationException.class,
				() -> municipalityRegistrationService.register(
						new MunicipalityRegistrationCommand("AB1234", "Valid Name")));

		assertSame(failure, thrown);
	}

	@Test
	void requiresBothTheUniqueViolationStateAndMunicipalityCodeConstraint() {
		DataIntegrityViolationException wrongState =
				dataIntegrityViolation("23514", "municipality_code_unique");
		when(municipalityRepository.saveAndFlush(any(MunicipalityEntity.class))).thenThrow(wrongState);

		assertSame(wrongState, assertThrows(DataIntegrityViolationException.class,
				() -> municipalityRegistrationService.register(
						new MunicipalityRegistrationCommand("AB1234", "Valid Name"))));

		DataIntegrityViolationException wrongConstraint =
				dataIntegrityViolation("23505", "another_unique_constraint");
		when(municipalityRepository.saveAndFlush(any(MunicipalityEntity.class))).thenThrow(wrongConstraint);

		assertSame(wrongConstraint, assertThrows(DataIntegrityViolationException.class,
				() -> municipalityRegistrationService.register(
						new MunicipalityRegistrationCommand("CD1234", "Another Name"))));
	}

	private DataIntegrityViolationException dataIntegrityViolation(String sqlState, String constraintName) {
		SQLException sqlException = new SQLException("database failure", sqlState);
		ConstraintViolationException constraintViolation =
				new ConstraintViolationException("database failure", sqlException, constraintName);
		return new DataIntegrityViolationException("database failure", constraintViolation);
	}
}
