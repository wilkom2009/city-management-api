package com.wilkom.citymanagementapi.municipality.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MunicipalityEtagTest {

	private static final UUID MUNICIPALITY_ID =
			UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

	@Test
	void formatsUuidAndVersionAsAQuotedStrongValidator() {
		MunicipalityEtag etag = new MunicipalityEtag(MUNICIPALITY_ID, 7L);

		assertEquals("\"123e4567-e89b-12d3-a456-426614174000:7\"", etag.value());
	}

	@Test
	void formatsTheVersionIndependentlyOfTheJvmFormattingLocale() {
		Locale originalLocale = Locale.getDefault();
		try {
			Locale.setDefault(Locale.forLanguageTag("ar-EG"));

			assertEquals(
					"\"123e4567-e89b-12d3-a456-426614174000:7\"",
					new MunicipalityEtag(MUNICIPALITY_ID, 7L).value());
		} finally {
			Locale.setDefault(originalLocale);
		}
	}

	@Test
	void producesTheSameValidatorForTheSamePersistedRepresentation() {
		assertEquals(
				new MunicipalityEtag(MUNICIPALITY_ID, 7L).value(),
				new MunicipalityEtag(MUNICIPALITY_ID, 7L).value());
	}

	@Test
	void changesWhenVersionOrMunicipalityIdentityChanges() {
		assertNotEquals(
				new MunicipalityEtag(MUNICIPALITY_ID, 7L).value(),
				new MunicipalityEtag(MUNICIPALITY_ID, 8L).value());
		assertNotEquals(
				new MunicipalityEtag(MUNICIPALITY_ID, 7L).value(),
				new MunicipalityEtag(UUID.randomUUID(), 7L).value());
	}

	@Test
	void rejectsMissingIdentifierOrVersion() {
		assertThrows(IllegalArgumentException.class, () -> new MunicipalityEtag(null, 7L));
		assertThrows(IllegalArgumentException.class, () -> new MunicipalityEtag(MUNICIPALITY_ID, null));
	}
}
