package com.wilkom.citymanagementapi.municipality.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface MunicipalityRepository
		extends JpaRepository<MunicipalityEntity, UUID>,
		JpaSpecificationExecutor<MunicipalityEntity> {

	Optional<MunicipalityEntity> findByCode(String normalizedCode);
}
