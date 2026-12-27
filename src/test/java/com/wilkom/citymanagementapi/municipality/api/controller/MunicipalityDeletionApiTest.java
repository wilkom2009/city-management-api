package com.wilkom.citymanagementapi.municipality.api.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wilkom.citymanagementapi.municipality.application.command.MunicipalityDeletionCommand;
import com.wilkom.citymanagementapi.municipality.application.exception.InvalidIfMatchException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityDependencyCheckUnavailableException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityInUseException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityNotFoundException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityVersionMismatchException;
import com.wilkom.citymanagementapi.municipality.application.exception.PreconditionRequiredException;
import com.wilkom.citymanagementapi.municipality.application.service.MunicipalityDeletionService;
import com.wilkom.citymanagementapi.security.SecurityTestClockConfiguration;
import com.wilkom.citymanagementapi.security.SecurityTestSupport;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
@Import(SecurityTestClockConfiguration.class)
class MunicipalityDeletionApiTest {

	private static final String STRONG_ETAG =
			"\"123e4567-e89b-12d3-a456-426614174000:0\"";

	@Container
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

	@Autowired
	MockMvc mockMvc;

	@MockitoBean
	MunicipalityDeletionService deletionService;

	@DynamicPropertySource
	static void applicationProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", postgres::getJdbcUrl);
		registry.add("spring.datasource.username", postgres::getUsername);
		registry.add("spring.datasource.password", postgres::getPassword);
		registry.add("spring.flyway.enabled", () -> true);
		SecurityTestSupport.registerJwtProperties(registry);
	}

	@Test
	void adminDelegatesNormalizedDeletionCommandAndReceivesNoContent() throws Exception {
		mockMvc.perform(validDelete(" ab1234 "))
				.andExpect(status().isNoContent())
				.andExpect(content().string(""));

		ArgumentCaptor<MunicipalityDeletionCommand> commandCaptor =
				ArgumentCaptor.forClass(MunicipalityDeletionCommand.class);
		verify(deletionService).delete(commandCaptor.capture());
		assertEquals("AB1234", commandCaptor.getValue().normalizedCode());
		assertEquals("REGISTERED_BY_MISTAKE", commandCaptor.getValue().deletionReason());
		assertEquals(STRONG_ETAG, commandCaptor.getValue().suppliedIfMatch());
		assertEquals("https://issuer.example.test", commandCaptor.getValue().administratorIssuer());
		assertEquals("administrator-123", commandCaptor.getValue().administratorSubject());
	}

	@Test
	void repeatedDeletionReportsNotFound() throws Exception {
		doNothing()
				.doThrow(new MunicipalityNotFoundException())
				.when(deletionService)
				.delete(any(MunicipalityDeletionCommand.class));

		mockMvc.perform(validDelete("AB1234"))
				.andExpect(status().isNoContent());
		mockMvc.perform(validDelete("AB1234"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.errorCode").value("MUNICIPALITY_NOT_FOUND"));

		verify(deletionService, times(2))
				.delete(any(MunicipalityDeletionCommand.class));
	}

	@Test
	void rejectsADeleteRequestBody() throws Exception {
		mockMvc.perform(validDelete("AB1234")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"administrator":"spoofed"}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));
	}

	@Test
	void rejectsAnInvalidCodeBeforeARequiredIfMatchHeader() throws Exception {
		mockMvc.perform(deleteRequest("bad"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errorCode").value("INVALID_MUNICIPALITY_CODE"));

		verifyNoInteractions(deletionService);
	}

	@Test
	void rejectsAnInvalidReasonBeforeCheckingResourceExistenceOrIfMatch() throws Exception {
		mockMvc.perform(deleteRequest("ZZ9999", "UNSUPPORTED"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errorCode").value("INVALID_DELETION_REASON"));

		verifyNoInteractions(deletionService);
	}

	@Test
	void mapsAWellFormedUnknownCodeBeforeCheckingIfMatch() throws Exception {
		doThrow(new MunicipalityNotFoundException())
				.when(deletionService).delete(any(MunicipalityDeletionCommand.class));

		mockMvc.perform(deleteRequest("ZZ9999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.errorCode").value("MUNICIPALITY_NOT_FOUND"));
	}

	@Test
	void mapsMissingIfMatchResponse() throws Exception {
		doThrow(new PreconditionRequiredException())
				.when(deletionService).delete(any(MunicipalityDeletionCommand.class));

		mockMvc.perform(deleteRequest("AB1234"))
				.andExpect(status().isPreconditionRequired())
				.andExpect(jsonPath("$.errorCode").value("PRECONDITION_REQUIRED"));
	}

	@Test
	void mapsInvalidIfMatchResponse() throws Exception {
		doThrow(new InvalidIfMatchException())
				.when(deletionService).delete(any(MunicipalityDeletionCommand.class));
		for (List<String> ifMatchValues : List.of(
				List.of(""),
				List.of("not-an-etag"),
				List.of("*"),
				List.of("\"one\", \"two\""),
				List.of("\"one\"", "\"two\""))) {
			MockHttpServletRequestBuilder request = deleteRequest("AB1234");
			ifMatchValues.forEach(value -> request.header("If-Match", value));
			mockMvc.perform(request)
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.errorCode").value("INVALID_IF_MATCH"));
		}
	}

	@ParameterizedTest
	@MethodSource("ifMatchHeaderScenarios")
	void forwardsExactlyTheIfMatchHeaderValuesToTheService(
			List<String> headerValues, String expectedValue) throws Exception {
		ArgumentCaptor<MunicipalityDeletionCommand> commandCaptor =
				ArgumentCaptor.forClass(MunicipalityDeletionCommand.class);
		doNothing().when(deletionService).delete(commandCaptor.capture());
		MockHttpServletRequestBuilder request = deleteRequest("AB1234");
		headerValues.forEach(value -> request.header("If-Match", value));

		mockMvc.perform(request)
				.andExpect(status().isNoContent());

		assertEquals(expectedValue, commandCaptor.getValue().suppliedIfMatch());
	}

	@Test
	void mapsReferencedMunicipalityAndStaleVersionFailures() throws Exception {
		doThrow(new MunicipalityInUseException())
				.when(deletionService).delete(any(MunicipalityDeletionCommand.class));

		mockMvc.perform(validDelete("AB1234"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.errorCode").value("MUNICIPALITY_IN_USE"));

		doThrow(new MunicipalityVersionMismatchException())
				.when(deletionService).delete(any(MunicipalityDeletionCommand.class));

		mockMvc.perform(validDelete("AB1234"))
				.andExpect(status().isPreconditionFailed())
				.andExpect(jsonPath("$.errorCode").value("MUNICIPALITY_VERSION_MISMATCH"));
	}

	@Test
	void mapsMissingOrFailingDependencyVerifierToServiceUnavailable() throws Exception {
		doThrow(new MunicipalityDependencyCheckUnavailableException())
				.when(deletionService).delete(any(MunicipalityDeletionCommand.class));

		mockMvc.perform(validDelete("AB1234"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.errorCode").value("DEPENDENCY_CHECK_UNAVAILABLE"));

		mockMvc.perform(validDelete("CD5678"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.errorCode").value("DEPENDENCY_CHECK_UNAVAILABLE"))
				.andExpect(jsonPath("$.detail")
						.value("Municipality dependency verification is unavailable."));

		doThrow(new MunicipalityDependencyCheckUnavailableException(
				new IllegalStateException("secret verifier failure")))
				.when(deletionService).delete(any(MunicipalityDeletionCommand.class));
		mockMvc.perform(validDelete("EF9012"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.errorCode").value("DEPENDENCY_CHECK_UNAVAILABLE"))
				.andExpect(content().string(not(containsString("secret verifier failure"))));
	}

	private MockHttpServletRequestBuilder deleteRequest(String code) {
		return deleteRequest(code, "REGISTERED_BY_MISTAKE");
	}

	private MockHttpServletRequestBuilder deleteRequest(String code, String deletionReason) {
		return delete("/api/v1/municipalities/by-code/{code}", code)
				.header("Authorization", adminAuthorization())
				.header("Deletion-Reason", deletionReason);
	}

	private MockHttpServletRequestBuilder validDelete(String code) {
		return deleteRequest(code).header("If-Match", STRONG_ETAG);
	}

	private static Stream<Arguments> ifMatchHeaderScenarios() {
		return Stream.of(
				Arguments.of(List.of(), (String) null),
				Arguments.of(List.of(""), ""),
				Arguments.of(List.of("not-an-etag"), "not-an-etag"),
				Arguments.of(List.of("*"), "*"),
				Arguments.of(List.of("\"one\", \"two\""), "\"one\", \"two\""),
				Arguments.of(List.of("\"one\"", "\"two\""), "\"one\",\"two\""));
	}

	private String adminAuthorization() {
		return "Bearer " + SecurityTestSupport.token(
				SecurityTestSupport.NOW.plusSeconds(60),
				Map.of(
						"roles", new String[] { "ADMIN" },
						"sub", "administrator-123"));
	}
}
