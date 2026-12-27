package com.wilkom.citymanagementapi.audit.application.listener;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import com.wilkom.citymanagementapi.audit.infrastructure.persistence.MunicipalityDeletionAuditRepository;
import com.wilkom.citymanagementapi.municipality.domain.MunicipalityDeletedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

class MunicipalityDeletionAuditListenerRegistrationVerifierTest {

	@Test
	void acceptsSynchronousUnconditionalBeforeCommitListener() {
		assertDoesNotThrow(() ->
				MunicipalityDeletionAuditListenerRegistrationVerifier
						.verifyListenerMethod(MunicipalityDeletedEventListener.class));
	}

	@Test
	void rejectsClassLevelAsyncListener() {
		assertRejected(ClassLevelAsyncListener.class,
				"Mandatory municipality deletion audit listener must execute synchronously");
	}

	@Test
	void rejectsMethodLevelAsyncListener() {
		assertRejected(MethodLevelAsyncListener.class,
				"Mandatory municipality deletion audit listener must execute synchronously");
	}

	@Test
	void rejectsConditionalTransactionalListener() {
		assertRejected(ConditionalListener.class,
				"Mandatory municipality deletion audit listener must not define a condition");
	}

	@Test
	void rejectsListenerWithoutBeforeCommitPhase() {
		assertRejected(WrongPhaseListener.class,
				"Mandatory municipality deletion audit listener must run BEFORE_COMMIT");
	}

	private void assertRejected(Class<? extends MunicipalityDeletedEventListener> type,
			String expectedMessage) {
		IllegalStateException failure = assertThrows(IllegalStateException.class,
				() -> MunicipalityDeletionAuditListenerRegistrationVerifier
						.verifyListenerMethod(type));
		assertEquals(expectedMessage, failure.getMessage());
	}

	@Async
	private static class ClassLevelAsyncListener extends MunicipalityDeletedEventListener {

		ClassLevelAsyncListener() {
			super(mock(MunicipalityDeletionAuditRepository.class));
		}

		@Override
		@TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
		public void onMunicipalityDeleted(MunicipalityDeletedEvent event) {
		}
	}

	private static class MethodLevelAsyncListener extends MunicipalityDeletedEventListener {

		MethodLevelAsyncListener() {
			super(mock(MunicipalityDeletionAuditRepository.class));
		}

		@Override
		@Async
		@TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
		public void onMunicipalityDeleted(MunicipalityDeletedEvent event) {
		}
	}

	private static class ConditionalListener extends MunicipalityDeletedEventListener {

		ConditionalListener() {
			super(mock(MunicipalityDeletionAuditRepository.class));
		}

		@Override
		@TransactionalEventListener(
				phase = TransactionPhase.BEFORE_COMMIT,
				condition = "#event != null")
		public void onMunicipalityDeleted(MunicipalityDeletedEvent event) {
		}
	}

	private static class WrongPhaseListener extends MunicipalityDeletedEventListener {

		WrongPhaseListener() {
			super(mock(MunicipalityDeletionAuditRepository.class));
		}

		@Override
		@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
		public void onMunicipalityDeleted(MunicipalityDeletedEvent event) {
		}
	}
}
