package com.server.TIMS.common.domain;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Objects;
import java.util.UUID;

@MappedSuperclass
public abstract class InstitutionScopedEntity extends BaseEntity {
    @Column(name = "institution_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID institutionId;

    protected InstitutionScopedEntity() {
    }

    protected InstitutionScopedEntity(UUID id) {
        super(id);
    }

    public UUID getInstitutionId() {
        return institutionId;
    }

    public void assignInstitutionId(UUID institutionId) {
        Objects.requireNonNull(institutionId, "institutionId");
        if (this.institutionId != null && !this.institutionId.equals(institutionId)) {
            throw new IllegalStateException("An entity cannot be reassigned to another institution");
        }
        this.institutionId = institutionId;
    }
}
