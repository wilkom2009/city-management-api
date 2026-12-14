package com.wilkom.citymanagementapi.municipality.domain;

import java.util.Locale;

import com.wilkom.citymanagementapi.municipality.domain.exception.MunicipalityValidationException;

public record Municipality(String code, String name) {

	private static final int CODE_MIN_LENGTH = 6;
	private static final int CODE_MAX_LENGTH = 10;

	public Municipality {
		code = normalizeCode(code);
		name = normalizeName(name);
	}

	public static Municipality create(String code, String name) {
		return new Municipality(code, name);
	}

	private static String normalizeCode(String code) {
		if (code == null) {
			throw new MunicipalityValidationException("Municipality code is required");
		}

		String trimmed = code.strip();
		if (trimmed.length() < CODE_MIN_LENGTH || trimmed.length() > CODE_MAX_LENGTH) {
			throw new MunicipalityValidationException("Municipality code must contain between 6 and 10 characters");
		}
		if (!trimmed.matches("[A-Za-z0-9]+")) {
			throw new MunicipalityValidationException("Municipality code must contain only ASCII letters and digits");
		}

		return trimmed.toUpperCase(Locale.ROOT);
	}

	private static String normalizeName(String name) {
		if (name == null) {
			throw new MunicipalityValidationException("Municipality name is required");
		}

		String trimmed = name.strip();
		int length = trimmed.codePointCount(0, trimmed.length());
		if (length < 2 || length > 150) {
			throw new MunicipalityValidationException("Municipality name must contain between 2 and 150 characters");
		}

		for (int offset = 0; offset < trimmed.length();) {
			int codePoint = trimmed.codePointAt(offset);
			if (!Character.isLetter(codePoint) && codePoint != ' ' && codePoint != '\'' && codePoint != '-') {
				throw new MunicipalityValidationException("Municipality name contains unsupported characters");
			}
			offset += Character.charCount(codePoint);
		}

		return trimmed;
	}
}
