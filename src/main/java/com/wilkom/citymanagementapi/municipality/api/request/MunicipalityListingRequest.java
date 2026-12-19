package com.wilkom.citymanagementapi.municipality.api.request;

import com.wilkom.citymanagementapi.municipality.application.command.MunicipalityListingQuery;
import com.wilkom.citymanagementapi.municipality.application.command.MunicipalityListingQuery.SortCriterion;
import com.wilkom.citymanagementapi.municipality.application.exception.InvalidMunicipalityListingQueryException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.util.MultiValueMap;

public record MunicipalityListingRequest(
		List<String> page,
		List<String> size,
		List<String> sort,
		List<String> codePrefix,
		List<String> nameContains) {

	private static final int DEFAULT_PAGE = 0;
	private static final int DEFAULT_SIZE = 20;
	private static final int MINIMUM_SIZE = 1;
	private static final int MAXIMUM_SIZE = 100;
	private static final Pattern SIGNED_BASE_TEN_INTEGER = Pattern.compile("[+-]?[0-9]+");

	public MunicipalityListingRequest {
		page = copy(page);
		size = copy(size);
		sort = copy(sort);
		codePrefix = copy(codePrefix);
		nameContains = copy(nameContains);
	}

	public MunicipalityListingRequest(List<String> page, List<String> size) {
		this(page, size, null, null, null);
	}

	public static MunicipalityListingRequest from(MultiValueMap<String, String> parameters) {
		return new MunicipalityListingRequest(
				parameters == null ? null : parameters.get("page"),
				parameters == null ? null : parameters.get("size"),
				parameters == null ? null : parameters.get("sort"),
				parameters == null ? null : parameters.get("codePrefix"),
				parameters == null ? null : parameters.get("nameContains"));
	}

	public MunicipalityListingQuery toQuery() {
		int parsedPage = parseSingle(page, DEFAULT_PAGE);
		int parsedSize = parseSingle(size, DEFAULT_SIZE);
		if (parsedPage < 0 || parsedSize < MINIMUM_SIZE || parsedSize > MAXIMUM_SIZE) {
			throw invalidQuery();
		}
		if (parsedPage > Integer.MAX_VALUE / parsedSize) {
			throw invalidQuery();
		}
		return new MunicipalityListingQuery(
				parsedPage,
				parsedSize,
				parseSort(),
				parseFilter(codePrefix),
				parseFilter(nameContains));
	}

	private int parseSingle(List<String> values, int defaultValue) {
		if (values.isEmpty()) {
			return defaultValue;
		}
		if (values.size() != 1) {
			throw invalidQuery();
		}
		String value = values.getFirst();
		if (value == null || !SIGNED_BASE_TEN_INTEGER.matcher(value).matches()) {
			throw invalidQuery();
		}
		try {
			return Integer.parseInt(value);
		} catch (NumberFormatException exception) {
			throw invalidQuery();
		}
	}

	private List<SortCriterion> parseSort() {
		if (sort.isEmpty()) {
			return List.of(new SortCriterion("code", "asc"));
		}

		List<SortCriterion> criteria = new ArrayList<>();
		Set<String> fields = new HashSet<>();
		for (String value : sort) {
			if (value == null) {
				throw invalidQuery();
			}
			String[] components = value.split(",", -1);
			String direction = components.length == 2
					? components[1].toLowerCase(Locale.ROOT)
					: "";
			if (components.length != 2
					|| (!"code".equals(components[0]) && !"name".equals(components[0]))
					|| (!"asc".equals(direction) && !"desc".equals(direction))
					|| !fields.add(components[0])) {
				throw invalidQuery();
			}
			criteria.add(new SortCriterion(components[0], direction));
		}
		if (fields.add("code")) {
			criteria.add(new SortCriterion("code", "asc"));
		}
		return List.copyOf(criteria);
	}

	private String parseFilter(List<String> values) {
		if (values.isEmpty()) {
			return null;
		}
		if (values.size() != 1) {
			throw invalidQuery();
		}
		String value = values.getFirst();
		return value.isBlank() ? null : value;
	}

	private List<String> copy(List<String> values) {
		return values == null ? List.of() : List.copyOf(values);
	}

	private InvalidMunicipalityListingQueryException invalidQuery() {
		return new InvalidMunicipalityListingQueryException();
	}
}

