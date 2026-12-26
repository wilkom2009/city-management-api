package com.wilkom.citymanagementapi.municipality.application.command;

import com.wilkom.citymanagementapi.municipality.application.exception.InvalidMunicipalityCodeException;
import com.wilkom.citymanagementapi.municipality.application.exception.InvalidMunicipalityDeletionReasonException;
import com.wilkom.citymanagementapi.municipality.domain.Municipality;

public record MunicipalityDeletionCommand(
		String normalizedCode,
		String deletionReason,
		String suppliedIfMatch,
		String administratorIssuer,
		String administratorSubject) {

	public static final String REGISTERED_BY_MISTAKE = "REGISTERED_BY_MISTAKE";

	public MunicipalityDeletionCommand {
		try {
			normalizedCode = Municipality.normalizeCode(normalizedCode);
		} catch (IllegalArgumentException exception) {
			throw new InvalidMunicipalityCodeException();
		}
		if (!REGISTERED_BY_MISTAKE.equals(deletionReason)) {
			throw new InvalidMunicipalityDeletionReasonException();
		}
		requireNonBlank(administratorIssuer, "Administrator issuer is required");
		requireNonBlank(administratorSubject, "Administrator subject is required");
	}

	private static void requireNonBlank(String value, String message) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException(message);
		}
	}
}
