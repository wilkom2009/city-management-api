package com.wilkom.citymanagementapi.municipality.application.service;

import com.wilkom.citymanagementapi.municipality.application.exception.InvalidIfMatchException;
import com.wilkom.citymanagementapi.municipality.application.exception.PreconditionRequiredException;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class MunicipalityIfMatchParser {

	private static final Pattern ENTITY_TAG =
			Pattern.compile("(?:W/)?\"(?:[\\x21\\x23-\\x7E]|[\\x80-\\u00FF])*\"");

	public String parse(String suppliedIfMatch) {
		if (suppliedIfMatch == null) {
			throw new PreconditionRequiredException();
		}

		String value = suppliedIfMatch.trim();
		if (value.isEmpty() || !ENTITY_TAG.matcher(value).matches()) {
			throw new InvalidIfMatchException();
		}
		return value;
	}
}
