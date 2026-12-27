package com.wilkom.citymanagementapi.municipality.infrastructure.persistence;

import com.wilkom.citymanagementapi.municipality.application.service.MunicipalityDeletionDependencyOutcome;
import com.wilkom.citymanagementapi.municipality.application.service.MunicipalityDeletionDependencyVerifier;
import com.wilkom.citymanagementapi.municipality.domain.Municipality;

public final class SimulatedMunicipalityDeletionDependencyVerifier
		implements MunicipalityDeletionDependencyVerifier {

	private final MunicipalityDeletionDependencySimulatorProperties properties;

	public SimulatedMunicipalityDeletionDependencyVerifier(
			MunicipalityDeletionDependencySimulatorProperties properties) {
		if (properties == null) {
			throw new IllegalArgumentException("Dependency simulator properties are required");
		}
		if (!properties.enabled()) {
			throw new IllegalArgumentException(
					"The dependency simulator must be explicitly enabled");
		}
		this.properties = properties;
	}

	@Override
	public MunicipalityDeletionDependencyOutcome verify(String normalizedMunicipalityCode) {
		String normalizedCode = Municipality.normalizeCode(normalizedMunicipalityCode);
		return properties.outcomes().getOrDefault(normalizedCode, properties.defaultOutcome());
	}
}
