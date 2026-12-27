package com.wilkom.citymanagementapi.municipality.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.wilkom.citymanagementapi.municipality.application.service.MunicipalityDeletionDependencyOutcome;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class SimulatedMunicipalityDeletionDependencyVerifierTest {

	@Test
	void normalizesConfiguredAndRequestedCodes() {
		var properties = properties(Map.of(" ab1234 ", MunicipalityDeletionDependencyOutcome.REFERENCED));
		var verifier = new SimulatedMunicipalityDeletionDependencyVerifier(properties);

		assertEquals(MunicipalityDeletionDependencyOutcome.REFERENCED, verifier.verify(" ab1234 "));
	}

	@Test
	void rejectsDuplicateKeysAfterNormalization() {
		Map<String, MunicipalityDeletionDependencyOutcome> outcomes = new LinkedHashMap<>();
		outcomes.put("ab1234", MunicipalityDeletionDependencyOutcome.REFERENCED);
		outcomes.put(" AB1234 ", MunicipalityDeletionDependencyOutcome.UNREFERENCED);

		assertThrows(IllegalArgumentException.class,
				() -> new MunicipalityDeletionDependencySimulatorProperties(
						true, MunicipalityDeletionDependencyOutcome.UNREFERENCED, outcomes));
	}

	@Test
	void rejectsUnsupportedConfiguredOutcomesAtBindingTime() {
		contextRunner("test")
				.withPropertyValues(
						"municipality.deletion.dependency-simulator.enabled=true",
						"municipality.deletion.dependency-simulator.default-outcome=NOT_SUPPORTED")
				.run(context -> assertNotNull(context.getStartupFailure()));
	}

	@ParameterizedTest
	@ValueSource(strings = { "local", "test" })
	void registersTheSimulatorInAuthorizedProfilesWhenExplicitlyEnabled(String profile) {
		contextRunner(profile)
				.withPropertyValues(
						"municipality.deletion.dependency-simulator.enabled=true",
						"municipality.deletion.dependency-simulator.default-outcome=UNREFERENCED")
				.run(context -> {
					assertNull(context.getStartupFailure());
					assertTrue(context.containsBean(
							"simulatedMunicipalityDeletionDependencyVerifier"));
				});
	}

	@Test
	void rejectsSimulatorActivationWhenNoProfileIsActive() {
		contextRunner()
				.withPropertyValues(
						"municipality.deletion.dependency-simulator.enabled=true",
						"municipality.deletion.dependency-simulator.default-outcome=UNREFERENCED")
				.run(context -> assertNotNull(context.getStartupFailure()));
	}

	@ParameterizedTest
	@ValueSource(strings = { "unapproved", "integration" })
	void rejectsSimulatorActivationInUnauthorizedProfiles(String profile) {
		contextRunner(profile)
				.withPropertyValues(
						"municipality.deletion.dependency-simulator.enabled=true",
						"municipality.deletion.dependency-simulator.default-outcome=UNREFERENCED")
				.run(context -> assertNotNull(context.getStartupFailure()));
	}

	@ParameterizedTest
	@CsvSource({
			"local,unapproved",
			"test,unapproved",
			"local,test"
	})
	void rejectsSimulatorActivationWithConflictingProfiles(
			String firstProfile, String secondProfile) {
		contextRunner(firstProfile, secondProfile)
				.withPropertyValues(
						"municipality.deletion.dependency-simulator.enabled=true",
						"municipality.deletion.dependency-simulator.default-outcome=UNREFERENCED")
				.run(context -> assertNotNull(context.getStartupFailure()));
	}

	@ParameterizedTest
	@ValueSource(strings = { "local", "test", "unapproved" })
	void keepsTheSimulatorDisabledRegardlessOfProfile(String profile) {
		contextRunner(profile)
				.withPropertyValues(
						"municipality.deletion.dependency-simulator.enabled=false",
						"municipality.deletion.dependency-simulator.default-outcome=UNREFERENCED")
				.run(context -> {
					assertNull(context.getStartupFailure());
					assertFalse(context.containsBean(
							"simulatedMunicipalityDeletionDependencyVerifier"));
				});
	}

	@Test
	void returnsConfiguredReferencedAndUnavailableOutcomes() {
		var verifier = new SimulatedMunicipalityDeletionDependencyVerifier(properties(Map.of(
				"CD5678", MunicipalityDeletionDependencyOutcome.REFERENCED,
				"EF9012", MunicipalityDeletionDependencyOutcome.UNAVAILABLE)));

		assertEquals(MunicipalityDeletionDependencyOutcome.REFERENCED, verifier.verify("cd5678"));
		assertEquals(MunicipalityDeletionDependencyOutcome.UNAVAILABLE, verifier.verify("EF9012"));
	}

	@Test
	void defaultsToUnreferencedOnlyForEnabledSimulation() {
		var verifier = new SimulatedMunicipalityDeletionDependencyVerifier(
				properties(Map.of()));

		assertEquals(MunicipalityDeletionDependencyOutcome.UNREFERENCED, verifier.verify("GH3456"));
	}

	private ApplicationContextRunner contextRunner(String... profiles) {
		return new ApplicationContextRunner()
				.withInitializer(context -> context.getEnvironment().setActiveProfiles(profiles))
				.withUserConfiguration(MunicipalityDeletionDependencySimulatorConfiguration.class);
	}

	private MunicipalityDeletionDependencySimulatorProperties properties(
			Map<String, MunicipalityDeletionDependencyOutcome> outcomes) {
		return new MunicipalityDeletionDependencySimulatorProperties(
				true, MunicipalityDeletionDependencyOutcome.UNREFERENCED, outcomes);
	}
}
