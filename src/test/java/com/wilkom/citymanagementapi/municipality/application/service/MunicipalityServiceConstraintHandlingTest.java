package com.wilkom.citymanagementapi.municipality.application.service;

import java.sql.SQLException;

import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import com.wilkom.citymanagementapi.municipality.application.command.CreateMunicipalityCommand;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityEntity;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityRepository;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MunicipalityServiceConstraintHandlingTest {

	@Test
	void propagatesDataIntegrityViolationsFromConstraintsOtherThanMunicipalityCodeUniqueness() {
		MunicipalityRepository repository = mock(MunicipalityRepository.class);
		DataIntegrityViolationException violation = new DataIntegrityViolationException(
				"Unexpected municipality constraint",
				new ConstraintViolationException(
						"Unexpected municipality constraint",
						new SQLException("Unexpected municipality constraint", "23505"),
						"uk_municipalities_name"));
		when(repository.saveAndFlush(any(MunicipalityEntity.class))).thenThrow(violation);

		MunicipalityService service = new MunicipalityService(repository);

		assertSame(violation, assertThrows(DataIntegrityViolationException.class,
				() -> service.create(new CreateMunicipalityCommand("ABC123", "Test municipality"))));
	}
}
