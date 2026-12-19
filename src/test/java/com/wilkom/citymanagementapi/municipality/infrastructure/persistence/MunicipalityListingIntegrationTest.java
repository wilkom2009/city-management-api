package com.wilkom.citymanagementapi.municipality.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.wilkom.citymanagementapi.municipality.application.command.MunicipalityListingQuery;
import com.wilkom.citymanagementapi.municipality.application.command.MunicipalityListingQuery.SortCriterion;
import com.wilkom.citymanagementapi.municipality.api.request.MunicipalityListingRequest;
import com.wilkom.citymanagementapi.municipality.application.exception.InvalidMunicipalityListingQueryException;
import com.wilkom.citymanagementapi.municipality.application.service.MunicipalityRetrievalService;
import com.wilkom.citymanagementapi.security.SecurityTestSupport;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
@TestPropertySource(properties = "logging.level.org.hibernate.SQL=DEBUG")
class MunicipalityListingIntegrationTest {

	@Container
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

	@Autowired
	MunicipalityRepository municipalityRepository;

	@Autowired
	MunicipalityRetrievalService retrievalService;

	@DynamicPropertySource
	static void databaseProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", postgres::getJdbcUrl);
		registry.add("spring.datasource.username", postgres::getUsername);
		registry.add("spring.datasource.password", postgres::getPassword);
		registry.add("spring.flyway.enabled", () -> true);
		SecurityTestSupport.registerJwtProperties(registry);
	}

	@BeforeEach
	void clearMunicipalities() {
		municipalityRepository.deleteAll();
	}

	@Test
	void selectsStableNativePagesInDefaultCodeOrder() {
		persist("CD5678", "Port-Royal");
		persist("AB1234", "Sainte-Marie");
		persist("BC2345", "River Town");

		var first = retrievalService.list(new MunicipalityListingQuery(0, 2));
		var second = retrievalService.list(new MunicipalityListingQuery(0, 2));
		var last = retrievalService.list(new MunicipalityListingQuery(1, 2));

		assertEquals(List.of("AB1234", "BC2345"),
				first.getContent().stream().map(com.wilkom.citymanagementapi.municipality.domain.Municipality::code)
						.toList());
		assertEquals(first.getContent(), second.getContent());
		assertEquals(List.of("CD5678"),
				last.getContent().stream().map(com.wilkom.citymanagementapi.municipality.domain.Municipality::code)
						.toList());
		assertEquals(0, first.getNumber());
		assertEquals(2, first.getSize());
		assertEquals(3, first.getTotalElements());
		assertEquals(2, first.getTotalPages());
	}

	@Test
	void returnsAccurateMetadataForEmptyAndOutOfRangePages() {
		var empty = retrievalService.list(new MunicipalityListingQuery(3, 20));

		assertTrue(empty.isEmpty());
		assertEquals(3, empty.getNumber());
		assertEquals(20, empty.getSize());
		assertEquals(0, empty.getTotalElements());
		assertEquals(0, empty.getTotalPages());

		persist("AB1234", "Sainte-Marie");
		var outOfRange = retrievalService.list(new MunicipalityListingQuery(4, 1));

		assertTrue(outOfRange.isEmpty());
		assertEquals(4, outOfRange.getNumber());
		assertEquals(1, outOfRange.getSize());
		assertEquals(1, outOfRange.getTotalElements());
		assertEquals(1, outOfRange.getTotalPages());
	}

	@Test
	void sortsCodeAndNameInRequestedDatabaseOrderWithStableTies() {
		persist("ALPHA3", "river Town");
		persist("ALPHA1", "RIVER TOWN");
		persist("ALPHA4", "alpha");
		persist("ALPHA2", "River Town");

		var nameAscending = retrievalService.list(query(
				new SortCriterion("name", "asc"), new SortCriterion("code", "desc")));
		var nameDescending = retrievalService.list(query(
				new SortCriterion("name", "desc"), new SortCriterion("code", "asc")));
		var codeDescending = retrievalService.list(query(new SortCriterion("code", "desc")));

		assertEquals(List.of("ALPHA4", "ALPHA3", "ALPHA2", "ALPHA1"),
				nameAscending.getContent().stream().map(
						com.wilkom.citymanagementapi.municipality.domain.Municipality::code).toList());
		assertEquals(List.of("ALPHA1", "ALPHA2", "ALPHA3", "ALPHA4"),
				nameDescending.getContent().stream().map(
						com.wilkom.citymanagementapi.municipality.domain.Municipality::code).toList());
		assertEquals(List.of("ALPHA4", "ALPHA3", "ALPHA2", "ALPHA1"),
				codeDescending.getContent().stream().map(
						com.wilkom.citymanagementapi.municipality.domain.Municipality::code).toList());
	}

	@Test
	void filtersCaseInsensitivelyWithAndSemanticsAndFilteredMetadata() {
		persist("ALPHA1", "River Town");
		persist("ALPHA2", "Riverside");
		persist("BETA01", "River Bend");
		persist("ALPHA3", "Port Royal");

		var result = retrievalService.list(new MunicipalityListingQuery(
				0,
				1,
				List.of(
						new SortCriterion("name", "asc"),
						new SortCriterion("code", "desc")),
				"alpha",
				"RIVER"));
		var nextPage = retrievalService.list(new MunicipalityListingQuery(
				1,
				1,
				List.of(
						new SortCriterion("name", "asc"),
						new SortCriterion("code", "desc")),
				"ALPHA",
				"river"));

		assertEquals(List.of("ALPHA1"), result.getContent().stream()
				.map(com.wilkom.citymanagementapi.municipality.domain.Municipality::code)
				.toList());
		assertEquals(List.of("ALPHA2"), nextPage.getContent().stream()
				.map(com.wilkom.citymanagementapi.municipality.domain.Municipality::code)
				.toList());
		assertEquals(2, result.getTotalElements());
		assertEquals(2, result.getTotalPages());
	}

	@Test
	void bindsFilterValuesInsteadOfInliningThemInGeneratedSql(CapturedOutput output) {
		persist("ALPHA1", "River Town");

		retrievalService.list(new MunicipalityListingQuery(
				0,
				20,
				List.of(new SortCriterion("code", "asc")),
				"unique-code-filter",
				"unique-name-filter"));

		String sql = output.getAll();
		assertTrue(sql.contains("lower(me1_0.code) like lower(?)"));
		assertTrue(sql.contains("lower(me1_0.name) like lower(?)"));
		assertFalse(sql.contains("unique-code-filter"));
		assertFalse(sql.contains("unique-name-filter"));
	}

	@Test
	void treatsBlankFiltersAsInactiveAndMetacharactersAsLiteral() {
		persist("ALPHA1", "River Town");
		persist("ALPHA2", "Riverside");

		var inactive = retrievalService.list(new MunicipalityListingQuery(
				0, 20, List.of(new SortCriterion("code", "asc")), null, null));
		assertEquals(2, inactive.getTotalElements());

		for (String literal : new String[] { "%", "_", "\\" }) {
			var codeResult = retrievalService.list(new MunicipalityListingQuery(
					0, 20, List.of(new SortCriterion("code", "asc")), literal, null));
			var nameResult = retrievalService.list(new MunicipalityListingQuery(
					0, 20, List.of(new SortCriterion("code", "asc")), null, literal));
			assertTrue(codeResult.isEmpty(), "code filter: " + literal);
			assertTrue(nameResult.isEmpty(), "name filter: " + literal);
		}

		var whitespaceLiteral = retrievalService.list(new MunicipalityListingQuery(
				0, 20, List.of(new SortCriterion("code", "asc")), " ALPHA", null));
		assertTrue(whitespaceLiteral.isEmpty());
	}

	@Test
	void returnsFilteredEmptyPageWithAccurateMetadataBeforePagination() {
		persist("ALPHA1", "River Town");
		persist("ALPHA2", "Riverside");

		var filtered = retrievalService.list(new MunicipalityListingQuery(
				4, 1, List.of(new SortCriterion("name", "asc")), "ALPHA", "River"));

		assertTrue(filtered.isEmpty());
		assertEquals(4, filtered.getNumber());
		assertEquals(2, filtered.getTotalElements());
		assertEquals(2, filtered.getTotalPages());
	}

	@Test
	void combinedControlsAndFailedValidationNeverMutateRows() {
		persist("ALPHA1", "River Town");
		persist("ALPHA2", "Riverside");
		persist("BETA01", "River Bend");
		var before = municipalityRepository.findAll().stream()
				.map(entity -> entity.getId() + "|" + entity.getCode() + "|" + entity.getName())
				.sorted()
				.toList();

		var successful = retrievalService.list(new MunicipalityListingQuery(
				0,
				1,
				List.of(
						new SortCriterion("name", "desc"),
						new SortCriterion("code", "asc")),
				"ALPHA",
				"River%"));
		assertTrue(successful.isEmpty());
		assertEquals(0, successful.getTotalElements());

		org.junit.jupiter.api.Assertions.assertThrows(
				InvalidMunicipalityListingQueryException.class,
				() -> new MunicipalityListingRequest(
						List.of("0"),
						List.of("1"),
						List.of("name,asc"),
						List.of("ALPHA", "ALPHA"),
						List.of("River")).toQuery());

		var after = municipalityRepository.findAll().stream()
				.map(entity -> entity.getId() + "|" + entity.getCode() + "|" + entity.getName())
				.sorted()
				.toList();
		assertEquals(before, after);
	}

	private MunicipalityListingQuery query(SortCriterion... sortCriteria) {
		return new MunicipalityListingQuery(0, 20, List.of(sortCriteria), null, null);
	}

	private void persist(String code, String name) {
		municipalityRepository.saveAndFlush(new MunicipalityEntity(UUID.randomUUID(), code, name));
	}
}

