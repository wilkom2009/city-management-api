package com.wilkom.citymanagementapi.municipality.api.response;

import java.util.List;

public record MunicipalityPageResponse(
		List<MunicipalityResponse> content,
		int page,
		int size,
		long totalElements,
		int totalPages) {

	public MunicipalityPageResponse {
		content = List.copyOf(content);
	}
}

