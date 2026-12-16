package com.wilkom.citymanagementapi.municipality.application.service;

import com.wilkom.citymanagementapi.municipality.application.command.MunicipalityRegistrationCommand;
import com.wilkom.citymanagementapi.municipality.application.result.MunicipalityRegistrationResult;
import com.wilkom.citymanagementapi.municipality.domain.Municipality;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityEntity;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityPersistenceExceptionTranslator;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MunicipalityRegistrationService {

	private final MunicipalityRepository municipalityRepository;
	private final MunicipalityMapper municipalityMapper;

	public MunicipalityRegistrationResult register(MunicipalityRegistrationCommand command) {
		Municipality municipality = municipalityMapper.toDomain(UUID.randomUUID(), command);
		MunicipalityEntity savedEntity;
		try {
			savedEntity = municipalityRepository.saveAndFlush(municipalityMapper.toEntity(municipality));
		} catch (DataIntegrityViolationException exception) {
			throw MunicipalityPersistenceExceptionTranslator.translate(exception);
		}
		return municipalityMapper.toResult(municipalityMapper.toDomain(savedEntity));
	}
}
