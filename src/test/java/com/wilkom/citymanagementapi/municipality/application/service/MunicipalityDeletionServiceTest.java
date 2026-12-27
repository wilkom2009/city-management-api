package com.wilkom.citymanagementapi.municipality.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.wilkom.citymanagementapi.municipality.application.command.MunicipalityDeletionCommand;
import com.wilkom.citymanagementapi.municipality.application.exception.InvalidIfMatchException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityDependencyCheckUnavailableException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityInUseException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityNotFoundException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityVersionMismatchException;
import com.wilkom.citymanagementapi.municipality.application.exception.PreconditionRequiredException;
import com.wilkom.citymanagementapi.municipality.domain.MunicipalityDeletedEvent;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityEntity;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

class MunicipalityDeletionServiceTest {

	private static final String VALID_IF_MATCH = "\"123e4567-e89b-12d3-a456-426614174000:0\"";
	private MunicipalityRepository municipalityRepository;
	private MunicipalityDeletionService deletionService;
	private ObjectProvider<MunicipalityDeletionDependencyVerifier> verifierProvider;
	private MunicipalityDeletionDependencyVerifier verifier;
	private ApplicationEventPublisher eventPublisher;

	@BeforeEach
	void setUp() {
		municipalityRepository = mock(MunicipalityRepository.class);
		verifierProvider = mock(ObjectProvider.class);
		verifier = mock(MunicipalityDeletionDependencyVerifier.class);
		eventPublisher = mock(ApplicationEventPublisher.class);
		when(verifierProvider.getIfAvailable()).thenReturn(verifier);
		when(verifier.verify(anyString()))
				.thenReturn(MunicipalityDeletionDependencyOutcome.UNREFERENCED);
		deletionService = new MunicipalityDeletionService(
				new MunicipalityDeletionService.DeletionTransaction(
						municipalityRepository,
						new MunicipalityIfMatchParser(),
						verifierProvider,
						eventPublisher,
						Clock.fixed(Instant.parse("2026-12-27T12:30:00Z"), ZoneOffset.UTC)));
	}

	@Test
	void normalizesTheBusinessCodeBeforeLookup() {
		when(municipalityRepository.findByCode("AB1234")).thenReturn(Optional.empty());

		assertThrows(MunicipalityNotFoundException.class,
				() -> deletionService.delete(validCommand("  ab1234  ")));

		verify(municipalityRepository).findByCode("AB1234");
		verify(municipalityRepository, never()).delete(any(MunicipalityEntity.class));
	}

	@Test
	void reportsAnUnknownOrPreviouslyDeletedCodeWithoutAutomaticRetry() {
		when(municipalityRepository.findByCode("ZZ9999")).thenReturn(Optional.empty());

		assertThrows(MunicipalityNotFoundException.class,
				() -> deletionService.delete(validCommand("ZZ9999")));

		verify(municipalityRepository).findByCode("ZZ9999");
		verifyNoMoreInteractions(municipalityRepository);
	}

	@Test
	void deletesAndPublishesTheCompleteSnapshotAfterAllSafeguardsPass() {
		MunicipalityEntity municipality = existingMunicipality();
		when(municipalityRepository.findByCode("AB1234"))
				.thenReturn(Optional.of(municipality));
		when(municipality.getCode()).thenReturn("AB1234");
		when(municipality.getName()).thenReturn("Sainte-Marie");

		deletionService.delete(validCommand("AB1234"));

		verify(municipalityRepository).findByCode("AB1234");
		verify(municipalityRepository).delete(municipality);
		ArgumentCaptor<MunicipalityDeletedEvent> eventCaptor =
				ArgumentCaptor.forClass(MunicipalityDeletedEvent.class);
		verify(eventPublisher).publishEvent(eventCaptor.capture());
		MunicipalityDeletedEvent event = eventCaptor.getValue();
		assertEquals(municipality.getId(), event.municipalityId());
		assertEquals("AB1234", event.municipalityCode());
		assertEquals("Sainte-Marie", event.municipalityName());
		assertEquals("https://issuer.example.test", event.administratorIssuer());
		assertEquals("admin-123", event.administratorSubject());
		assertEquals("REGISTERED_BY_MISTAKE", event.deletionReason());
		assertEquals(Instant.parse("2026-12-27T12:30:00Z"), event.deletionTimestamp());
	}

