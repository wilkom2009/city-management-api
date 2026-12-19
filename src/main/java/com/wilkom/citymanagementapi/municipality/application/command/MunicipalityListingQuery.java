package com.wilkom.citymanagementapi.municipality.application.command;

import java.util.List;

public record MunicipalityListingQuery(
		int page,
		int size,
		List<SortCriterion> sortCriteria,
		String codePrefix,
		String nameContains) {

	public MunicipalityListingQuery(int page, int size) {
		this(page, size, List.of(new SortCriterion("code", "asc")), null, null);
	}

	public MunicipalityListingQuery {
		sortCriteria = sortCriteria == null || sortCriteria.isEmpty()
				? List.of(new SortCriterion("code", "asc"))
				: List.copyOf(sortCriteria);
		if (page < 0
				|| size < 1
				|| size > 100
				|| page > Integer.MAX_VALUE / size) {
			throw new IllegalArgumentException("Invalid municipality listing query");
		}
	}

	public record SortCriterion(String field, String direction) {

		public SortCriterion {
			if (!"code".equals(field) && !"name".equals(field)) {
				throw new IllegalArgumentException("Invalid municipality listing sort field");
			}
			if (!"asc".equals(direction) && !"desc".equals(direction)) {
				throw new IllegalArgumentException("Invalid municipality listing sort direction");
			}
		}
	}
}

