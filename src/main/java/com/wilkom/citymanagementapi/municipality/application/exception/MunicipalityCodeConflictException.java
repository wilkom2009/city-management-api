package com.wilkom.citymanagementapi.municipality.application.exception;

public class MunicipalityCodeConflictException extends RuntimeException {

	public MunicipalityCodeConflictException() {
		super("Municipality code already exists");
	}
}
