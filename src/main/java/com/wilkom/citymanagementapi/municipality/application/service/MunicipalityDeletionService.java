package com.wilkom.citymanagementapi.municipality.application.service;

import com.wilkom.citymanagementapi.municipality.application.command.MunicipalityDeletionCommand;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityDependencyCheckUnavailableException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityInUseException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityNotFoundException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityVersionMismatchException;
import com.wilkom.citymanagementapi.municipality.domain.MunicipalityDeletedEvent;
import com.wilkom.citymanagementapi.municipality.domain.MunicipalityEtag;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityEntity;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityRepository;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MunicipalityDeletionService {

	private final DeletionTransaction deletionTransaction;

	public void delete(MunicipalityDeletionCommand command) {
		try {
			deletionTransaction.delete(command);
		} catch (OptimisticLockingFailureException exception) {
			if (deletionTransaction.exists(command.normalizedCode())) {
				throw new MunicipalityVersionMismatchException();
			}
			throw new MunicipalityNotFoundException();
		}
	}

	@Component
	@RequiredArgsConstructor
	static class DeletionTransaction {

		private final MunicipalityRepository municipalityRepository;
		private final MunicipalityIfMatchParser ifMatchParser;
		private final ObjectProvider<MunicipalityDeletionDependencyVerifier> verifierProvider;
		private final ApplicationEventPublisher eventPublisher;
		private final Clock clock;

		@Transactional
		public void delete(MunicipalityDeletionCommand command) {
			MunicipalityEntity municipality = municipalityRepository
					.findByCode(command.normalizedCode())
					.orElseThrow(MunicipalityNotFoundException::new);
			String suppliedIfMatch = ifMatchParser.parse(command.suppliedIfMatch());
			verifyEligible(command);
			String currentEtag = new MunicipalityEtag(
					municipality.getId(), municipality.getVersion()).value();
			if (!currentEtag.equals(suppliedIfMatch)) {
				throw new MunicipalityVersionMismatchException();
			}

			municipalityRepository.delete(municipality);
			eventPublisher.publishEvent(new MunicipalityDeletedEvent(
					municipality.getId(),
					municipality.getCode(),
					municipality.getName(),
					command.administratorIssuer(),
					command.administratorSubject(),
					command.deletionReason(),
					Instant.now(clock)));
		}

		@Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
		public boolean exists(String normalizedCode) {
			return municipalityRepository.findByCode(normalizedCode).isPresent();
		}

		void verifyEligible(MunicipalityDeletionCommand command) {
			MunicipalityDeletionDependencyVerifier verifier = verifierProvider.getIfAvailable();
			if (verifier == null) {
				throw new MunicipalityDependencyCheckUnavailableException();
			}

			MunicipalityDeletionDependencyOutcome outcome;
			try {
				outcome = verifier.verify(command.normalizedCode());
			} catch (RuntimeException exception) {
				throw new MunicipalityDependencyCheckUnavailableException(exception);
			}
			if (outcome == null || outcome == MunicipalityDeletionDependencyOutcome.UNAVAILABLE) {
				throw new MunicipalityDependencyCheckUnavailableException();
			}
			if (outcome == MunicipalityDeletionDependencyOutcome.REFERENCED) {
				throw new MunicipalityInUseException();
			}
		}
	}
}
