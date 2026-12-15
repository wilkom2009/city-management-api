package com.wilkom.citymanagementapi.municipality.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;

@Entity
@Table(name = "municipality")
@Getter
public class MunicipalityEntity {

	@Id
	@Column(name = "id", nullable = false)
	private UUID id;

	@Column(name = "code", length = 10, nullable = false, unique = true)
	private String code;

	@Column(name = "name", length = 150, nullable = false)
	private String name;

	protected MunicipalityEntity() {
	}

	public MunicipalityEntity(UUID id, String code, String name) {
		this.id = id;
		this.code = code;
		this.name = name;
	}
}
