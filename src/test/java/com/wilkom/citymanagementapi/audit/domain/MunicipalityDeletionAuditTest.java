package com.wilkom.citymanagementapi.audit.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MunicipalityDeletionAuditTest {

	private static final String SUPPLEMENTARY_LETTER = "\uD801\uDC00";

	@Test
	void acceptsNameAt150UnicodeCodePoints() {
		String name = "A".repeat(149) + SUPPLEMENTARY_LETTER;

		MunicipalityDeletionAudit audit = audit(name);

		assertEquals(150, audit.municipalityName().codePointCount(
				0, audit.municipalityName().length()));
	}

	@Test
	void rejectsNameAt151UnicodeCodePoints() {
		String name = "A".repeat(150) + SUPPLEMENTARY_LETTER;

		assertThrows(IllegalArgumentException.class, () -> audit(name));
	}

	private MunicipalityDeletionAudit audit(String name) {
		return new MunicipalityDeletionAudit(
				UUID.randomUUID(),
				UUID.randomUUID(),
				"AB1234",
				name,
				"https://issuer.example.test",
				"administrator-123",
				"REGISTERED_BY_MISTAKE",
				Instant.parse("2026-12-27T12:30:00Z"));
	}
}
