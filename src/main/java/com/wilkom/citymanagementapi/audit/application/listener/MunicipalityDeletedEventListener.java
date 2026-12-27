package com.wilkom.citymanagementapi.audit.application.listener;

import com.wilkom.citymanagementapi.audit.domain.MunicipalityDeletionAudit;
import com.wilkom.citymanagementapi.audit.infrastructure.persistence.MunicipalityDeletionAuditEntity;
import com.wilkom.citymanagementapi.audit.infrastructure.persistence.MunicipalityDeletionAuditRepository;
import com.wilkom.citymanagementapi.municipality.domain.MunicipalityDeletedEvent;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class MunicipalityDeletedEventListener {

	private final MunicipalityDeletionAuditRepository repository;

	@TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
	public void onMunicipalityDeleted(MunicipalityDeletedEvent event) {
		Objects.requireNonNull(event, "Municipality deletion event is required");
		MunicipalityDeletionAudit audit = new MunicipalityDeletionAudit(
				UUID.randomUUID(),
				event.municipalityId(),
				event.municipalityCode(),
				event.municipalityName(),
				event.administratorIssuer(),
				event.administratorSubject(),
				event.deletionReason(),
				event.deletionTimestamp());
		repository.saveAndFlush(new MunicipalityDeletionAuditEntity(audit));
	}
}
