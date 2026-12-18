package com.wilkom.citymanagementapi.municipality.application.exception;

public class InvalidMunicipalityCodeException extends RuntimeException {

	public InvalidMunicipalityCodeException() {
		super("Municipality code is invalid");
	}
}
