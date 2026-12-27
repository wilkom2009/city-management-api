package com.wilkom.citymanagementapi.municipality.infrastructure.persistence;

import com.wilkom.citymanagementapi.municipality.application.service.MunicipalityDeletionDependencyVerifier;
import java.util.Set;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(
		prefix = "municipality.deletion.dependency-simulator",
		name = "enabled",
		havingValue = "true")
@EnableConfigurationProperties(MunicipalityDeletionDependencySimulatorProperties.class)
public class MunicipalityDeletionDependencySimulatorConfiguration {

	private static final Set<String> AUTHORIZED_PROFILES = Set.of("local", "test");

	@Bean
	MunicipalityDeletionDependencyVerifier simulatedMunicipalityDeletionDependencyVerifier(
			MunicipalityDeletionDependencySimulatorProperties properties,
			Environment environment) {
		String[] activeProfiles = environment.getActiveProfiles();
		if (activeProfiles.length != 1 || !AUTHORIZED_PROFILES.contains(activeProfiles[0])) {
			throw new IllegalStateException(
					"Dependency simulator requires exactly one authorized active profile");
		}
		return new SimulatedMunicipalityDeletionDependencyVerifier(properties);
	}
}
