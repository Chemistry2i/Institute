package com.server.TIMS.accommodation.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "accommodation_applications", uniqueConstraints = {
    @UniqueConstraint(name = "uq_accommodation_applications_tenant_id", columnNames = {"institution_id", "id"}),
    @UniqueConstraint(name = "uq_accommodation_applications_student_period",
        columnNames = {"institution_id", "student_id", "academic_period_id"})
})
public class AccommodationApplication extends InstitutionScopedEntity {
    @Column(nullable = false, length = 40)
    private String reference;
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;
    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;
    @Column(name = "preferred_residence_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID preferredResidenceId;
    @Column(name = "request_note", nullable = false, length = 2000)
    private String requestNote;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccommodationApplicationStatus status = AccommodationApplicationStatus.PENDING;
    @Column(name = "decision_note", length = 1000)
    private String decisionNote;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "reviewed_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reviewedBy;
    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    protected AccommodationApplication() {}

    public AccommodationApplication(String reference, UUID studentId, UUID academicPeriodId,
                                    UUID preferredResidenceId, String requestNote) {
        this.reference = reference;
        this.studentId = studentId;
        this.academicPeriodId = academicPeriodId;
        this.preferredResidenceId = preferredResidenceId;
        this.requestNote = requestNote;
    }

    public String getReference() { return reference; }
    public UUID getStudentId() { return studentId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public UUID getPreferredResidenceId() { return preferredResidenceId; }
    public String getRequestNote() { return requestNote; }
    public AccommodationApplicationStatus getStatus() { return status; }
    public String getDecisionNote() { return decisionNote; }
    public Instant getCreatedAt() { return createdAt; }
    public UUID getReviewedBy() { return reviewedBy; }
    public Instant getReviewedAt() { return reviewedAt; }

    public void decide(AccommodationApplicationStatus status, String note, UUID reviewerId) {
        if (this.status != AccommodationApplicationStatus.PENDING) {
            throw new IllegalArgumentException("Only pending housing applications can be decided");
        }
        if (status != AccommodationApplicationStatus.APPROVED && status != AccommodationApplicationStatus.REJECTED) {
            throw new IllegalArgumentException("Decision must approve or reject the housing application");
        }
        this.status = status;
        this.decisionNote = note;
        this.reviewedBy = reviewerId;
        this.reviewedAt = Instant.now();
    }

    public void withdraw() {
        if (status != AccommodationApplicationStatus.PENDING) {
            throw new IllegalArgumentException("Only pending housing applications can be withdrawn");
        }
        status = AccommodationApplicationStatus.WITHDRAWN;
    }
}
