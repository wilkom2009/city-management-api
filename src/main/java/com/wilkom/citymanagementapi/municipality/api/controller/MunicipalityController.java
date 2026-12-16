package com.wilkom.citymanagementapi.municipality.api.controller;

import com.wilkom.citymanagementapi.municipality.application.command.MunicipalityRegistrationCommand;
import com.wilkom.citymanagementapi.municipality.application.result.MunicipalityRegistrationResult;
import com.wilkom.citymanagementapi.municipality.application.service.MunicipalityRegistrationService;
import com.wilkom.citymanagementapi.municipality.api.request.MunicipalityRegistrationRequest;
import com.wilkom.citymanagementapi.municipality.api.response.MunicipalityResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/municipalities")
@RequiredArgsConstructor
public class MunicipalityController {

	private final MunicipalityRegistrationService registrationService;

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
}
