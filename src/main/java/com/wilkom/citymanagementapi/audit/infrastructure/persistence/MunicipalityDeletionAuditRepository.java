package com.wilkom.citymanagementapi.audit.infrastructure.persistence;

import jakarta.persistence.EntityManager;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Provides append-only persistence for municipality deletion audits.
 *
 * <p>Uses EntityManager directly to enforce explicit persist semantics
 * for application-assigned UUIDs and avoid implicit merge operations
 * and unnecessary CRUD capabilities exposed by JpaRepository.
 */
@Repository
@RequiredArgsConstructor
public class MunicipalityDeletionAuditRepository {

	private final EntityManager entityManager;

	@Transactional
	public MunicipalityDeletionAuditEntity saveAndFlush(
			MunicipalityDeletionAuditEntity audit) {
		Objects.requireNonNull(audit, "Deletion audit is required");
		entityManager.persist(audit);
		entityManager.flush();
		return audit;
	}

	public Optional<MunicipalityDeletionAuditEntity> findById(UUID id) {
		Objects.requireNonNull(id, "Audit id is required");
		return Optional.ofNullable(
				entityManager.find(MunicipalityDeletionAuditEntity.class, id));
	}
}
