package com.wilkom.citymanagementapi.municipality.api.controller;

import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityEntity;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityRepository;
import com.wilkom.citymanagementapi.security.SecurityTestClockConfiguration;
import com.wilkom.citymanagementapi.security.SecurityTestSupport;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
@Import(SecurityTestClockConfiguration.class)
class MunicipalityListingApiTest {

	@Container
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

	@Autowired
	MockMvc mockMvc;

	@Autowired
	MunicipalityRepository municipalityRepository;

	@MockitoSpyBean
	MunicipalityRepository repositorySpy;

	@DynamicPropertySource
	static void applicationProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", postgres::getJdbcUrl);
		registry.add("spring.datasource.username", postgres::getUsername);
		registry.add("spring.datasource.password", postgres::getPassword);
		registry.add("spring.flyway.enabled", () -> true);
		SecurityTestSupport.registerJwtProperties(registry);
	}

	@BeforeEach
	void persistMunicipalities() {
		municipalityRepository.deleteAll();
		municipalityRepository.saveAndFlush(new MunicipalityEntity(
				UUID.fromString("123e4567-e89b-12d3-a456-426614174000"),
				"AB1234",
				"Sainte-Marie"));
		municipalityRepository.saveAndFlush(new MunicipalityEntity(
				UUID.fromString("123e4567-e89b-12d3-a456-426614174001"),
				"CD5678",
				"River Town"));
		clearInvocations(repositorySpy);
	}

	@Test
	void listsMunicipalityPagesForAdminAndReader() throws Exception {
		for (String role : new String[] { "ADMIN", "READER" }) {
			mockMvc.perform(get("/api/v1/municipalities")
							.header("Authorization", bearer(roleToken(role))))
					.andExpect(status().isOk())
					.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
					.andExpect(jsonPath("$.content.length()").value(2))
					.andExpect(jsonPath("$.content[0].id")
							.value("123e4567-e89b-12d3-a456-426614174000"))
					.andExpect(jsonPath("$.content[0].code").value("AB1234"))
					.andExpect(jsonPath("$.content[0].name").value("Sainte-Marie"))
					.andExpect(jsonPath("$.page").value(0))
					.andExpect(jsonPath("$.size").value(20))
					.andExpect(jsonPath("$.totalElements").value(2))
					.andExpect(jsonPath("$.totalPages").value(1));
		}
	}

	@Test
	void rejectsEmptyWhitespaceAndMalformedRawPaginationValues() throws Exception {
		assertInvalidPagination(get("/api/v1/municipalities").param("page", ""));
		assertInvalidPagination(get("/api/v1/municipalities").param("size", ""));
		assertInvalidPagination(get("/api/v1/municipalities").param("page", " 0 "));
		assertInvalidPagination(get("/api/v1/municipalities").param("size", "\t20\t"));
		assertInvalidPagination(get("/api/v1/municipalities").param("page", "not-a-page"));
		assertInvalidPagination(get("/api/v1/municipalities").param("size", "20.5"));
		assertInvalidPagination(get("/api/v1/municipalities").param("page", "0,1"));
		assertInvalidPagination(get("/api/v1/municipalities").param("size", "20,21"));
	}

	@Test
	void rejectsEveryRepeatedPageOrSizeParameter() throws Exception {
		assertInvalidPagination(get("/api/v1/municipalities").param("page", "0", "0"));
		assertInvalidPagination(get("/api/v1/municipalities").param("page", "0", "1"));
		assertInvalidPagination(get("/api/v1/municipalities").param("size", "20", "20"));
		assertInvalidPagination(get("/api/v1/municipalities").param("size", "20", "21"));
	}

	@Test
	void returnsEmptyOutOfRangePageWithRequestedMetadata() throws Exception {
		mockMvc.perform(get("/api/v1/municipalities")
						.param("page", "3")
						.param("size", "1")
						.header("Authorization", bearer(roleToken("READER"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isEmpty())
				.andExpect(jsonPath("$.page").value(3))
				.andExpect(jsonPath("$.size").value(1))
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.totalPages").value(2));
	}

	@Test
	void appliesRepeatedSortCriteriaInPriorityOrder() throws Exception {
		municipalityRepository.saveAndFlush(new MunicipalityEntity(
				UUID.fromString("123e4567-e89b-12d3-a456-426614174002"),
				"BC2345",
				"river Town"));
		municipalityRepository.saveAndFlush(new MunicipalityEntity(
				UUID.fromString("123e4567-e89b-12d3-a456-426614174003"),
				"DE3456",
				"River Town"));

		mockMvc.perform(get("/api/v1/municipalities")
						.param("sort", "name,asc")
						.param("sort", "code,desc")
						.header("Authorization", bearer(roleToken("ADMIN"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].code").value("DE3456"))
				.andExpect(jsonPath("$.content[1].code").value("CD5678"))
				.andExpect(jsonPath("$.content[2].code").value("BC2345"))
				.andExpect(jsonPath("$.content[3].code").value("AB1234"));
	}

	@Test
	void rejectsMalformedAndDuplicateSortAsSanitizedBadRequest() throws Exception {
		for (String invalidSort : new String[] {
				"", " ", "code", ",asc", "code,", "code,asc,extra",
				"population,asc", "code,sideways", "code,aſc", " code,asc",
				"code, asc"
		}) {
			assertInvalidPagination(get("/api/v1/municipalities").param("sort", invalidSort));
		}
		assertInvalidPagination(get("/api/v1/municipalities")
				.param("sort", "code,asc")
				.param("sort", "code,desc"));
	}

	@Test
	void appliesCombinedLiteralFiltersAndReturnsFilteredMetadata() throws Exception {
		municipalityRepository.saveAndFlush(new MunicipalityEntity(
				UUID.fromString("123e4567-e89b-12d3-a456-426614174004"),
				"AB1235",
				"Riverside"));
		municipalityRepository.saveAndFlush(new MunicipalityEntity(
				UUID.fromString("123e4567-e89b-12d3-a456-426614174005"),
				"ZX9999",
				"River Town"));

		mockMvc.perform(get("/api/v1/municipalities")
						.param("page", "0")
						.param("size", "1")
						.param("sort", "name,desc")
						.param("codePrefix", "ab")
						.param("nameContains", "river")
						.header("Authorization", bearer(roleToken("READER"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].code").value("AB1235"))
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(1))
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.totalPages").value(1));
	}

	@Test
	void rejectsDuplicateFiltersAndPreservesSanitizedLiteralRequests() throws Exception {
		assertInvalidPagination(get("/api/v1/municipalities")
				.param("codePrefix", "AB1234")
				.param("codePrefix", "AB1234"));
		assertInvalidPagination(get("/api/v1/municipalities")
				.param("nameContains", "River")
				.param("nameContains", "river"));

		mockMvc.perform(get("/api/v1/municipalities")
						.param("nameContains", "River%")
						.header("Authorization", bearer(roleToken("ADMIN"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isEmpty())
				.andExpect(jsonPath("$.totalElements").value(0));
	}

	@Test
	void rejectsInvalidPaginationAsSanitizedBadRequestBeforeRepositoryAccess() throws Exception {
		assertInvalidPagination(get("/api/v1/municipalities")
						.param("page", "21474837")
						.param("size", "100"));
	}

	@Test
	void acceptsMaximumSupportedOffsetAsAValidOutOfRangePage() throws Exception {
		mockMvc.perform(get("/api/v1/municipalities")
						.param("page", "2147483647")
						.param("size", "1")
						.header("Authorization", bearer(roleToken("READER"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isEmpty())
				.andExpect(jsonPath("$.page").value(2147483647))
				.andExpect(jsonPath("$.size").value(1))
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.totalPages").value(2));
	}

	@Test
	void rejectsTheCompleteMalformedCombinedQueryMatrixSanitized() throws Exception {
		var requests = new org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder[] {
			get("/api/v1/municipalities").param("page", ""),
			get("/api/v1/municipalities").param("page", "sensitive-page"),
			get("/api/v1/municipalities").param("page", "0", "1"),
			get("/api/v1/municipalities").param("size", "101"),
			get("/api/v1/municipalities").param("size", "20", "20"),
			get("/api/v1/municipalities").param("sort", "population,asc"),
			get("/api/v1/municipalities").param("sort", "code,sideways"),
			get("/api/v1/municipalities").param("sort", "code"),
			get("/api/v1/municipalities").param("sort", "code,asc,extra"),
			get("/api/v1/municipalities")
					.param("sort", "code,asc").param("sort", "code,desc"),
			get("/api/v1/municipalities")
					.param("codePrefix", "secret-a").param("codePrefix", "secret-a"),
			get("/api/v1/municipalities")
					.param("nameContains", "secret-b").param("nameContains", "secret-b"),
			get("/api/v1/municipalities").param("page", "21474837").param("size", "100")
		};
		for (var request : requests) {
			assertInvalidPagination(request);
		}
	}

	@Test
	void successfulEmptyAndInvalidListingRequestsNeverMutateMunicipalityRows()
			throws Exception {
		List<String> before = municipalityRows();

		mockMvc.perform(get("/api/v1/municipalities")
						.header("Authorization", bearer(roleToken("READER"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(2));
		mockMvc.perform(get("/api/v1/municipalities")
						.param("nameContains", "no-such-municipality")
						.header("Authorization", bearer(roleToken("ADMIN"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isEmpty())
				.andExpect(jsonPath("$.totalElements").value(0));
		assertInvalidPagination(get("/api/v1/municipalities")
				.param("codePrefix", "secret-a")
				.param("codePrefix", "secret-a"));

		assertEquals(before, municipalityRows());
	}

	private void assertInvalidPagination(
			org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request)
			throws Exception {
		clearInvocations(repositorySpy);

		mockMvc.perform(request.header("Authorization", bearer(roleToken("ADMIN"))))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"))
				.andExpect(jsonPath("$.detail")
						.value("The municipality listing query is invalid."))
				.andExpect(content().string(org.hamcrest.Matchers.not(
						org.hamcrest.Matchers.containsString("sensitive-"))))
				.andExpect(content().string(org.hamcrest.Matchers.not(
						org.hamcrest.Matchers.containsString("secret-a"))))
				.andExpect(content().string(org.hamcrest.Matchers.not(
						org.hamcrest.Matchers.containsString("secret-b"))))
				.andExpect(content().string(org.hamcrest.Matchers.not(
						org.hamcrest.Matchers.containsString("select "))));

		verifyNoInteractions(repositorySpy);
	}

	private List<String> municipalityRows() {
		return municipalityRepository.findAll().stream()
				.map(entity -> entity.getId() + "|" + entity.getCode() + "|" + entity.getName())
				.sorted()
				.toList();
	}

	private String roleToken(String role) {
		return SecurityTestSupport.token(SecurityTestSupport.NOW.plusSeconds(60),
				Map.of("roles", new String[] { role }));
	}

	private String bearer(String token) {
		return "Bearer " + token;
	}
}

