package com.wilkom.citymanagementapi.municipality.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MunicipalityRepository extends JpaRepository<MunicipalityEntity, UUID> {

	Optional<MunicipalityEntity> findByCode(String normalizedCode);
}
