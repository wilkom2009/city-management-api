package com.wilkom.citymanagementapi.municipality.infrastructure.persistence;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "municipalities")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MunicipalityEntity {

	@Id
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id;

	@Column(name = "code", nullable = false, length = 10)
	private String code;

	@Column(name = "name", nullable = false, length = 150)
	private String name;

	public MunicipalityEntity(UUID id, String code, String name) {
		this.id = id;
		this.code = code;
		this.name = name;
	}
}