	@Test
	void checksExistenceBeforeARequiredPrecondition() {
		when(municipalityRepository.findByCode("ZZ9999")).thenReturn(Optional.empty());

		assertThrows(MunicipalityNotFoundException.class, () -> deletionService.delete(
				command("ZZ9999", null)));

		verify(verifierProvider, never()).getIfAvailable();
	}

	@Test
	void reportsMissingIfMatchBeforeCheckingDependencyAvailability() {
		givenMunicipality();

		assertThrows(PreconditionRequiredException.class,
				() -> deletionService.delete(command("AB1234", null)));

		verify(verifierProvider, never()).getIfAvailable();
	}

	@ParameterizedTest
	@ValueSource(strings = { "", " ", "*", "not-an-etag", "\"one\", \"two\"" })
	void rejectsMalformedWildcardOrMultipleIfMatchValuesBeforeDependencyCheck(String ifMatch) {
		givenMunicipality();

		assertThrows(InvalidIfMatchException.class,
				() -> deletionService.delete(command("AB1234", ifMatch)));

		verify(verifierProvider, never()).getIfAvailable();
	}

	@Test
	void checksDependencyAvailabilityBeforeComparingAStaleEtag() {
		givenMunicipality();
		when(verifier.verify("AB1234"))
				.thenReturn(MunicipalityDeletionDependencyOutcome.UNAVAILABLE);

		assertThrows(MunicipalityDependencyCheckUnavailableException.class,
				() -> deletionService.delete(command("AB1234", "\"stale\"")));
	}

	@Test
	void rejectsAReferencedMunicipalityBeforeComparingAStaleEtag() {
		givenMunicipality();
		when(verifier.verify("AB1234"))
				.thenReturn(MunicipalityDeletionDependencyOutcome.REFERENCED);

		assertThrows(MunicipalityInUseException.class,
				() -> deletionService.delete(command("AB1234", "\"stale\"")));
	}

	@ParameterizedTest
	@MethodSource("weakEtagFailureOutcomes")
	void preservesDependencyFailurePrecedenceForWeakEtags(
			MunicipalityDeletionDependencyOutcome outcome,
			Class<? extends RuntimeException> expectedFailure) {
		givenMunicipality();
		when(verifier.verify("AB1234")).thenReturn(outcome);

		assertThrows(expectedFailure,
				() -> deletionService.delete(command("AB1234", "W/" + VALID_IF_MATCH)));

		verify(verifier, times(1)).verify("AB1234");
		verify(municipalityRepository, never()).delete(any(MunicipalityEntity.class));
		verify(municipalityRepository, never()).deleteById(any());
		verify(municipalityRepository, never()).flush();
	}

	@Test
	void reportsAStaleStrongEtagAsMismatchAfterDependencyVerification() {
		givenMunicipality();

		assertThrows(MunicipalityVersionMismatchException.class,
				() -> deletionService.delete(command("AB1234", "\"stale\"")));

		verify(verifier).verify("AB1234");
		verify(municipalityRepository, never()).delete(any(MunicipalityEntity.class));
	}

	@Test
	void failsClosedWhenTheVerifierIsMissingOrThrows() {
		givenMunicipality();
		when(verifierProvider.getIfAvailable()).thenReturn(null);

		assertThrows(MunicipalityDependencyCheckUnavailableException.class,
				() -> deletionService.delete(validCommand("AB1234")));

		when(verifierProvider.getIfAvailable()).thenReturn(verifier);
		doThrow(new IllegalStateException("private verifier detail"))
				.when(verifier).verify("AB1234");

		MunicipalityDependencyCheckUnavailableException failure = assertThrows(
				MunicipalityDependencyCheckUnavailableException.class,
				() -> deletionService.delete(validCommand("AB1234")));
		assertNotNull(failure.getCause());
		assertEquals("private verifier detail", failure.getCause().getMessage());
		verify(municipalityRepository, never()).delete(any(MunicipalityEntity.class));
	}

