package com.wilkom.citymanagementapi.municipality.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import org.junit.jupiter.api.Test;

@ResourceLock(Resources.LOCALE)
class MunicipalityValidationTest {

	@Test
	void normalizesAValidCode() {
		assertEquals("AB1234", Municipality.normalizeCode("  ab1234  "));
	}

	@Test
	void normalizesCodesWithLocaleRoot() {
		Locale originalLocale = Locale.getDefault();
		try {
			Locale.setDefault(Locale.forLanguageTag("tr"));
			assertEquals("ABCI23", Municipality.normalizeCode("abci23"));
		} finally {
			Locale.setDefault(originalLocale);
		}
	}

	@Test
	void rejectsInvalidCodesDuringNormalization() {
		assertThrows(IllegalArgumentException.class, () -> Municipality.normalizeCode(null));
		assertThrows(IllegalArgumentException.class, () -> Municipality.normalizeCode(""));
		assertThrows(IllegalArgumentException.class, () -> Municipality.normalizeCode("   "));
		assertThrows(IllegalArgumentException.class, () -> Municipality.normalizeCode("ABC12"));
		assertThrows(IllegalArgumentException.class,
				() -> Municipality.normalizeCode("ABC12345678"));
		assertThrows(IllegalArgumentException.class,
				() -> Municipality.normalizeCode("ABC 123"));
		assertThrows(IllegalArgumentException.class,
				() -> Municipality.normalizeCode("ABC-123"));
		assertThrows(IllegalArgumentException.class,
				() -> Municipality.normalizeCode("ÅBC123"));
	}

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

	@Test
	void acceptsOnlyTheApprovedNameCharactersAndPreservesCase() {
		Municipality municipality = Municipality.create(
				UUID.randomUUID(), "AB1234", "  \u2003Saïnte O'Neil-Marie\u2003  ");

		assertEquals("Saïnte O'Neil-Marie", municipality.name());
	}

	@Test
	void countsNameLengthInUnicodeCodePointsAtBothBoundaries() {
		String supplementaryLetter = "\uD801\uDC00";
		String maxLengthName = "A".repeat(149) + supplementaryLetter;

		assertEquals(supplementaryLetter + "A",
				Municipality.create(UUID.randomUUID(), "AB1234", supplementaryLetter + "A").name());
		String acceptedMaxLengthName = Municipality.create(
				UUID.randomUUID(), "CD1234", maxLengthName).name();
		assertEquals(150, acceptedMaxLengthName.codePointCount(0, acceptedMaxLengthName.length()));
		assertThrows(IllegalArgumentException.class,
				() -> Municipality.create(UUID.randomUUID(), "GH1234", "A"));
		assertThrows(IllegalArgumentException.class,
				() -> Municipality.create(UUID.randomUUID(), "EF1234", "A".repeat(151)));
		assertThrows(IllegalArgumentException.class,
				() -> Municipality.create(UUID.randomUUID(), "IJ1234", "Town 1"));
	}

	@Test
	void rejectsDecomposedMarksCurlyApostrophesAndNonAsciiDashesInNames() {
		assertThrows(IllegalArgumentException.class,
				() -> Municipality.create(UUID.randomUUID(), "AB1234", "Cafe\u0301"));
		assertThrows(IllegalArgumentException.class,
				() -> Municipality.create(UUID.randomUUID(), "CD1234", "O\u2019Neil"));
		assertThrows(IllegalArgumentException.class,
				() -> Municipality.create(UUID.randomUUID(), "EF1234", "Sainte\u2013Marie"));
	}
}
