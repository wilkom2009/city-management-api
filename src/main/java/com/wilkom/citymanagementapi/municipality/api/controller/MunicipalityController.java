package com.wilkom.citymanagementapi.municipality.api.controller;

import com.wilkom.citymanagementapi.municipality.application.command.MunicipalityRegistrationCommand;
import com.wilkom.citymanagementapi.municipality.application.command.MunicipalityListingQuery;
import com.wilkom.citymanagementapi.municipality.application.result.MunicipalityRegistrationResult;
import com.wilkom.citymanagementapi.municipality.application.service.MunicipalityRetrievalService;
import com.wilkom.citymanagementapi.municipality.application.service.MunicipalityRegistrationService;
import com.wilkom.citymanagementapi.municipality.api.request.MunicipalityRegistrationRequest;
import com.wilkom.citymanagementapi.municipality.api.request.MunicipalityListingRequest;
import com.wilkom.citymanagementapi.municipality.api.response.MunicipalityPageResponse;
import com.wilkom.citymanagementapi.municipality.api.response.MunicipalityResponse;
import com.wilkom.citymanagementapi.municipality.domain.Municipality;
import com.wilkom.citymanagementapi.municipality.domain.MunicipalityEtag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/municipalities")
@RequiredArgsConstructor
public class MunicipalityController {

	private final MunicipalityRegistrationService registrationService;
	private final MunicipalityRetrievalService retrievalService;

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

	private MunicipalityResponse toResponse(Municipality municipality) {
		return new MunicipalityResponse(
				municipality.id(), municipality.code(), municipality.name());
	}
}
