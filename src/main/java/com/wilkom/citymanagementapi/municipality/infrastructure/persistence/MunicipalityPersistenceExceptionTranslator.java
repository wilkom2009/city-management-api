package com.wilkom.citymanagementapi.municipality.infrastructure.persistence;

import com.wilkom.citymanagementapi.municipality.application.exception.MunicipalityCodeConflictException;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;

public final class MunicipalityPersistenceExceptionTranslator {

	private MunicipalityPersistenceExceptionTranslator() {
	}

	public static RuntimeException translate(DataIntegrityViolationException exception) {
		if (isMunicipalityCodeUniqueViolation(exception)) {
			return new MunicipalityCodeConflictException();
		}
		return exception;
	}

	private static boolean isMunicipalityCodeUniqueViolation(Throwable exception) {
		Throwable current = exception;
		while (current != null) {
			if (current instanceof ConstraintViolationException violation) {
				return "23505".equals(violation.getSQLState())
						&& "municipality_code_unique".equals(violation.getConstraintName());
			}
			current = current.getCause();
		}
		return false;
	}
}
