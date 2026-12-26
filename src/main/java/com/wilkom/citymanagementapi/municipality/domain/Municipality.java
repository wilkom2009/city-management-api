package com.wilkom.citymanagementapi.municipality.domain;

import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

public record Municipality(UUID id, String code, String name, Long version) {

	private static final Pattern CODE_PATTERN = Pattern.compile("[A-Za-z0-9]{6,10}");

	public Municipality {
		if (id == null) {
			throw new IllegalArgumentException("Municipality id is required");
		}
		if (code == null) {
			throw new IllegalArgumentException("Municipality code is required");
		}
		if (name == null) {
			throw new IllegalArgumentException("Municipality name is required");
		}

		code = normalizeCode(code);
		if (!isValidName(name)) {
			throw new IllegalArgumentException(
					"Municipality name must contain 2-150 letters, spaces, apostrophes, or hyphens");
		}
		name = name.strip();
	}

	public Municipality(UUID id, String code, String name) {
		this(id, code, name, null);
	}

	public static boolean isValidCode(String code) {
		return code != null && CODE_PATTERN.matcher(code.trim()).matches();
	}

	public static String normalizeCode(String code) {
		if (!isValidCode(code)) {
			throw new IllegalArgumentException(
					"Municipality code must contain 6-10 ASCII letters or digits");
		}
		return code.trim().toUpperCase(Locale.ROOT);
	}

	public static boolean isValidName(String name) {
		if (name == null) {
			return false;
		}
		String trimmedName = name.strip();
		int nameLength = trimmedName.codePointCount(0, trimmedName.length());
		return nameLength >= 2 && nameLength <= 150
				&& trimmedName.codePoints().allMatch(Municipality::isAllowedNameCodePoint);
	}

	public static Municipality create(UUID id, String code, String name) {
		return new Municipality(id, code, name);
	}

	public static Municipality fromPersisted(
			UUID id, String code, String name, Long version) {
		return new Municipality(id, code, name, version);
	}

	private static boolean isAllowedNameCodePoint(int codePoint) {
		return Character.isLetter(codePoint)
				|| codePoint == ' '
				|| codePoint == '\''
				|| codePoint == '-';
	}
}
