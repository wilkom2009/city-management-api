package com.wilkom.citymanagementapi.infrastructure.api.error;

import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;

public final class ApiProblemDetailFactory {

	private ApiProblemDetailFactory() {
	}

	public static ProblemDetail create(HttpStatusCode status, ApiErrorCode errorCode, String detail) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setType(URI.create("about:blank"));
		HttpStatus resolvedStatus = HttpStatus.resolve(status.value());
		problem.setTitle(resolvedStatus == null ? "HTTP " + status.value()
				: resolvedStatus.getReasonPhrase());
		problem.setProperty("errorCode", errorCode.name());
		return problem;
	}
}
