package com.wilkom.citymanagementapi.municipality.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.any;

import com.wilkom.citymanagementapi.municipality.application.command.MunicipalityListingQuery;
import com.wilkom.citymanagementapi.municipality.application.exception.InvalidMunicipalityCodeException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityNotFoundException;
import com.wilkom.citymanagementapi.municipality.domain.Municipality;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityEntity;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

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

	@Test
	void listsMappedImmutableContentWithNativePageMetadata() {
		UUID secondId = UUID.fromString("123e4567-e89b-12d3-a456-426614174001");
		when(municipalityRepository.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(
				java.util.List.of(
						new MunicipalityEntity(MUNICIPALITY_ID, "AB1234", "Sainte-Marie"),
						new MunicipalityEntity(secondId, "CD5678", "Port-Royal")),
				org.springframework.data.domain.PageRequest.of(1, 2),
				45));

		Page<Municipality> result = retrievalService.list(new MunicipalityListingQuery(1, 2));

		assertEquals(2, result.getContent().size());
		assertEquals(MUNICIPALITY_ID, result.getContent().get(0).id());
		assertEquals("AB1234", result.getContent().get(0).code());
		assertEquals("Sainte-Marie", result.getContent().get(0).name());
		assertEquals(1, result.getNumber());
		assertEquals(2, result.getSize());
		assertEquals(45, result.getTotalElements());
		assertEquals(23, result.getTotalPages());
		assertThrows(UnsupportedOperationException.class,
				() -> result.getContent().add(Municipality.create(
						UUID.randomUUID(), "EF9012", "River Town")));
		verify(municipalityRepository).findAll(
				org.mockito.ArgumentMatchers.argThat((Pageable pageable) ->
				pageable.getPageNumber() == 1
						&& pageable.getPageSize() == 2
						&& pageable.getSort().isSorted()));
	}

	@Test
	void executesOneFilteringSpecificationWithSortedPageable() {
		UUID secondId = UUID.fromString("123e4567-e89b-12d3-a456-426614174001");
		when(municipalityRepository.findAll(
						any(Specification.class), any(Pageable.class)))
						.thenReturn(new PageImpl<>(
								java.util.List.of(
										new MunicipalityEntity(MUNICIPALITY_ID, "ALPHA1", "River Town"),
										new MunicipalityEntity(secondId, "ALPHA2", "Riverside")),
								org.springframework.data.domain.PageRequest.of(1, 2),
								5));

		Page<Municipality> result = retrievalService.list(
						new MunicipalityListingQuery(
								1,
								2,
								java.util.List.of(
										new MunicipalityListingQuery.SortCriterion("name", "desc")),
								"ALPHA",
								"River"));

		assertEquals(2, result.getContent().size());
		assertEquals(5, result.getTotalElements());
		verify(municipalityRepository).findAll(
						any(Specification.class),
						org.mockito.ArgumentMatchers.argThat((Pageable pageable) ->
								pageable.getPageNumber() == 1
										&& pageable.getPageSize() == 2
										&& pageable.getSort().getOrderFor("name") != null
										&& pageable.getSort().getOrderFor("name").isIgnoreCase()));
	}
}
