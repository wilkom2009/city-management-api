package com.wilkom.citymanagementapi.municipality.application.service;

import com.wilkom.citymanagementapi.municipality.application.command.MunicipalityListingQuery;
import com.wilkom.citymanagementapi.municipality.application.exception.InvalidMunicipalityCodeException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityNotFoundException;
import com.wilkom.citymanagementapi.municipality.domain.Municipality;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityListingSpecification;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MunicipalityRetrievalService {

	private final MunicipalityRepository municipalityRepository;
	private final MunicipalityMapper municipalityMapper;

	public Municipality retrieve(UUID id) {
		return municipalityRepository.findById(id)
				.map(municipalityMapper::toDomain)
				.orElseThrow(MunicipalityNotFoundException::new);
	}

	public Municipality retrieveByCode(String code) {
		String normalizedCode = normalizeCode(code);
		return municipalityRepository.findByCode(normalizedCode)
				.map(municipalityMapper::toDomain)
				.orElseThrow(MunicipalityNotFoundException::new);
	}

	public Page<Municipality> list(MunicipalityListingQuery query) {
		Sort sort = Sort.by(query.sortCriteria().stream()
				.map(this::toSortOrder)
				.toList());
		PageRequest pageable = PageRequest.of(query.page(), query.size(), sort);
		if (query.codePrefix() == null && query.nameContains() == null) {
			return municipalityRepository.findAll(pageable).map(municipalityMapper::toDomain);
		}
		return municipalityRepository.findAll(
						MunicipalityListingSpecification.filtering(
								query.codePrefix(), query.nameContains()),
						pageable)
				.map(municipalityMapper::toDomain);
	}

	private Sort.Order toSortOrder(MunicipalityListingQuery.SortCriterion criterion) {
		Sort.Order order = "desc".equals(criterion.direction())
				? Sort.Order.desc(criterion.field())
				: Sort.Order.asc(criterion.field());
		return "name".equals(criterion.field()) ? order.ignoreCase() : order;
	}

	private String normalizeCode(String code) {
		try {
			return Municipality.normalizeCode(code);
		} catch (IllegalArgumentException exception) {
			throw new InvalidMunicipalityCodeException();
		}
	}
}
