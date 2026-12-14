package com.wilkom.citymanagementapi.infrastructure.api.error;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import com.wilkom.citymanagementapi.municipality.application.exception.DuplicateMunicipalityCodeException;
import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityNotFoundException;
import com.wilkom.citymanagementapi.municipality.domain.exception.MunicipalityValidationException;

import lombok.extern.slf4j.Slf4j;

@RestControllerAdvice
@Slf4j
public class GlobalRestExceptionHandler {

	@ExceptionHandler({
			MunicipalityValidationException.class,
			BindException.class,
			HandlerMethodValidationException.class,
			HttpMessageNotReadableException.class,
			MissingServletRequestParameterException.class,
			MissingServletRequestPartException.class
	})
	public ResponseEntity<ProblemDetail> handleValidation() {
		return problem(HttpStatus.BAD_REQUEST, ApiErrorCode.VALIDATION_ERROR,
				"Request validation failed.");
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ProblemDetail> handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
		if (UUID.class.equals(exception.getRequiredType())) {
			return problem(HttpStatus.BAD_REQUEST, ApiErrorCode.INVALID_UUID,
					"The municipality identifier must be a valid UUID.");
		}
		return problem(HttpStatus.BAD_REQUEST, ApiErrorCode.VALIDATION_ERROR,
				"Request validation failed.");
	}

	@ExceptionHandler(MunicipalityNotFoundException.class)
	public ResponseEntity<ProblemDetail> handleMunicipalityNotFound() {
		return problem(HttpStatus.NOT_FOUND, ApiErrorCode.MUNICIPALITY_NOT_FOUND,
				"Municipality not found.");
	}

	@ExceptionHandler(DuplicateMunicipalityCodeException.class)
	public ResponseEntity<ProblemDetail> handleDuplicateMunicipalityCode() {
		return problem(HttpStatus.CONFLICT, ApiErrorCode.MUNICIPALITY_CODE_ALREADY_EXISTS,
				"Municipality code already exists.");
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ProblemDetail> handleUnexpectedFailure(Exception exception) {
		if (exception instanceof ErrorResponse errorResponse) {
			if (errorResponse.getStatusCode().is5xxServerError()) {
				HttpStatus status = HttpStatus.resolve(errorResponse.getStatusCode().value());
				if (status == null) {
					status = HttpStatus.INTERNAL_SERVER_ERROR;
				}
				log.error("Unexpected framework API failure", exception);
				return ResponseEntity.status(errorResponse.getStatusCode())
						.headers(errorResponse.getHeaders())
						.contentType(MediaType.APPLICATION_PROBLEM_JSON)
						.body(ApiProblemDetailFactory.create(status, ApiErrorCode.INTERNAL_SERVER_ERROR,
								"An unexpected error occurred."));
			}

			ProblemDetail problem = ProblemDetail.forStatus(errorResponse.getStatusCode());
			problem.setTitle(errorResponse.getBody().getTitle());
			problem.setDetail(errorResponse.getBody().getDetail());
			problem.setProperty("errorCode", ApiErrorCode.HTTP_ERROR.name());
			return ResponseEntity.status(errorResponse.getStatusCode())
					.headers(errorResponse.getHeaders())
					.contentType(MediaType.APPLICATION_PROBLEM_JSON)
					.body(problem);
		}

		log.error("Unexpected API failure", exception);
		return problem(HttpStatus.INTERNAL_SERVER_ERROR, ApiErrorCode.INTERNAL_SERVER_ERROR,
				"An unexpected error occurred.");
	}

	private ResponseEntity<ProblemDetail> problem(HttpStatus status, ApiErrorCode errorCode, String detail) {
		return ResponseEntity.status(status)
				.contentType(MediaType.APPLICATION_PROBLEM_JSON)
				.body(ApiProblemDetailFactory.create(status, errorCode, detail));
	}
}
