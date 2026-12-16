package com.wilkom.citymanagementapi.municipality.api.request;

import jakarta.validation.constraints.NotNull;

@ValidMunicipalityRegistration
public record MunicipalityRegistrationRequest(
		@NotNull
		String code,
		@NotNull
		String name) {
}
