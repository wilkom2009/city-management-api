package com.wilkom.citymanagementapi.municipality.domain;

import java.util.Locale;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

import com.wilkom.citymanagementapi.municipality.domain.exception.MunicipalityValidationException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MunicipalityTest {

	@Test
	void validCodeAndNameAreTrimmedAndNormalized() {
		Municipality municipality = Municipality.create("  ab12cd  ", "  São José  ");

		assertEquals("AB12CD", municipality.code());
		assertEquals("São José", municipality.name());
	}

	@Test
	@ResourceLock(Resources.LOCALE)
	void codeNormalizationIsIndependentOfDefaultLocale() {
		Locale originalLocale = Locale.getDefault();
		try {
			Locale.setDefault(Locale.forLanguageTag("tr-TR"));

			Municipality municipality = Municipality.create("abc1id", "Valid name");

			assertEquals("ABC1ID", municipality.code());
		} finally {
			Locale.setDefault(originalLocale);
		}
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = {" ", "\t\n"})
	void nullMissingOrBlankCodeIsRejected(String code) {
		assertThrows(MunicipalityValidationException.class, () -> Municipality.create(code, "Valid name"));
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"ABC12",
			"ABC123456789",
			"ABC 12",
			"ABC-12",
			"ÁBC123"
	})
	void malformedCodeIsRejected(String code) {
		assertThrows(MunicipalityValidationException.class, () -> Municipality.create(code, "Valid name"));
	}

	@ParameterizedTest
	@ValueSource(strings = {"ABC123", "ABC1234", "ABC12345", "ABC123456", "ABC1234567"})
	void codeAtEveryAcceptedLengthIsNormalized(String code) {
		Municipality municipality = Municipality.create("  " + code.toLowerCase(Locale.ROOT) + "  ", "Valid name");

		assertEquals(code, municipality.code());
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = {" ", "\t\n"})
	void nullMissingOrBlankNameIsRejected(String name) {
		assertThrows(MunicipalityValidationException.class, () -> Municipality.create("ABC123", name));
	}

	@Test
	void nameAtMinimumLengthIsAccepted() {
		Municipality municipality = Municipality.create("ABC123", "Ab");

		assertEquals("Ab", municipality.name());
	}

	@Test
	void nameBelowMinimumLengthIsRejected() {
		assertThrows(MunicipalityValidationException.class, () -> Municipality.create("ABC123", "A"));
	}

	@Test
	void nameAtMaximumLengthIsAccepted() {
		String name = "A".repeat(150);

		Municipality municipality = Municipality.create("ABC123", name);

		assertEquals(name, municipality.name());
	}

	@Test
	void nameOverMaximumLengthIsRejected() {
		String name = "A".repeat(151);

		assertThrows(MunicipalityValidationException.class, () -> Municipality.create("ABC123", name));
	}

	@Test
	void approvedUnicodeNameCharactersAreAcceptedAndCaseIsPreserved() {
		Municipality municipality = Municipality.create("ABC123", "  São José-D'Ávila  ");

		assertEquals("São José-D'Ávila", municipality.name());
	}

	@ParameterizedTest
	@ValueSource(strings = {"São2", "São!", "São_", "São@"})
	void nameWithCharactersOutsideApprovedSetIsRejected(String name) {
		assertThrows(MunicipalityValidationException.class, () -> Municipality.create("ABC123", name));
	}

	@Test
	void duplicateNamesRemainAllowed() {
		Municipality first = Municipality.create("ABC123", "Springfield");
		Municipality second = Municipality.create("XYZ789", "Springfield");

		assertEquals(first.name(), second.name());
	}
}
