package com.wilkom.citymanagementapi.municipality.infrastructure.persistence;

import com.wilkom.citymanagementapi.municipality.application.service.MunicipalityDeletionDependencyOutcome;
import com.wilkom.citymanagementapi.municipality.domain.Municipality;
import jakarta.validation.constraints.NotNull;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "municipality.deletion.dependency-simulator")
public record MunicipalityDeletionDependencySimulatorProperties(
		boolean enabled,
		@NotNull MunicipalityDeletionDependencyOutcome defaultOutcome,
		@NotNull @DefaultValue Map<String, MunicipalityDeletionDependencyOutcome> outcomes) {

	public MunicipalityDeletionDependencySimulatorProperties {
		if (defaultOutcome == null) {
			throw new IllegalArgumentException("A default dependency outcome is required");
		}
		Map<String, MunicipalityDeletionDependencyOutcome> normalizedOutcomes =
				new LinkedHashMap<>();
		(outcomes == null ? Map.<String, MunicipalityDeletionDependencyOutcome>of() : outcomes)
				.forEach((code, outcome) -> {
					String normalizedCode = Municipality.normalizeCode(code);
					if (outcome == null) {
						throw new IllegalArgumentException(
								"A dependency outcome is required for " + normalizedCode);
					}
					if (normalizedOutcomes.putIfAbsent(normalizedCode, outcome) != null) {
						throw new IllegalArgumentException(
								"Duplicate normalized municipality dependency outcome: "
										+ normalizedCode);
					}
				});
		outcomes = Map.copyOf(normalizedOutcomes);
	}
}
