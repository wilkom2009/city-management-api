package com.wilkom.citymanagementapi.municipality.application.service;

import com.wilkom.citymanagementapi.municipality.application.command.MunicipalityRegistrationCommand;
import com.wilkom.citymanagementapi.municipality.application.result.MunicipalityRegistrationResult;
import com.wilkom.citymanagementapi.municipality.domain.Municipality;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityEntity;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class MunicipalityMapper {

	public Municipality toDomain(UUID id, MunicipalityRegistrationCommand command) {
		return Municipality.create(id, command.code(), command.name());
	}

	public Municipality toDomain(MunicipalityEntity entity) {
		return Municipality.fromPersisted(
				entity.getId(), entity.getCode(), entity.getName(), entity.getVersion());
	}

	public MunicipalityEntity toEntity(Municipality municipality) {
		return new MunicipalityEntity(municipality.id(), municipality.code(), municipality.name());
	}

	public MunicipalityRegistrationResult toResult(Municipality municipality) {
		return new MunicipalityRegistrationResult(municipality.id(), municipality.code(), municipality.name());
	}
}
