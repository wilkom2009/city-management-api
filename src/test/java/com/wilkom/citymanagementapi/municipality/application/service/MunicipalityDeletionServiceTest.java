package com.wilkom.citymanagementapi.municipality.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.wilkom.citymanagementapi.municipality.application.command.MunicipalityDeletionCommand;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityDependencyCheckUnavailableException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityNotFoundException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityVersionMismatchException;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityEntity;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

class MunicipalityDeletionServiceTest {

	private static final String VALID_IF_MATCH = "\"123e4567-e89b-12d3-a456-426614174000:0\"";
	private MunicipalityRepository municipalityRepository;
	private MunicipalityDeletionService deletionService;

	@BeforeEach
	void setUp() {
		municipalityRepository = mock(MunicipalityRepository.class);
		deletionService = new MunicipalityDeletionService(
				new MunicipalityDeletionService.DeletionTransaction(municipalityRepository));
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
	void doesNotExposePhysicalDeletionBeforeMandatorySafeguardsAreAvailable() {
		MunicipalityEntity municipality = new MunicipalityEntity(
				UUID.fromString("123e4567-e89b-12d3-a456-426614174000"),
				"AB1234",
				"Sainte-Marie");
		when(municipalityRepository.findByCode("AB1234"))
				.thenReturn(Optional.of(municipality));

		assertThrows(MunicipalityDependencyCheckUnavailableException.class,
				() -> deletionService.delete(validCommand("AB1234")));

		verify(municipalityRepository).findByCode("AB1234");
		verify(municipalityRepository, never()).delete(municipality);
		verify(municipalityRepository, never()).deleteById(municipality.getId());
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
		return new MunicipalityDeletionCommand(
				code,
				"REGISTERED_BY_MISTAKE",
				VALID_IF_MATCH,
				"https://issuer.example.test",
				"admin-123");
	}
}
