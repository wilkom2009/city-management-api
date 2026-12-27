package com.wilkom.citymanagementapi.municipality.application.service;

public interface MunicipalityDeletionDependencyVerifier {

	MunicipalityDeletionDependencyOutcome verify(String normalizedMunicipalityCode);
}
