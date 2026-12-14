package com.wilkom.citymanagementapi.infrastructure.api.error;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

public final class ApiProblemDetailFactory {

	private ApiProblemDetailFactory() {
	}

	public static ProblemDetail create(HttpStatus status, ApiErrorCode errorCode, String detail) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setTitle(status.getReasonPhrase());
		problem.setProperty("errorCode", errorCode.name());
		return problem;
	}
}
