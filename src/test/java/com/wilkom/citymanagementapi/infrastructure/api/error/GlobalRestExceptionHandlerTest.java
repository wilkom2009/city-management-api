package com.wilkom.citymanagementapi.infrastructure.api.error;

import java.util.UUID;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.wilkom.citymanagementapi.municipality.application.exception.DuplicateMunicipalityCodeException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityNotFoundException;
import com.wilkom.citymanagementapi.municipality.domain.exception.MunicipalityValidationException;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalRestExceptionHandlerTest {

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(new ErrorTestController())
				.setControllerAdvice(new GlobalRestExceptionHandler())
				.build();
	}

	@Test
	void mapsInvalidInputToStableValidationProblemDetails() throws Exception {
		mockMvc.perform(get("/errors/domain-validation"))
				.andExpect(status().isBadRequest())
				.andExpect(problemDetail(400, "Bad Request", "Request validation failed.", "VALIDATION_ERROR"));
	}

	@Test
	void mapsMalformedUuidToInvalidUuidProblemDetails() throws Exception {
		mockMvc.perform(get("/errors/municipalities/not-a-uuid"))
				.andExpect(status().isBadRequest())
				.andExpect(problemDetail(400, "Bad Request",
						"The municipality identifier must be a valid UUID.", "INVALID_UUID"));
	}

	@Test
	void mapsUnknownMunicipalityToNotFoundProblemDetails() throws Exception {
		mockMvc.perform(get("/errors/not-found"))
				.andExpect(status().isNotFound())
				.andExpect(problemDetail(404, "Not Found", "Municipality not found.", "MUNICIPALITY_NOT_FOUND"));
	}

	@Test
	void mapsDuplicateMunicipalityCodeToConflictProblemDetails() throws Exception {
		mockMvc.perform(get("/errors/duplicate"))
				.andExpect(status().isConflict())
				.andExpect(problemDetail(409, "Conflict", "Municipality code already exists.",
						"MUNICIPALITY_CODE_ALREADY_EXISTS"));
	}

	@Test
	void mapsUnexpectedFailureToNonDisclosingInternalServerProblemDetails() throws Exception {
		mockMvc.perform(get("/errors/unexpected"))
				.andExpect(status().isInternalServerError())
				.andExpect(problemDetail(500, "Internal Server Error", "An unexpected error occurred.",
						"INTERNAL_SERVER_ERROR"))
				.andExpect(content().string(org.hamcrest.Matchers.not(
						org.hamcrest.Matchers.containsString("sensitive database detail"))));
	}

	@Test
	void mapsUnexpectedIllegalArgumentExceptionToInternalServerError() throws Exception {
		mockMvc.perform(get("/errors/unexpected-argument"))
				.andExpect(status().isInternalServerError())
				.andExpect(problemDetail(500, "Internal Server Error", "An unexpected error occurred.",
						"INTERNAL_SERVER_ERROR"))
				.andExpect(content().string(org.hamcrest.Matchers.not(
						org.hamcrest.Matchers.containsString("sensitive argument detail"))));
	}

	@Test
	void preservesStandardHttpStatusAndHeaders() throws Exception {
		mockMvc.perform(get("/errors/method-not-allowed"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
						.string("Allow", "GET"))
				.andExpect(jsonPath("$.type").doesNotExist())
				.andExpect(jsonPath("$.title").value("Method Not Allowed"))
				.andExpect(jsonPath("$.status").value(405))
				.andExpect(jsonPath("$.errorCode").value("HTTP_ERROR"));
	}

	@Test
	void sanitizesUnexpectedFrameworkServerErrorAndPreservesStatusAndHeaders() throws Exception {
		mockMvc.perform(get("/errors/framework-server-error"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
						.string("Retry-After", "60"))
				.andExpect(jsonPath("$.type").doesNotExist())
				.andExpect(jsonPath("$.title").value("Service Unavailable"))
				.andExpect(jsonPath("$.status").value(503))
				.andExpect(jsonPath("$.detail").value("An unexpected error occurred."))
				.andExpect(jsonPath("$.errorCode").value("INTERNAL_SERVER_ERROR"))
				.andExpect(jsonPath("$.sensitive").doesNotExist())
				.andExpect(content().string(org.hamcrest.Matchers.not(
						org.hamcrest.Matchers.containsString("sensitive framework detail"))));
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

	@RestController
	static class ErrorTestController {

		@GetMapping("/errors/domain-validation")
		void domainValidation() {
			throw new MunicipalityValidationException("Invalid municipality input");
		}

		@GetMapping("/errors/municipalities/{id}")
		void municipality(@PathVariable UUID id) {
			throw new MunicipalityNotFoundException(id);
		}

		@GetMapping("/errors/not-found")
		void notFound() {
			throw new MunicipalityNotFoundException(UUID.randomUUID());
		}

		@GetMapping("/errors/duplicate")
		void duplicate() {
			throw new DuplicateMunicipalityCodeException();
		}

		@GetMapping("/errors/unexpected")
		void unexpected() {
			throw new IllegalStateException("sensitive database detail");
		}

		@GetMapping("/errors/unexpected-argument")
		void unexpectedArgument() {
			throw new IllegalArgumentException("sensitive argument detail");
		}

		@GetMapping("/errors/method-not-allowed")
		void methodNotAllowed() throws HttpRequestMethodNotSupportedException {
			throw new HttpRequestMethodNotSupportedException("POST", Set.of("GET"));
		}

		@GetMapping("/errors/framework-server-error")
		void frameworkServerError() {
			ProblemDetail body = ProblemDetail.forStatus(HttpStatus.SERVICE_UNAVAILABLE);
			body.setTitle("sensitive framework title");
			body.setDetail("sensitive framework detail");
			body.setProperty("sensitive", "database-secret");

			ErrorResponseException exception =
					new ErrorResponseException(HttpStatus.SERVICE_UNAVAILABLE, body, null);
			exception.getHeaders().add(HttpHeaders.RETRY_AFTER, "60");
			throw exception;
		}
	}
}
