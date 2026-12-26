package com.wilkom.citymanagementapi.municipality.api.controller;

import java.io.IOException;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.wilkom.citymanagementapi.municipality.api.request.MunicipalityListingRequest;
import com.wilkom.citymanagementapi.municipality.api.request.MunicipalityRegistrationRequest;
import com.wilkom.citymanagementapi.municipality.api.response.MunicipalityPageResponse;
import com.wilkom.citymanagementapi.municipality.api.response.MunicipalityResponse;
import com.wilkom.citymanagementapi.municipality.application.command.MunicipalityDeletionCommand;
import com.wilkom.citymanagementapi.municipality.application.command.MunicipalityListingQuery;
import com.wilkom.citymanagementapi.municipality.application.command.MunicipalityRegistrationCommand;
import com.wilkom.citymanagementapi.municipality.application.exception.DeletionRequestBodyNotSupportedException;
import com.wilkom.citymanagementapi.municipality.application.result.MunicipalityRegistrationResult;
import com.wilkom.citymanagementapi.municipality.application.service.MunicipalityDeletionActor;
import com.wilkom.citymanagementapi.municipality.application.service.MunicipalityDeletionService;
import com.wilkom.citymanagementapi.municipality.application.service.MunicipalityRegistrationService;
import com.wilkom.citymanagementapi.municipality.application.service.MunicipalityRetrievalService;
import com.wilkom.citymanagementapi.municipality.domain.Municipality;
import com.wilkom.citymanagementapi.municipality.domain.MunicipalityEtag;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/municipalities")
@RequiredArgsConstructor
public class MunicipalityController {

	private final MunicipalityRegistrationService registrationService;
	private final MunicipalityRetrievalService retrievalService;
	private final MunicipalityDeletionService deletionService;

	@PostMapping
	public ResponseEntity<MunicipalityResponse> register(
			@Valid @RequestBody MunicipalityRegistrationRequest request) {
		MunicipalityRegistrationResult result = registrationService.register(
				new MunicipalityRegistrationCommand(request.code(), request.name()));
		MunicipalityResponse response = new MunicipalityResponse(result.id(), result.code(), result.name());
		var location = ServletUriComponentsBuilder.fromCurrentRequestUri()
				.path("/{id}")
				.buildAndExpand(result.id())
				.toUri();
		return ResponseEntity.created(location).body(response);
	}

	@GetMapping
	public ResponseEntity<MunicipalityPageResponse> list(
			@RequestParam MultiValueMap<String, String> parameters) {
		MunicipalityListingQuery query = MunicipalityListingRequest.from(parameters).toQuery();
		var result = retrievalService.list(query);
		MunicipalityPageResponse response = new MunicipalityPageResponse(
				result.getContent().stream().map(this::toResponse).toList(),
				result.getNumber(),
				result.getSize(),
				result.getTotalElements(),
				result.getTotalPages());
		return ResponseEntity.ok(response);
	}

	@GetMapping("/{id}")
	public ResponseEntity<MunicipalityResponse> retrieve(@PathVariable UUID id) {
		Municipality municipality = retrievalService.retrieve(id);
		return ResponseEntity.ok()
				.eTag(new MunicipalityEtag(municipality.id(), municipality.version()).value())
				.body(toResponse(municipality));
	}

	@GetMapping("/by-code/{code}")
	public ResponseEntity<MunicipalityResponse> retrieveByCode(@PathVariable String code) {
		Municipality municipality = retrievalService.retrieveByCode(code);
		return ResponseEntity.ok()
				.eTag(new MunicipalityEtag(municipality.id(), municipality.version()).value())
				.body(toResponse(municipality));
	}

	@DeleteMapping("/by-code/{code}")
	public ResponseEntity<Void> delete(
			@PathVariable String code,
			@RequestHeader(name = "Deletion-Reason", required = false) String deletionReason,
			@RequestHeader(name = "If-Match", required = false) String ifMatch,
			Authentication authentication,
			HttpServletRequest request) throws IOException {

		if (authentication == null
				|| !(authentication.getPrincipal() instanceof Jwt jwt)) {
			throw new AuthenticationCredentialsNotFoundException(
					"Validated JWT is required");
		}

		MunicipalityDeletionActor actor =
				MunicipalityDeletionActor.from(jwt);

		if (!authentication.getAuthorities()
				.contains(new SimpleGrantedAuthority("ROLE_ADMIN"))) {
			throw new AccessDeniedException("ADMIN role is required");
		}

		MunicipalityDeletionCommand command = new MunicipalityDeletionCommand(
				code,
				deletionReason,
				ifMatch,
				actor.issuer(),
				actor.subject());
		if (hasRequestBody(request)) {
			throw new DeletionRequestBodyNotSupportedException();
		}

		deletionService.delete(command);
		return ResponseEntity.noContent().build();
	}

	private MunicipalityResponse toResponse(Municipality municipality) {
		return new MunicipalityResponse(
				municipality.id(), municipality.code(), municipality.name());
	}

	private boolean hasRequestBody(HttpServletRequest request) throws IOException {
		long contentLength = request.getContentLengthLong();
		return contentLength > 0
				|| (contentLength < 0 && request.getInputStream().read() != -1);
	}
}
