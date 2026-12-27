package com.wilkom.citymanagementapi.audit.infrastructure.persistence;

import com.wilkom.citymanagementapi.audit.domain.MunicipalityDeletionAudit;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;

@Entity
@Table(name = "municipality_deletion_audit")
@Getter
public class MunicipalityDeletionAuditEntity {

	@Id
	@Column(name = "id", nullable = false)
	private UUID id;

	@Column(name = "municipality_id", nullable = false)
	private UUID municipalityId;

	@Column(name = "municipality_code", length = 10, nullable = false)
	private String municipalityCode;

	@Column(name = "municipality_name", length = 150, nullable = false)
	private String municipalityName;

	@Column(name = "administrator_issuer", nullable = false, columnDefinition = "text")
	private String administratorIssuer;

	@Column(name = "administrator_subject", nullable = false, columnDefinition = "text")
	private String administratorSubject;

	@Column(name = "deletion_reason", length = 32, nullable = false)
	private String deletionReason;

	@Column(name = "deleted_at", nullable = false)
	private Instant deletedAt;

	protected MunicipalityDeletionAuditEntity() {
	}

	public MunicipalityDeletionAuditEntity(MunicipalityDeletionAudit audit) {
		Objects.requireNonNull(audit, "Deletion audit is required");
		this.id = audit.id();
		this.municipalityId = audit.municipalityId();
		this.municipalityCode = audit.municipalityCode();
		this.municipalityName = audit.municipalityName();
		this.administratorIssuer = audit.administratorIssuer();
		this.administratorSubject = audit.administratorSubject();
		this.deletionReason = audit.deletionReason();
		this.deletedAt = audit.deletedAt();
	}
}