	@Test
	void commandRetainsTheValidatedActorAndOpaquePrecondition() {
		MunicipalityDeletionCommand command = validCommand("ab1234");

		assertEquals("AB1234", command.normalizedCode());
		assertEquals("REGISTERED_BY_MISTAKE", command.deletionReason());
		assertEquals(VALID_IF_MATCH, command.suppliedIfMatch());
		assertEquals("https://issuer.example.test", command.administratorIssuer());
		assertEquals("admin-123", command.administratorSubject());
	}

	@Test
	void classifiesAnOptimisticLoserAsNotFoundAfterAnotherDeletionCommits() {
		MunicipalityDeletionService.DeletionTransaction transaction =
				mock(MunicipalityDeletionService.DeletionTransaction.class);
		MunicipalityDeletionService service = new MunicipalityDeletionService(transaction);
		MunicipalityDeletionCommand command = validCommand("AB1234");
		doThrow(new OptimisticLockingFailureException("stale delete"))
				.when(transaction).delete(command);
		when(transaction.exists("AB1234")).thenReturn(false);

		assertThrows(MunicipalityNotFoundException.class, () -> service.delete(command));

		verify(transaction, times(1)).delete(command);
		verify(transaction, times(1)).exists("AB1234");
		verify(municipalityRepository, never()).delete(any(MunicipalityEntity.class));
	}

	@Test
	void classifiesAnOptimisticLoserAsVersionMismatchWhileTheMunicipalityStillExists() {
		MunicipalityDeletionService.DeletionTransaction transaction =
				mock(MunicipalityDeletionService.DeletionTransaction.class);
		MunicipalityDeletionService service = new MunicipalityDeletionService(transaction);
		MunicipalityDeletionCommand command = validCommand("AB1234");
		doThrow(new OptimisticLockingFailureException("stale delete"))
				.when(transaction).delete(command);
		when(transaction.exists("AB1234")).thenReturn(true);

		assertThrows(MunicipalityVersionMismatchException.class,
				() -> service.delete(command));

		verify(transaction, times(1)).delete(command);
		verify(transaction, times(1)).exists("AB1234");
	}

	@Test
	void postRollbackExistenceClassificationUsesASeparateReadOnlyTransaction()
			throws Exception {
		Transactional transactional = MunicipalityDeletionService.DeletionTransaction.class
				.getMethod("exists", String.class)
				.getAnnotation(Transactional.class);

		assertEquals(Propagation.REQUIRES_NEW, transactional.propagation());
		assertTrue(transactional.readOnly());
	}

	private MunicipalityDeletionCommand validCommand(String code) {
		return command(code, VALID_IF_MATCH);
	}

	private MunicipalityDeletionCommand command(String code, String ifMatch) {
		return new MunicipalityDeletionCommand(
				code, "REGISTERED_BY_MISTAKE", ifMatch,
				"https://issuer.example.test", "admin-123");
	}

	private MunicipalityEntity existingMunicipality() {
		MunicipalityEntity municipality = mock(MunicipalityEntity.class);
		when(municipality.getId())
				.thenReturn(UUID.fromString("123e4567-e89b-12d3-a456-426614174000"));
		when(municipality.getVersion()).thenReturn(0L);
		return municipality;
	}

	private void givenMunicipality() {
		MunicipalityEntity municipality = existingMunicipality();
		when(municipalityRepository.findByCode("AB1234"))
				.thenReturn(Optional.of(municipality));
	}

	private static Stream<Arguments> weakEtagFailureOutcomes() {
		return Stream.of(
				Arguments.of(
						MunicipalityDeletionDependencyOutcome.UNAVAILABLE,
						MunicipalityDependencyCheckUnavailableException.class),
				Arguments.of(
						MunicipalityDeletionDependencyOutcome.REFERENCED,
						MunicipalityInUseException.class),
				Arguments.of(
						MunicipalityDeletionDependencyOutcome.UNREFERENCED,
						MunicipalityVersionMismatchException.class));
	}
}
