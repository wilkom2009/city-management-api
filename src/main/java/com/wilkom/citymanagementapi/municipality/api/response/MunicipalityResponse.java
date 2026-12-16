package com.wilkom.citymanagementapi.municipality.api.response;

import java.util.UUID;

public record MunicipalityResponse(UUID id, String code, String name) {
}
