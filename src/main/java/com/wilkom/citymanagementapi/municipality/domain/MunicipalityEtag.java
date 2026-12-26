package com.wilkom.citymanagementapi.municipality.domain;

import java.util.UUID;

public record MunicipalityEtag(UUID municipalityId, Long version) {

	public MunicipalityEtag {
		if (municipalityId == null) {
			throw new IllegalArgumentException("Municipality id is required");
		}
		if (version == null) {
			throw new IllegalArgumentException("Municipality version is required");
		}
	}

	public String value() {
		return "\"" + municipalityId + ":" + version + "\"";
	}
}
