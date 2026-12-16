package com.wilkom.citymanagementapi.municipality.application.result;

import java.util.UUID;

public record MunicipalityRegistrationResult(UUID id, String code, String name) {
}
