package com.wilkom.citymanagementapi.municipality.api.controller;

import java.util.Locale;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.wilkom.citymanagementapi.infrastructure.api.error.GlobalRestExceptionHandler;
import com.wilkom.citymanagementapi.municipality.application.command.CreateMunicipalityCommand;
import com.wilkom.citymanagementapi.municipality.application.exception.DuplicateMunicipalityCodeException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityNotFoundException;
import com.wilkom.citymanagementapi.municipality.application.result.MunicipalityResult;
import com.wilkom.citymanagementapi.municipality.application.service.MunicipalityService;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityEntity;
import com.wilkom.citymanagementapi.municipality.infrastructure.persistence.MunicipalityRepository;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MunicipalityControllerTest {

	private MunicipalityService municipalityService;
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		municipalityService = mock(MunicipalityService.class);
		mockMvc = MockMvcBuilders.standaloneSetup(new MunicipalityController(municipalityService))
				.setControllerAdvice(new GlobalRestExceptionHandler())
				.build();
	}

	@ParameterizedTest
	@ValueSource(strings = {"ABC123", "ABC1234", "ABC12345", "ABC123456", "ABC1234567"})
	void acceptsEveryValidCodeLengthThroughRealDomainValidation(String code) throws Exception {
		MunicipalityRepository municipalityRepository = mock(MunicipalityRepository.class);
		MunicipalityService realService = new MunicipalityService(municipalityRepository);
		MockMvc realDomainMockMvc = MockMvcBuilders.standaloneSetup(
						new MunicipalityController(realService))
				.setControllerAdvice(new GlobalRestExceptionHandler())
				.build();
		when(municipalityRepository.saveAndFlush(any(MunicipalityEntity.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		realDomainMockMvc.perform(post("/api/v1/municipalities")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"code\":\"" + code.toLowerCase(Locale.ROOT) + "\",\"name\":\"Valid name\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.code").value(code));
	}

	@ParameterizedTest
	@ValueSource(strings = {"ABC12", "ABC12345678", "ABC 12", "ABC-12"})
	void rejectsInvalidCodeLengthsAndCharactersThroughRealDomainValidation(String code) throws Exception {
		MunicipalityRepository municipalityRepository = mock(MunicipalityRepository.class);
		MunicipalityService realService = new MunicipalityService(municipalityRepository);
		MockMvc realDomainMockMvc = MockMvcBuilders.standaloneSetup(
						new MunicipalityController(realService))
				.setControllerAdvice(new GlobalRestExceptionHandler())
				.build();

		realDomainMockMvc.perform(post("/api/v1/municipalities")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"code\":\"" + code + "\",\"name\":\"Valid name\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(problemDetail(400, "Bad Request", "Request validation failed.",
						"VALIDATION_ERROR"));
		verifyNoInteractions(municipalityRepository);
	}

	@Test
	void createsMunicipalityAndReturnsCreatedContract() throws Exception {
		UUID id = UUID.randomUUID();
		when(municipalityService.create(any(CreateMunicipalityCommand.class)))
				.thenReturn(new MunicipalityResult(id, "ABC123", "São José"));

		mockMvc.perform(post("/api/v1/municipalities")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"code":" abc123 ","name":"  São José  "}
								"""))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", endsWith("/api/v1/municipalities/" + id)))
				.andExpect(jsonPath("$.id").value(id.toString()))
				.andExpect(jsonPath("$.code").value("ABC123"))
				.andExpect(jsonPath("$.name").value("São José"));

		verify(municipalityService).create(argThat(command ->
				" abc123 ".equals(command.code()) && "  São José  ".equals(command.name())));
	}

	@Test
	void rejectsMissingAndNullFields() throws Exception {
		MunicipalityRepository municipalityRepository = mock(MunicipalityRepository.class);
		MunicipalityService realService = new MunicipalityService(municipalityRepository);
		MockMvc realDomainMockMvc = MockMvcBuilders.standaloneSetup(
						new MunicipalityController(realService))
				.setControllerAdvice(new GlobalRestExceptionHandler())
				.build();

		for (String body : new String[] {
				"{\"name\":\"Valid name\"}",
				"{\"code\":\"ABC123\"}",
				"{\"code\":null,\"name\":\"Valid name\"}",
				"{\"code\":\"ABC123\",\"name\":null}"
		}) {
			realDomainMockMvc.perform(post("/api/v1/municipalities")
							.contentType(MediaType.APPLICATION_JSON)
							.content(body))
					.andExpect(status().isBadRequest())
				.andExpect(problemDetail(400, "Bad Request", "Request validation failed.",
						"VALIDATION_ERROR"));
		}

		verifyNoInteractions(municipalityRepository);
	}

	@Test
	void acceptsRealDomainValidationAtMaximumNameLength() throws Exception {
		MunicipalityRepository municipalityRepository = mock(MunicipalityRepository.class);
		MunicipalityService realService = new MunicipalityService(municipalityRepository);
		MockMvc realDomainMockMvc = MockMvcBuilders.standaloneSetup(
					new MunicipalityController(realService))
			.setControllerAdvice(new GlobalRestExceptionHandler())
			.build();
		String name = "A".repeat(150);
		when(municipalityRepository.saveAndFlush(any(MunicipalityEntity.class)))
			.thenAnswer(invocation -> invocation.getArgument(0));

		realDomainMockMvc.perform(post("/api/v1/municipalities")
					.contentType(MediaType.APPLICATION_JSON)
					.content("{\"code\":\"ABC123\",\"name\":\"" + name + "\"}"))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.code").value("ABC123"))
			.andExpect(jsonPath("$.name").value(name));
	}

	@Test
	void rejectsRealDomainValidationOverMaximumNameLength() throws Exception {
		MunicipalityRepository municipalityRepository = mock(MunicipalityRepository.class);
		MunicipalityService realService = new MunicipalityService(municipalityRepository);
		MockMvc realDomainMockMvc = MockMvcBuilders.standaloneSetup(
					new MunicipalityController(realService))
			.setControllerAdvice(new GlobalRestExceptionHandler())
			.build();

		realDomainMockMvc.perform(post("/api/v1/municipalities")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"code\":\"ABC123\",\"name\":\"" + "A".repeat(151) + "\"}"))
				.andExpect(status().isBadRequest())
			.andExpect(problemDetail(400, "Bad Request", "Request validation failed.",
					"VALIDATION_ERROR"));
		verifyNoInteractions(municipalityRepository);
	}

	@Test
	void rejectsEmptyRequestBodyAsMalformedRequest() throws Exception {
		mockMvc.perform(post("/api/v1/municipalities")
					.contentType(MediaType.APPLICATION_JSON)
					.content(""))
			.andExpect(status().isBadRequest())
			.andExpect(problemDetail(400, "Bad Request", "Request validation failed.",
					"VALIDATION_ERROR"));

		verifyNoInteractions(municipalityService);
	}

	@Test
	void rejectsUnsupportedMediaType() throws Exception {
		mockMvc.perform(post("/api/v1/municipalities")
					.contentType(MediaType.TEXT_PLAIN)
					.content("{\"code\":\"ABC123\",\"name\":\"Valid name\"}"))
			.andExpect(status().isUnsupportedMediaType())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.type").doesNotExist())
			.andExpect(jsonPath("$.title").value("Unsupported Media Type"))
			.andExpect(jsonPath("$.status").value(415))
			.andExpect(jsonPath("$.errorCode").value("HTTP_ERROR"));

		verifyNoInteractions(municipalityService);
	}

	@Test
	void retrievesExistingMunicipality() throws Exception {
		UUID id = UUID.randomUUID();
		when(municipalityService.retrieve(id))
				.thenReturn(new MunicipalityResult(id, "ABC123", "São José"));

		mockMvc.perform(get("/api/v1/municipalities/{id}", id))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id.toString()))
				.andExpect(jsonPath("$.code").value("ABC123"))
				.andExpect(jsonPath("$.name").value("São José"));

		verify(municipalityService).retrieve(id);
	}

	@Test
	void rejectsMalformedUuid() throws Exception {
		mockMvc.perform(get("/api/v1/municipalities/not-a-uuid"))
				.andExpect(status().isBadRequest())
				.andExpect(problemDetail(400, "Bad Request",
						"The municipality identifier must be a valid UUID.", "INVALID_UUID"));
	}

	@Test
	void mapsUnknownMunicipalityToNotFound() throws Exception {
		UUID id = UUID.randomUUID();
		when(municipalityService.retrieve(id)).thenThrow(new MunicipalityNotFoundException(id));

		mockMvc.perform(get("/api/v1/municipalities/{id}", id))
				.andExpect(status().isNotFound())
				.andExpect(problemDetail(404, "Not Found", "Municipality not found.",
						"MUNICIPALITY_NOT_FOUND"));
	}

	@Test
	void mapsDuplicateCodeToConflict() throws Exception {
		when(municipalityService.create(any(CreateMunicipalityCommand.class)))
				.thenThrow(new DuplicateMunicipalityCodeException());

		mockMvc.perform(post("/api/v1/municipalities")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"code\":\"ABC123\",\"name\":\"Valid name\"}"))
				.andExpect(status().isConflict())
				.andExpect(problemDetail(409, "Conflict", "Municipality code already exists.",
						"MUNICIPALITY_CODE_ALREADY_EXISTS"));
	}

	private static ResultMatcher problemDetail(int status, String title, String detail, String errorCode) {
		return result -> {
			content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON).match(result);
			jsonPath("$.type").doesNotExist().match(result);
			jsonPath("$.title").value(title).match(result);
			jsonPath("$.status").value(status).match(result);
			jsonPath("$.detail").value(detail).match(result);
			jsonPath("$.errorCode").value(errorCode).match(result);
		};
	}
}
