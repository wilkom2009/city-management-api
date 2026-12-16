package com.wilkom.citymanagementapi.municipality.api.request;

import com.wilkom.citymanagementapi.municipality.domain.Municipality;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class MunicipalityRegistrationRequestValidator
		implements ConstraintValidator<ValidMunicipalityRegistration, MunicipalityRegistrationRequest> {

	@Override
	public boolean isValid(
			MunicipalityRegistrationRequest request, ConstraintValidatorContext context) {
		if (request == null) {
			return true;
		}

		boolean invalidCode = request.code() != null && !Municipality.isValidCode(request.code());
		boolean invalidName = request.name() != null && !Municipality.isValidName(request.name());
		if (!invalidCode && !invalidName) {
			return true;
		}

		context.disableDefaultConstraintViolation();
		if (invalidCode) {
			context.buildConstraintViolationWithTemplate("Municipality code is invalid.")
					.addPropertyNode("code")
					.addConstraintViolation();
		}
		if (invalidName) {
			context.buildConstraintViolationWithTemplate("Municipality name is invalid.")
					.addPropertyNode("name")
					.addConstraintViolation();
		}
		return false;
	}
}
