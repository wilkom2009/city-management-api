package com.wilkom.citymanagementapi.audit.domain;

import java.time.Instant;
import java.util.UUID;
import java.util.regex.Pattern;

public record MunicipalityDeletionAudit(
		UUID id,
		UUID municipalityId,
		String municipalityCode,
		String municipalityName,
		String administratorIssuer,
		String administratorSubject,
		String deletionReason,
		Instant deletedAt) {

	private static final Pattern MUNICIPALITY_CODE =
			Pattern.compile("[A-Z0-9]{6,10}");
	private static final String REGISTERED_BY_MISTAKE = "REGISTERED_BY_MISTAKE";

	public MunicipalityDeletionAudit {
		requireValue(id, "Audit id is required");
		requireValue(municipalityId, "Municipality id is required");
		if (municipalityCode == null
				|| !MUNICIPALITY_CODE.matcher(municipalityCode).matches()) {
			throw new IllegalArgumentException("Municipality code is invalid");
		}
		if (municipalityName == null) {
			throw new IllegalArgumentException("Municipality name is required");
		}
		municipalityName = municipalityName.strip();
		int nameLength = municipalityName.codePointCount(0, municipalityName.length());
		if (nameLength < 2 || nameLength > 150) {
			throw new IllegalArgumentException("Municipality name is invalid");
		}
		requireNonBlank(administratorIssuer, "Administrator issuer is required");
		requireNonBlank(administratorSubject, "Administrator subject is required");
		if (!REGISTERED_BY_MISTAKE.equals(deletionReason)) {
			throw new IllegalArgumentException("Deletion reason is invalid");
		}
		requireValue(deletedAt, "Deletion timestamp is required");
	}

	private static void requireValue(Object value, String message) {
		if (value == null) {
			throw new IllegalArgumentException(message);
		}
	}

	private static void requireNonBlank(String value, String message) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException(message);
		}
	}
}
