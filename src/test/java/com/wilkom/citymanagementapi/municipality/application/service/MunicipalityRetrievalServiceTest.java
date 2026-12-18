package com.wilkom.citymanagementapi.municipality.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.wilkom.citymanagementapi.municipality.application.exception.InvalidMunicipalityCodeException;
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

	@Test
	void retrievesByNormalizedCodeAndMapsThePersistedMunicipality() {
		when(municipalityRepository.findByCode("AB1234")).thenReturn(Optional.of(
				new MunicipalityEntity(MUNICIPALITY_ID, "AB1234", "Sainte-Marie")));

		Municipality municipality = retrievalService.retrieveByCode("  ab1234  ");

		assertEquals(MUNICIPALITY_ID, municipality.id());
		assertEquals("AB1234", municipality.code());
		assertEquals("Sainte-Marie", municipality.name());
		verify(municipalityRepository).findByCode("AB1234");
	}

	@Test
	void mapsAnUnknownValidCodeToMunicipalityNotFound() {
		when(municipalityRepository.findByCode("ZZ9999")).thenReturn(Optional.empty());

		assertThrows(MunicipalityNotFoundException.class,
				() -> retrievalService.retrieveByCode("zz9999"));
		verify(municipalityRepository).findByCode("ZZ9999");
	}

	@Test
	void rejectsInvalidCodesBeforeRepositoryAccess() {
		for (String invalidCode : new String[] {
				null, "", "   ", "AB123", "ABC12345678", "ABC 123", "ABC-123", "ÅBC123"
		}) {
			assertThrows(InvalidMunicipalityCodeException.class,
					() -> retrievalService.retrieveByCode(invalidCode));
		}

		verifyNoInteractions(municipalityRepository);
	}
}
