package com.wilkom.citymanagementapi.municipality.application.service;

import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityNotFoundException;
import com.wilkom.citymanagementapi.municipality.domain.Municipality;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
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
}
