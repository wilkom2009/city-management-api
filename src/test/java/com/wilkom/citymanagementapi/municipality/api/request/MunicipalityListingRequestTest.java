package com.wilkom.citymanagementapi.municipality.api.request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.wilkom.citymanagementapi.municipality.application.command.MunicipalityListingQuery;
import com.wilkom.citymanagementapi.municipality.application.command.MunicipalityListingQuery.SortCriterion;
import com.wilkom.citymanagementapi.municipality.application.exception.InvalidMunicipalityListingQueryException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.util.LinkedMultiValueMap;

class MunicipalityListingRequestTest {

	@Test
	void defaultsOmittedPaginationValues() {
		MunicipalityListingQuery query = new MunicipalityListingRequest(null, null, null, null, null).toQuery();

		assertEquals(0, query.page());
		assertEquals(20, query.size());
		assertEquals(List.of(new SortCriterion("code", "asc")), query.sortCriteria());
	}

	@Test
	void buildsFromRawMultiValueParametersWithoutAlteration() {
		LinkedMultiValueMap<String, String> parameters = new LinkedMultiValueMap<>();
		parameters.add("page", "");
		parameters.add("page", " 0 ");
		parameters.add("page", "0,1");
		parameters.add("size", "20");
		parameters.add("sort", "name,DESC");
		parameters.add("sort", "code,ASC");
		parameters.add("codePrefix", "ALPHA");
		parameters.add("nameContains", "River");

		MunicipalityListingRequest request = MunicipalityListingRequest.from(parameters);

		assertEquals(List.of("", " 0 ", "0,1"), request.page());
		assertEquals(List.of("20"), request.size());
		assertEquals(List.of("name,DESC", "code,ASC"), request.sort());
		assertEquals(List.of("ALPHA"), request.codePrefix());
		assertEquals(List.of("River"), request.nameContains());
	}

	@Test
	void acceptsSupportedPaginationBoundaries() {
		assertEquals(new MunicipalityListingQuery(0, 1),
				new MunicipalityListingRequest(List.of("0"), List.of("1")).toQuery());
		assertEquals(new MunicipalityListingQuery(Integer.MAX_VALUE, 1),
				new MunicipalityListingRequest(
						List.of(String.valueOf(Integer.MAX_VALUE)), List.of("1")).toQuery());
		assertEquals(new MunicipalityListingQuery(Integer.MAX_VALUE / 100, 100),
				new MunicipalityListingRequest(
						List.of(String.valueOf(Integer.MAX_VALUE / 100)),
						List.of("100")).toQuery());
	}

	@Test
	void acceptsExactSignedBaseTenIntegers() {
		assertEquals(new MunicipalityListingQuery(2, 20),
				new MunicipalityListingRequest(List.of("+2"), List.of("20")).toQuery());
	}

	@Test
	void rejectsMalformedOrDuplicatedPaginationValues() {
		assertInvalid(List.of(""), List.of("20"));
		assertInvalid(List.of(" "), List.of("20"));
		assertInvalid(List.of("1.5"), List.of("20"));
		assertInvalid(List.of("one"), List.of("20"));
		assertInvalid(List.of("1", "2"), List.of("20"));
		assertInvalid(List.of("0"), List.of(""));
		assertInvalid(List.of("0"), List.of("twenty"));
		assertInvalid(List.of("0"), List.of("20", "21"));
	}

	@Test
	void rejectsPaginationRanges() {
		assertInvalid(List.of("-1"), List.of("20"));
		assertInvalid(List.of("2147483648"), List.of("20"));
		assertInvalid(List.of("0"), List.of("0"));
		assertInvalid(List.of("0"), List.of("101"));
	}

	@Test
	void rejectsOffsetBeyondJpaIntegerLimitWithoutOverflow() {
		assertInvalid(List.of("21474837"), List.of("100"));
		assertInvalid(List.of(String.valueOf(Integer.MAX_VALUE)), List.of("2"));
	}

	@Test
	void parsesOrderedSortCriteriaAndAppendsOnlyMissingCodeTieBreaker() {
		assertEquals(
				List.of(
						new SortCriterion("name", "desc"),
						new SortCriterion("code", "asc")),
				request(null, null, List.of("name,DESC")).toQuery().sortCriteria());
		assertEquals(
				List.of(
						new SortCriterion("name", "asc"),
						new SortCriterion("code", "desc")),
				request(null, null, List.of("name,AsC", "code,DeSc"))
						.toQuery().sortCriteria());
		assertEquals(
				List.of(new SortCriterion("code", "desc")),
				request(null, null, List.of("code,desc")).toQuery().sortCriteria());
	}

	@Test
	void acceptsEverySupportedSortFieldAndDirection() {
		assertEquals(
				List.of(
						new SortCriterion("code", "asc"),
						new SortCriterion("name", "desc")),
				request(null, null, List.of("code,ASC", "name,desc"))
						.toQuery().sortCriteria());
	}

