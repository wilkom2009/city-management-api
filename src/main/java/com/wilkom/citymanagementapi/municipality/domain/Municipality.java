package com.wilkom.citymanagementapi.municipality.domain;

import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

public record Municipality(UUID id, String code, String name) {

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

		String trimmedCode = code.trim();
		if (!CODE_PATTERN.matcher(trimmedCode).matches()) {
			throw new IllegalArgumentException(
					"Municipality code must contain 6-10 ASCII letters or digits");
		}

		code = trimmedCode.toUpperCase(Locale.ROOT);
		name = name.trim();
	}

	public static Municipality create(UUID id, String code, String name) {
		return new Municipality(id, code, name);
	}
}
