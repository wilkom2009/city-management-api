package com.wilkom.citymanagementapi.municipality.api.request;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = MunicipalityRegistrationRequestValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidMunicipalityRegistration {

	String message() default "Municipality registration fields are invalid.";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};
}
