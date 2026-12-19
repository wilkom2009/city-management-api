package com.wilkom.citymanagementapi.infrastructure.api.error;

import com.wilkom.citymanagementapi.municipality.application.exception.InvalidMunicipalityCodeException;
import com.wilkom.citymanagementapi.municipality.application.exception.InvalidMunicipalityListingQueryException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityCodeConflictException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityNotFoundException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Slf4j
@RestControllerAdvice
public class GlobalRestExceptionHandler {

	@ExceptionHandler(HttpMessageNotReadableException.class)
	ProblemDetail handleMalformedJson(HttpMessageNotReadableException exception) {
		return ApiProblemDetailFactory.create(HttpStatus.BAD_REQUEST, ApiErrorCode.INVALID_REQUEST,
				"The request could not be understood.");
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ProblemDetail handleValidation(MethodArgumentNotValidException exception) {
		ProblemDetail problem = ApiProblemDetailFactory.create(HttpStatus.BAD_REQUEST,
				ApiErrorCode.REQUEST_VALIDATION_FAILED,
				"One or more request fields are invalid.");
		List<Map<String, String>> errors = exception.getBindingResult().getFieldErrors().stream()
				.map(this::fieldError)
				.toList();
		problem.setProperty("errors", errors);
		return problem;
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	ProblemDetail handleInvalidMunicipalityId(MethodArgumentTypeMismatchException exception) {
		return ApiProblemDetailFactory.create(HttpStatus.BAD_REQUEST,
				ApiErrorCode.INVALID_MUNICIPALITY_ID,
				"The municipality identifier must be a UUID.");
	}

	@ExceptionHandler(MunicipalityNotFoundException.class)
	ProblemDetail handleNotFound(MunicipalityNotFoundException exception) {
		return ApiProblemDetailFactory.create(HttpStatus.NOT_FOUND,
				ApiErrorCode.MUNICIPALITY_NOT_FOUND,
				"No municipality exists for the supplied identifier.");
	}

	@ExceptionHandler(InvalidMunicipalityCodeException.class)
	ProblemDetail handleInvalidMunicipalityCode(InvalidMunicipalityCodeException exception) {
		return ApiProblemDetailFactory.create(HttpStatus.BAD_REQUEST,
				ApiErrorCode.INVALID_MUNICIPALITY_CODE,
				"The municipality code must contain 6-10 ASCII letters or digits.");
	}

	@ExceptionHandler(InvalidMunicipalityListingQueryException.class)
	ProblemDetail handleInvalidMunicipalityListing(
			InvalidMunicipalityListingQueryException exception) {
		return ApiProblemDetailFactory.create(HttpStatus.BAD_REQUEST, ApiErrorCode.INVALID_REQUEST,
				"The municipality listing query is invalid.");
	}

	@ExceptionHandler(MunicipalityCodeConflictException.class)
	ProblemDetail handleConflict(MunicipalityCodeConflictException exception) {
		return municipalityCodeConflict();
	}

	@ExceptionHandler(Exception.class)
	ResponseEntity<Object> handleUnexpected(Exception exception) {
		if (exception instanceof ErrorResponse errorResponse) {
			HttpStatusCode status = errorResponse.getStatusCode();
			if (status.is5xxServerError()) {
				return new ResponseEntity<>(internalServerError(exception, status),
						errorResponse.getHeaders(), status);
			}
			return new ResponseEntity<>(errorResponse.getBody(), errorResponse.getHeaders(), status);
		}
		return ResponseEntity.internalServerError().body(
				internalServerError(exception, HttpStatus.INTERNAL_SERVER_ERROR));
	}

	private ProblemDetail municipalityCodeConflict() {
		return ApiProblemDetailFactory.create(HttpStatus.CONFLICT,
				ApiErrorCode.MUNICIPALITY_CODE_CONFLICT,
				"A municipality with the normalized code already exists.");
	}

	private ProblemDetail internalServerError(Exception exception, HttpStatusCode status) {
		log.error("Unexpected API failure type={}", exception.getClass().getName());
		return ApiProblemDetailFactory.create(status, ApiErrorCode.INTERNAL_ERROR,
				"An unexpected error occurred.");
	}

	private Map<String, String> fieldError(FieldError error) {
		Map<String, String> result = new LinkedHashMap<>();
		result.put("field", error.getField());
		result.put("message", "The submitted value is invalid.");
		return result;
	}
}
