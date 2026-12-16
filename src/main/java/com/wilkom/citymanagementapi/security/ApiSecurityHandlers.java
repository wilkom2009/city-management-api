package com.wilkom.citymanagementapi.security;

import com.wilkom.citymanagementapi.infrastructure.api.error.ApiErrorCode;
import com.wilkom.citymanagementapi.infrastructure.api.error.ApiProblemDetailFactory;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class ApiSecurityHandlers implements AuthenticationEntryPoint, AccessDeniedHandler {

	private final ObjectMapper objectMapper;
	private final BearerTokenAuthenticationEntryPoint bearerEntryPoint =
			new BearerTokenAuthenticationEntryPoint();
	private final BearerTokenAccessDeniedHandler bearerAccessDeniedHandler =
			new BearerTokenAccessDeniedHandler();

	public ApiSecurityHandlers(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException exception) throws IOException {
		bearerEntryPoint.commence(request, response, exception);
		sanitizeBearerChallenge(response, exception);
		if (exception instanceof OAuth2AuthenticationException oauth2Exception
				&& "invalid_request".equals(oauth2Exception.getError().getErrorCode())) {
			writeProblem(response, HttpStatus.BAD_REQUEST, ApiErrorCode.INVALID_REQUEST,
					"The request could not be understood.");
			return;
		}
		writeProblem(response, HttpStatus.UNAUTHORIZED, ApiErrorCode.UNAUTHENTICATED,
				"Authentication is required.");
	}

	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response,
			AccessDeniedException exception) throws IOException {
		bearerAccessDeniedHandler.handle(request, response, exception);
		writeProblem(response, HttpStatus.FORBIDDEN, ApiErrorCode.FORBIDDEN,
				"You are not authorized to perform this operation.");
	}

	private void writeProblem(HttpServletResponse response, HttpStatus status,
			ApiErrorCode errorCode, String detail) throws IOException {
		response.setStatus(status.value());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		objectMapper.writeValue(response.getOutputStream(),
				ApiProblemDetailFactory.create(status, errorCode, detail));
	}

	private void sanitizeBearerChallenge(HttpServletResponse response, AuthenticationException exception) {
		if (exception instanceof OAuth2AuthenticationException oauth2Exception) {
			String safeChallenge = switch (oauth2Exception.getError().getErrorCode()) {
				case "invalid_request" -> "Bearer error=\"invalid_request\"";
				case "invalid_token" -> "Bearer error=\"invalid_token\"";
				default -> "Bearer";
			};
			response.setHeader(HttpHeaders.WWW_AUTHENTICATE, safeChallenge);
		}
	}
}
