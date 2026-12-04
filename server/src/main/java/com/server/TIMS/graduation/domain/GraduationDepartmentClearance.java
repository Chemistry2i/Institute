package com.server.TIMS.graduation.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "graduation_department_clearances")
public class GraduationDepartmentClearance extends InstitutionScopedEntity {
    @Column(name = "candidate_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID candidateId;

    @Column(name = "department_code", nullable = false, length = 40)
    private String departmentCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private GraduationClearanceStatus status = GraduationClearanceStatus.PENDING;

    @Column(length = 1200)
    private String note;

    @Column(name = "reviewed_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    protected GraduationDepartmentClearance() {}

    public GraduationDepartmentClearance(UUID candidateId, String departmentCode) {
        this.candidateId = candidateId;
        this.departmentCode = departmentCode;
    }

    public UUID getCandidateId() { return candidateId; }
    public String getDepartmentCode() { return departmentCode; }
    public GraduationClearanceStatus getStatus() { return status; }
    public String getNote() { return note; }
    public UUID getReviewedBy() { return reviewedBy; }
    public Instant getReviewedAt() { return reviewedAt; }

    public void decide(GraduationClearanceStatus status, String note, UUID reviewer) {
        this.status = status;
        this.note = note;
        this.reviewedBy = reviewer;
        this.reviewedAt = Instant.now();
    }
}
