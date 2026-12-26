package com.wilkom.citymanagementapi.infrastructure.api.error;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wilkom.citymanagementapi.municipality.application.exception.InvalidMunicipalityCodeException;
import com.wilkom.citymanagementapi.municipality.application.exception.InvalidIfMatchException;
import com.wilkom.citymanagementapi.municipality.application.exception.InvalidMunicipalityDeletionReasonException;
import com.wilkom.citymanagementapi.municipality.application.exception.InvalidMunicipalityListingQueryException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityCodeConflictException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityDependencyCheckUnavailableException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityInUseException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityNotFoundException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityVersionMismatchException;
import com.wilkom.citymanagementapi.municipality.application.exception.PreconditionRequiredException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.sql.SQLException;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

class GlobalRestExceptionHandlerTest {

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(new ApiErrorTestController())
				.setControllerAdvice(new GlobalRestExceptionHandler())
				.build();
	}

	@Test
	void malformedJsonUsesSanitizedInvalidRequestCode() throws Exception {
		mockMvc.perform(post("/test/malformed")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));
	}

	@Test
	void fieldValidationUsesStableCodeAndFieldMetadata() throws Exception {
		mockMvc.perform(post("/test/validation")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"code\":\"SENSITIVE123\",\"name\":\"Valid Name\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.type").value("about:blank"))
				.andExpect(jsonPath("$.title").value("Bad Request"))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.errorCode").value("REQUEST_VALIDATION_FAILED"))
				.andExpect(jsonPath("$.detail").value("One or more request fields are invalid."))
				.andExpect(jsonPath("$.errors[0].field").value("code"))
				.andExpect(jsonPath("$.errors[0].message").value("The submitted value is invalid."))
				.andExpect(content().string(not(containsString("SENSITIVE123"))));
	}

	@Test
	void unexpectedFailureUsesSanitizedInternalErrorDetails() throws Exception {
		mockMvc.perform(post("/test/failure")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isInternalServerError())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.type").value("about:blank"))
				.andExpect(jsonPath("$.title").value("Internal Server Error"))
				.andExpect(jsonPath("$.status").value(500))
				.andExpect(jsonPath("$.errorCode").value("INTERNAL_ERROR"))
				.andExpect(jsonPath("$.detail").value("An unexpected error occurred."))
				.andExpect(content().string(not(containsString("sensitive implementation detail"))));
	}

	@Test
	void frameworkServerErrorsAreSanitizedWithoutLosingStatusOrHeaders() throws Exception {
		mockMvc.perform(post("/test/framework-5xx"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(header().string("Retry-After", "30"))
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(503))
				.andExpect(jsonPath("$.title").value("Service Unavailable"))
				.andExpect(jsonPath("$.errorCode").value("INTERNAL_ERROR"))
				.andExpect(jsonPath("$.detail").value("An unexpected error occurred."))
				.andExpect(content().string(not(containsString("sensitive framework detail"))));
	}

	@Test
	void duplicateCodeUsesStableConflictCode() throws Exception {
		mockMvc.perform(post("/test/conflict")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isConflict())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.errorCode").value("MUNICIPALITY_CODE_CONFLICT"));
	}

	@Test
	void databaseConstraintViolationsAreNotTranslatedByTheHttpErrorHandler() throws Exception {
		mockMvc.perform(post("/test/unique-violation")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isInternalServerError())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errorCode").value("INTERNAL_ERROR"));
	}

	@Test
	void unrelatedDatabaseIntegrityFailuresRemainInternalErrors() throws Exception {
		mockMvc.perform(post("/test/database-failure")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isInternalServerError())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errorCode").value("INTERNAL_ERROR"));
	}

	@Test
	void unknownMunicipalityUsesStableNotFoundCode() throws Exception {
		mockMvc.perform(post("/test/not-found")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.errorCode").value("MUNICIPALITY_NOT_FOUND"));
	}

	@Test
	void invalidMunicipalityIdUsesItsStableBadRequestCode() throws Exception {
		mockMvc.perform(get("/test/municipality/not-a-uuid"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.errorCode").value("INVALID_MUNICIPALITY_ID"));
	}

	@Test
	void invalidMunicipalityCodeUsesSanitizedStableBadRequestCode() throws Exception {
		mockMvc.perform(get("/test/municipality-code/SENSITIVE-RAW-CODE"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.errorCode").value("INVALID_MUNICIPALITY_CODE"))
				.andExpect(jsonPath("$.detail")
						.value("The municipality code must contain 6-10 ASCII letters or digits."))
				.andExpect(content().string(not(containsString("SENSITIVE-RAW-CODE"))));
	}

	@Test
	void invalidMunicipalityListingUsesSanitizedRequestCode() throws Exception {
		mockMvc.perform(get("/test/municipality-listing/SENSITIVE-RAW-PAGE"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"))
				.andExpect(jsonPath("$.detail").value("The municipality listing query is invalid."))
				.andExpect(content().string(not(containsString("SENSITIVE-RAW-PAGE"))));
	}

	@Test
	void deletionProblemDetailsUseEveryApprovedErrorCode() throws Exception {
		for (ApiErrorCode code : new ApiErrorCode[] {
				ApiErrorCode.INVALID_DELETION_REASON,
				ApiErrorCode.INVALID_IF_MATCH,
				ApiErrorCode.MUNICIPALITY_IN_USE,
				ApiErrorCode.MUNICIPALITY_VERSION_MISMATCH,
				ApiErrorCode.PRECONDITION_REQUIRED,
				ApiErrorCode.DEPENDENCY_CHECK_UNAVAILABLE
		}) {
			mockMvc.perform(get("/test/problem/{errorCode}", code.name()))
					.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
					.andExpect(jsonPath("$.errorCode").value(code.name()))
					.andExpect(jsonPath("$.detail").value("Deletion request was rejected."));
		}
	}

	@Test
	void deletionExceptionsUseApprovedSanitizedProblemDetails() throws Exception {
		assertDeletionProblem("reason", HttpStatus.BAD_REQUEST,
				ApiErrorCode.INVALID_DELETION_REASON,
				"The deletion reason must be REGISTERED_BY_MISTAKE.");
		assertDeletionProblem("if-match", HttpStatus.BAD_REQUEST,
				ApiErrorCode.INVALID_IF_MATCH,
				"If-Match must contain exactly one syntactically valid strong ETag.");
		assertDeletionProblem("in-use", HttpStatus.CONFLICT,
				ApiErrorCode.MUNICIPALITY_IN_USE,
				"The municipality is referenced and cannot be deleted.");
		assertDeletionProblem("mismatch", HttpStatus.PRECONDITION_FAILED,
				ApiErrorCode.MUNICIPALITY_VERSION_MISMATCH,
				"The municipality version no longer matches the supplied condition.");
		assertDeletionProblem("precondition", HttpStatus.PRECONDITION_REQUIRED,
				ApiErrorCode.PRECONDITION_REQUIRED,
				"An If-Match precondition is required.");
		assertDeletionProblem("unavailable", HttpStatus.SERVICE_UNAVAILABLE,
				ApiErrorCode.DEPENDENCY_CHECK_UNAVAILABLE,
				"Municipality dependency verification is unavailable.");
	}

	@Test
	void unsupportedHttpMethodRetainsFrameworkStatus() throws Exception {
		mockMvc.perform(get("/test/conflict"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(header().string("Allow", containsString("POST")));
	}

	@RestController
	static class ApiErrorTestController {

		@PostMapping("/test/malformed")
		void malformed(@RequestBody TestPayload payload) {
		}

		@PostMapping("/test/validation")
		void validation(@Valid @RequestBody TestPayload payload) {
		}

		@PostMapping("/test/failure")
		void failure() {
			throw new RuntimeException("sensitive implementation detail");
		}

		@PostMapping("/test/framework-5xx")
		void frameworkFailure() {
			throw new FrameworkServiceUnavailableException();
		}

		@PostMapping("/test/conflict")
		void conflict() {
			throw new MunicipalityCodeConflictException();
		}

		@PostMapping("/test/unique-violation")
		void uniqueViolation() {
			SQLException sqlException = new SQLException("duplicate code", "23505");
			throw new DataIntegrityViolationException("database failure",
					new ConstraintViolationException("duplicate code", sqlException, "municipality_code_unique"));
		}

		@PostMapping("/test/database-failure")
		void databaseFailure() {
			throw new DataIntegrityViolationException("database failure",
					new ConstraintViolationException("invalid name", null, "municipality_name_length"));
		}

		@PostMapping("/test/not-found")
		void notFound() {
			throw new MunicipalityNotFoundException();
		}

		@GetMapping("/test/municipality/{id}")
		void municipality(@PathVariable UUID id) {
		}

		@GetMapping("/test/municipality-code/{code}")
		void municipalityCode(@PathVariable String code) {
			throw new InvalidMunicipalityCodeException();
		}

		@GetMapping("/test/municipality-listing/{rawPage}")
		void municipalityListing(@PathVariable String rawPage) {
			throw new InvalidMunicipalityListingQueryException();
		}

		@GetMapping("/test/problem/{errorCode}")
		ProblemDetail problem(@PathVariable ApiErrorCode errorCode) {
			return ApiProblemDetailFactory.create(
					HttpStatus.BAD_REQUEST, errorCode, "Deletion request was rejected.");
		}

		@PostMapping("/test/deletion/{failure}")
		void deletionFailure(@PathVariable String failure) {
			switch (failure) {
				case "reason" -> throw new InvalidMunicipalityDeletionReasonException();
				case "if-match" -> throw new InvalidIfMatchException();
				case "in-use" -> throw new MunicipalityInUseException();
				case "mismatch" -> throw new MunicipalityVersionMismatchException();
				case "precondition" -> throw new PreconditionRequiredException();
				case "unavailable" ->
						throw new MunicipalityDependencyCheckUnavailableException();
				default -> throw new IllegalArgumentException("Unknown test failure");
			}
		}
	}

	private void assertDeletionProblem(
			String failure, HttpStatus status, ApiErrorCode errorCode, String detail)
			throws Exception {
		mockMvc.perform(post("/test/deletion/{failure}", failure))
				.andExpect(status().is(status.value()))
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errorCode").value(errorCode.name()))
				.andExpect(jsonPath("$.detail").value(detail));
	}

	record TestPayload(@Pattern(regexp = "[A-Z0-9]{6,10}") String code, @NotBlank String name) {
	}

	static class FrameworkServiceUnavailableException extends RuntimeException implements ErrorResponse {

		private final HttpHeaders headers = new HttpHeaders();
		private final ProblemDetail body = ProblemDetail.forStatusAndDetail(
				HttpStatus.SERVICE_UNAVAILABLE, "sensitive framework detail");

		FrameworkServiceUnavailableException() {
			headers.set("Retry-After", "30");
		}

		@Override
		public HttpStatusCode getStatusCode() {
			return HttpStatus.SERVICE_UNAVAILABLE;
		}

		@Override
		public HttpHeaders getHeaders() {
			return headers;
		}

		@Override
		public ProblemDetail getBody() {
			return body;
		}
	}
}
