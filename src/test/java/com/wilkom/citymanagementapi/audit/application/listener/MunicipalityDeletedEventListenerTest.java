package com.wilkom.citymanagementapi.audit.application.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.wilkom.citymanagementapi.audit.infrastructure.persistence.MunicipalityDeletionAuditEntity;
import com.wilkom.citymanagementapi.audit.infrastructure.persistence.MunicipalityDeletionAuditRepository;
import com.wilkom.citymanagementapi.municipality.domain.MunicipalityDeletedEvent;
import java.lang.reflect.Method;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

class MunicipalityDeletedEventListenerTest {

	private static final Instant DELETED_AT = Instant.parse("2026-12-27T12:30:00Z");

	private MunicipalityDeletionAuditRepository repository;
	private MunicipalityDeletedEventListener listener;

	@BeforeEach
	void setUp() {
		repository = mock(MunicipalityDeletionAuditRepository.class);
		listener = new MunicipalityDeletedEventListener(repository);
	}

	@Test
	void mapsTheCompleteImmutableEventSnapshotAndSavesBeforeCommit() {
		MunicipalityDeletedEvent event = event();
		when(repository.saveAndFlush(any(MunicipalityDeletionAuditEntity.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));
		ArgumentCaptor<MunicipalityDeletionAuditEntity> auditCaptor =
				ArgumentCaptor.forClass(MunicipalityDeletionAuditEntity.class);

		listener.onMunicipalityDeleted(event);

		verify(repository).saveAndFlush(auditCaptor.capture());
		MunicipalityDeletionAuditEntity audit = auditCaptor.getValue();
		assertNotNull(audit.getId());
		assertEquals(event.municipalityId(), audit.getMunicipalityId());
		assertEquals(event.municipalityCode(), audit.getMunicipalityCode());
		assertEquals(event.municipalityName(), audit.getMunicipalityName());
		assertEquals(event.administratorIssuer(), audit.getAdministratorIssuer());
		assertEquals(event.administratorSubject(), audit.getAdministratorSubject());
		assertEquals(event.deletionReason(), audit.getDeletionReason());
		assertEquals(DELETED_AT, audit.getDeletedAt());
	}

	@Test
	void listensSynchronouslyBeforeCommit() throws Exception {
		Method method = MunicipalityDeletedEventListener.class
				.getDeclaredMethod("onMunicipalityDeleted", MunicipalityDeletedEvent.class);
		TransactionalEventListener annotation =
				method.getAnnotation(TransactionalEventListener.class);

		assertNotNull(annotation);
		assertEquals(TransactionPhase.BEFORE_COMMIT, annotation.phase());
	}

	@Test
	void propagatesAuditPersistenceFailures() {
		IllegalStateException failure = new IllegalStateException("audit unavailable");
		when(repository.saveAndFlush(any(MunicipalityDeletionAuditEntity.class)))
				.thenThrow(failure);

		IllegalStateException thrown = assertThrows(
				IllegalStateException.class, () -> listener.onMunicipalityDeleted(event()));

		assertEquals(failure, thrown);
	}

	private MunicipalityDeletedEvent event() {
		return new MunicipalityDeletedEvent(
				UUID.fromString("123e4567-e89b-12d3-a456-426614174000"),
				"AB1234",
				"Sainte-Marie",
				"https://issuer.example.test",
				"administrator-123",
				"REGISTERED_BY_MISTAKE",
				DELETED_AT);
	}
}
