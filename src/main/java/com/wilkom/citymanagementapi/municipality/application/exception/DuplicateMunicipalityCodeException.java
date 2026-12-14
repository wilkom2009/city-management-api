package com.wilkom.citymanagementapi.municipality.application.exception;

public class DuplicateMunicipalityCodeException extends RuntimeException {

	public DuplicateMunicipalityCodeException() {
		super("Municipality code already exists");
	}
}
