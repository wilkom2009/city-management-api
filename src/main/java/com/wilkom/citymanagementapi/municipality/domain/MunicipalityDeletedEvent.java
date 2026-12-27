package com.wilkom.citymanagementapi.municipality.domain;

import java.time.Instant;
import java.util.UUID;

public record MunicipalityDeletedEvent(
		UUID municipalityId,
		String municipalityCode,
		String municipalityName,
		String administratorIssuer,
		String administratorSubject,
		String deletionReason,
		Instant deletionTimestamp) {

	public static final String REGISTERED_BY_MISTAKE = "REGISTERED_BY_MISTAKE";

	public MunicipalityDeletedEvent {
		if (municipalityId == null) {
			throw new IllegalArgumentException("Municipality id is required");
		}
		municipalityCode = Municipality.normalizeCode(municipalityCode);
		if (!Municipality.isValidName(municipalityName)) {
			throw new IllegalArgumentException("Municipality name is required");
		}
		municipalityName = municipalityName.strip();
		requireNonBlank(administratorIssuer, "Administrator issuer is required");
		requireNonBlank(administratorSubject, "Administrator subject is required");
		if (!REGISTERED_BY_MISTAKE.equals(deletionReason)) {
			throw new IllegalArgumentException("Deletion reason is invalid");
		}
		if (deletionTimestamp == null) {
			throw new IllegalArgumentException("Deletion timestamp is required");
		}
	}

	private static void requireNonBlank(String value, String message) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException(message);
		}
	}
}
