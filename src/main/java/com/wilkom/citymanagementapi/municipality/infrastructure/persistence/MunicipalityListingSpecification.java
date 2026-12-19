package com.wilkom.citymanagementapi.municipality.infrastructure.persistence;

import jakarta.persistence.criteria.Expression;
import org.hibernate.query.criteria.HibernateCriteriaBuilder;
import org.springframework.data.jpa.domain.Specification;

public final class MunicipalityListingSpecification {

	private static final char LIKE_ESCAPE = '\\';

	private MunicipalityListingSpecification() {
	}

	public static Specification<MunicipalityEntity> filtering(
			String codePrefix, String nameContains) {
		return (root, query, criteriaBuilder) -> {
			var predicate = criteriaBuilder.conjunction();
			HibernateCriteriaBuilder hibernateCriteriaBuilder =
					(HibernateCriteriaBuilder) criteriaBuilder;
			if (codePrefix != null) {
				Expression<String> lowerCode = criteriaBuilder.lower(root.get("code"));
				Expression<String> lowerPattern = criteriaBuilder.lower(
						hibernateCriteriaBuilder.value(escape(codePrefix) + "%"));
				predicate = criteriaBuilder.and(
						predicate,
						criteriaBuilder.like(lowerCode, lowerPattern, LIKE_ESCAPE));
			}
			if (nameContains != null) {
				Expression<String> lowerName = criteriaBuilder.lower(root.get("name"));
				Expression<String> lowerPattern = criteriaBuilder.lower(
						hibernateCriteriaBuilder.value(
								"%" + escape(nameContains) + "%"));
				predicate = criteriaBuilder.and(
						predicate,
						criteriaBuilder.like(lowerName, lowerPattern, LIKE_ESCAPE));
			}
			return predicate;
		};
	}

	private static String escape(String value) {
		return value
				.replace("\\", "\\\\")
				.replace("%", "\\%")
				.replace("_", "\\_");
	}
}
