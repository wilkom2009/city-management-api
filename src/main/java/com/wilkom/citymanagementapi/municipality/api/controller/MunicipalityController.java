package com.wilkom.citymanagementapi.municipality.api.controller;

import java.net.URI;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import com.wilkom.citymanagementapi.municipality.api.request.CreateMunicipalityRequest;
import com.wilkom.citymanagementapi.municipality.api.response.MunicipalityResponse;
import com.wilkom.citymanagementapi.municipality.application.command.CreateMunicipalityCommand;
import com.wilkom.citymanagementapi.municipality.application.result.MunicipalityResult;
import com.wilkom.citymanagementapi.municipality.application.service.MunicipalityService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/municipalities")
@RequiredArgsConstructor
public class MunicipalityController {

	private final MunicipalityService municipalityService;

	@PostMapping
	public ResponseEntity<MunicipalityResponse> create(
			@RequestBody CreateMunicipalityRequest request,
			UriComponentsBuilder uriBuilder) {
		MunicipalityResult result = municipalityService.create(
				new CreateMunicipalityCommand(request.code(), request.name()));
		MunicipalityResponse response = toResponse(result);
		URI location = uriBuilder.path("/api/v1/municipalities/{id}")
				.buildAndExpand(result.id())
				.toUri();

		return ResponseEntity.created(location).body(response);
	}

	@GetMapping("/{id}")
	public MunicipalityResponse retrieve(@PathVariable UUID id) {
		return toResponse(municipalityService.retrieve(id));
	}

	private MunicipalityResponse toResponse(MunicipalityResult result) {
		return new MunicipalityResponse(result.id(), result.code(), result.name());
	}
}
