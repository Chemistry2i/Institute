package com.server.TIMS.teaching.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "lecturer_contractual_loads", uniqueConstraints = {
    @UniqueConstraint(name = "uq_lecturer_contractual_load",
        columnNames = {"institution_id", "academic_period_id", "lecturer_id"})
})
public class LecturerContractualLoad extends InstitutionScopedEntity {
    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "lecturer_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID lecturerId;

    @Column(name = "contractual_contact_hours", nullable = false, precision = 8, scale = 2)
    private BigDecimal contractualContactHours;

    @Column(name = "updated_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID updatedBy;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected LecturerContractualLoad() {}

    public LecturerContractualLoad(UUID academicPeriodId, UUID lecturerId,
                                   BigDecimal contractualContactHours, UUID updatedBy) {
        this.academicPeriodId = academicPeriodId;
        this.lecturerId = lecturerId;
        this.contractualContactHours = contractualContactHours;
        this.updatedBy = updatedBy;
    }

    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public UUID getLecturerId() { return lecturerId; }
    public BigDecimal getContractualContactHours() { return contractualContactHours; }
    public UUID getUpdatedBy() { return updatedBy; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void update(BigDecimal hours, UUID actorId) {
        contractualContactHours = hours;
        updatedBy = actorId;
        updatedAt = Instant.now();
    }
}
