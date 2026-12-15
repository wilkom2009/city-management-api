package com.wilkom.citymanagementapi.municipality.application.exception;

public class MunicipalityNotFoundException extends RuntimeException {

	public MunicipalityNotFoundException() {
		super("Municipality not found");
	}
}
