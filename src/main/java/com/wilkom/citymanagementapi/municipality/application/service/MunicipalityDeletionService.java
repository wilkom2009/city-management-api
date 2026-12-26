package com.wilkom.citymanagementapi.municipality.application.service;

import com.wilkom.citymanagementapi.municipality.application.command.MunicipalityDeletionCommand;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityDependencyCheckUnavailableException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityNotFoundException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityVersionMismatchException;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityEntity;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityRepository;
import lombok.RequiredArgsConstructor;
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

		@Transactional
		public void delete(MunicipalityDeletionCommand command) {
			MunicipalityEntity municipality = municipalityRepository
					.findByCode(command.normalizedCode())
					.orElseThrow(MunicipalityNotFoundException::new);
			verifyEligible(municipality, command);
			municipalityRepository.delete(municipality);
			municipalityRepository.flush();
		}

		@Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
		public boolean exists(String normalizedCode) {
			return municipalityRepository.findByCode(normalizedCode).isPresent();
		}

		@SuppressWarnings("unused")
		void verifyEligible(
				MunicipalityEntity municipality, MunicipalityDeletionCommand command) {
			throw new MunicipalityDependencyCheckUnavailableException();
		}
	}
}
