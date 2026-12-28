package com.wilkom.citymanagementapi.municipality.application.service;

import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;

public record MunicipalityDeletionActor(String issuer, String subject) {

	public MunicipalityDeletionActor {
		issuer = requireNonBlank(issuer);
		subject = requireNonBlank(subject);
	}

	public static MunicipalityDeletionActor from(Jwt principal) {
		if (principal == null) {
			throw new AuthenticationCredentialsNotFoundException("Validated JWT is required");
		}
		return new MunicipalityDeletionActor(
				principal.getClaimAsString(JwtClaimNames.ISS),
				principal.getSubject());
	}

	private static String requireNonBlank(String value) {
		if (value == null || value.isBlank()) {
			throw new AuthenticationCredentialsNotFoundException(
					"JWT issuer and subject are required");
		}
		return value;
	}
}
