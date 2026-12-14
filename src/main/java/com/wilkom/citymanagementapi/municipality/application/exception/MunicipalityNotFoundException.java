package com.wilkom.citymanagementapi.municipality.application.exception;

import java.util.UUID;

public class MunicipalityNotFoundException extends RuntimeException {

	public MunicipalityNotFoundException(UUID id) {
		super("Municipality not found: " + id);
	}
}
