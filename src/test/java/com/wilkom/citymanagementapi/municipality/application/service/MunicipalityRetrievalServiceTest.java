package com.wilkom.citymanagementapi.municipality.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityNotFoundException;
import com.wilkom.citymanagementapi.municipality.domain.Municipality;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityEntity;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MunicipalityRetrievalServiceTest {

	private static final UUID MUNICIPALITY_ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

	private MunicipalityRepository municipalityRepository;
	private MunicipalityRetrievalService retrievalService;

	@BeforeEach
	void setUp() {
		municipalityRepository = org.mockito.Mockito.mock(MunicipalityRepository.class);
		retrievalService = new MunicipalityRetrievalService(municipalityRepository, new MunicipalityMapper());
	}

	@Test
	void retrievesTheExactUuidAndMapsThePersistedMunicipality() {
		when(municipalityRepository.findById(MUNICIPALITY_ID)).thenReturn(Optional.of(
				new MunicipalityEntity(MUNICIPALITY_ID, "AB1234", "Sainte-Marie")));

		Municipality municipality = retrievalService.retrieve(MUNICIPALITY_ID);

		assertEquals(MUNICIPALITY_ID, municipality.id());
		assertEquals("AB1234", municipality.code());
		assertEquals("Sainte-Marie", municipality.name());
		verify(municipalityRepository).findById(MUNICIPALITY_ID);
	}

	@Test
	void mapsAnUnknownUuidToMunicipalityNotFound() {
		when(municipalityRepository.findById(MUNICIPALITY_ID)).thenReturn(Optional.empty());

		assertThrows(MunicipalityNotFoundException.class, () -> retrievalService.retrieve(MUNICIPALITY_ID));
		verify(municipalityRepository).findById(MUNICIPALITY_ID);
	}
}
