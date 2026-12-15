package com.wilkom.citymanagementapi.municipality.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MunicipalityValidationTest {

	@Test
	void trimsAndUppercasesAnAsciiCode() {
		Municipality municipality = Municipality.create(UUID.randomUUID(), "  ab1234  ", "  Sainte-Marie  ");

		assertEquals("AB1234", municipality.code());
		assertEquals("Sainte-Marie", municipality.name());
	}

	@Test
	void acceptsBothInclusiveCodeLengthBoundaries() {
		assertEquals("ABC123", Municipality.create(UUID.randomUUID(), "ABC123", "Valid").code());
		assertEquals("ABCDEFGHIJ",
				Municipality.create(UUID.randomUUID(), "ABCDEFGHIJ", "Valid").code());
	}

	@Test
	void normalizesCodesIndependentlyOfTheDefaultLocale() {
		Locale originalLocale = Locale.getDefault();
		try {
			Locale.setDefault(Locale.forLanguageTag("tr"));
			assertEquals("ABCI23", Municipality.create(UUID.randomUUID(), "abci23", "Valid").code());
		} finally {
			Locale.setDefault(originalLocale);
		}
	}

	@Test
	void rejectsCodesOutsideTheApprovedAsciiBoundary() {
		assertThrows(IllegalArgumentException.class,
				() -> Municipality.create(UUID.randomUUID(), "ABC12", "Valid"));
		assertThrows(IllegalArgumentException.class,
				() -> Municipality.create(UUID.randomUUID(), "ABC12345678", "Valid"));
		assertThrows(IllegalArgumentException.class,
				() -> Municipality.create(UUID.randomUUID(), "ABC 123", "Valid"));
		assertThrows(IllegalArgumentException.class,
				() -> Municipality.create(UUID.randomUUID(), "ABC-123", "Valid"));
		assertThrows(IllegalArgumentException.class,
				() -> Municipality.create(UUID.randomUUID(), "ÅBC123", "Valid"));
		assertThrows(IllegalArgumentException.class,
				() -> Municipality.create(UUID.randomUUID(), "ＡBC123", "Valid"));
	}
}
