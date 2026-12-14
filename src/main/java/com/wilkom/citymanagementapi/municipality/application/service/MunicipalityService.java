package com.wilkom.citymanagementapi.municipality.application.service;

import java.util.UUID;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.wilkom.citymanagementapi.municipality.application.command.CreateMunicipalityCommand;
import com.wilkom.citymanagementapi.municipality.application.exception.DuplicateMunicipalityCodeException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityNotFoundException;
import com.wilkom.citymanagementapi.municipality.application.result.MunicipalityResult;
import com.wilkom.citymanagementapi.municipality.domain.Municipality;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityEntity;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MunicipalityService {

	private static final String MUNICIPALITY_CODE_UNIQUE_CONSTRAINT = "uk_municipalities_code";
	private static final String POSTGRES_UNIQUE_VIOLATION_SQL_STATE = "23505";

	private final MunicipalityRepository municipalityRepository;

	@Transactional
	public MunicipalityResult create(CreateMunicipalityCommand command) {
		Municipality municipality = Municipality.create(command.code(), command.name());
		MunicipalityEntity entity = new MunicipalityEntity(
				UUID.randomUUID(),
				municipality.code(),
				municipality.name());

		try {
			MunicipalityEntity persisted = municipalityRepository.saveAndFlush(entity);
			return toResult(persisted);
		} catch (DataIntegrityViolationException exception) {
			if (isMunicipalityCodeUniqueConstraintViolation(exception)) {
				throw new DuplicateMunicipalityCodeException();
			}
			throw exception;
		}
	}

	@Transactional(readOnly = true)
	public MunicipalityResult retrieve(UUID id) {
		MunicipalityEntity municipality = municipalityRepository.findById(id)
				.orElseThrow(() -> new MunicipalityNotFoundException(id));
		return toResult(municipality);
	}

	private MunicipalityResult toResult(MunicipalityEntity entity) {
		return new MunicipalityResult(entity.getId(), entity.getCode(), entity.getName());
	}

	private boolean isMunicipalityCodeUniqueConstraintViolation(DataIntegrityViolationException exception) {
		Throwable cause = exception;
		while (cause != null) {
			if (cause instanceof ConstraintViolationException constraintViolation) {
				return POSTGRES_UNIQUE_VIOLATION_SQL_STATE.equals(constraintViolation.getSQLState())
						&& MUNICIPALITY_CODE_UNIQUE_CONSTRAINT.equals(constraintViolation.getConstraintName());
			}
			cause = cause.getCause();
		}
		return false;
	}
}