	@Test
	void rejectsMalformedBlankWhitespaceUnsupportedIncompleteAndDuplicateSort() {
		for (String invalidSort : new String[] {
				"", " ", ",asc", "code,", "code", "code,asc,extra",
				"code,sideways", "code,aſc", "population,asc", " code,asc",
				"code, asc", "code ,asc"
		}) {
			assertThrows(InvalidMunicipalityListingQueryException.class,
					() -> request(null, null, List.of(invalidSort)).toQuery(), invalidSort);
		}
		assertThrows(InvalidMunicipalityListingQueryException.class,
				() -> request(null, null, List.of("code,asc", "code,desc")).toQuery());
		assertThrows(InvalidMunicipalityListingQueryException.class,
				() -> request(null, null, List.of("name,asc", "name,desc")).toQuery());
	}

	@Test
	void treatsBlankFiltersAsInactiveAndPreservesNonBlankLiterals() {
		assertEquals(
				new MunicipalityListingQuery(0, 20, List.of(new SortCriterion("code", "asc")),
						null, null),
				new MunicipalityListingRequest(
						null, null, null, List.of(" \t"), List.of("")).toQuery());
		assertEquals(
				new MunicipalityListingQuery(0, 20, List.of(new SortCriterion("code", "asc")),
						" ALPHA%_", "River\\Town "),
				new MunicipalityListingRequest(
						null, null, null, List.of(" ALPHA%_"), List.of("River\\Town "))
						.toQuery());
	}

	@Test
	void rejectsDuplicatedFiltersButComposesAllValidControls() {
		assertThrows(InvalidMunicipalityListingQueryException.class,
				() -> new MunicipalityListingRequest(
						null, null, null, List.of("A1", "A1"), null).toQuery());
		assertThrows(InvalidMunicipalityListingQueryException.class,
				() -> new MunicipalityListingRequest(
						null, null, null, null, List.of("River", "River")).toQuery());

		MunicipalityListingQuery query = new MunicipalityListingRequest(
				List.of("2"), List.of("10"), List.of("name,desc"),
				List.of("ALPHA"), List.of("River")).toQuery();
		assertEquals(2, query.page());
		assertEquals(10, query.size());
		assertEquals(List.of(
				new SortCriterion("name", "desc"),
				new SortCriterion("code", "asc")), query.sortCriteria());
		assertEquals("ALPHA", query.codePrefix());
		assertEquals("River", query.nameContains());
	}

	@Test
	void validatesCompleteCombinedQueryMatrixWithoutExposingValues() {
		List<List<String>> invalidScalars = List.of(List.of(""), List.of("0", "0"));
		for (List<String> invalid : invalidScalars) {
			assertThrows(InvalidMunicipalityListingQueryException.class,
					() -> new MunicipalityListingRequest(
							invalid, List.of("10"), List.of("name,asc"),
							List.of("ALPHA"), List.of("River")).toQuery());
			assertThrows(InvalidMunicipalityListingQueryException.class,
					() -> new MunicipalityListingRequest(
							List.of("0"), invalid, List.of("name,asc"),
							List.of("ALPHA"), List.of("River")).toQuery());
		}

		assertThrows(InvalidMunicipalityListingQueryException.class,
				() -> new MunicipalityListingRequest(
						List.of("0"), List.of("10"), List.of("name,asc", "name,desc"),
						List.of("ALPHA"), List.of("River")).toQuery());
		assertThrows(InvalidMunicipalityListingQueryException.class,
				() -> new MunicipalityListingRequest(
						List.of("0"), List.of("10"), List.of("name,asc"),
						List.of("ALPHA", "ALPHA"), List.of("River")).toQuery());
		assertThrows(InvalidMunicipalityListingQueryException.class,
				() -> new MunicipalityListingRequest(
						List.of("0"), List.of("10"), List.of("name,asc"),
						List.of("ALPHA"), List.of("River", "River")).toQuery());

		MunicipalityListingQuery valid = new MunicipalityListingRequest(
				List.of("21474836"), List.of("100"), List.of("name,DESC", "code,ASC"),
				List.of("ALPHA%_\\ "), List.of(" River ")).toQuery();
		assertEquals(21474836, valid.page());
		assertEquals(100, valid.size());
		assertEquals("ALPHA%_\\ ", valid.codePrefix());
		assertEquals(" River ", valid.nameContains());
	}

	private void assertInvalid(List<String> pages, List<String> sizes) {
		assertThrows(InvalidMunicipalityListingQueryException.class,
				() -> request(pages, sizes, null).toQuery());
	}

	private MunicipalityListingRequest request(
			List<String> pages, List<String> sizes, List<String> sorts) {
		return new MunicipalityListingRequest(pages, sizes, sorts, null, null);
	}
}

