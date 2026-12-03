package com.server.TIMS.scholarship.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "scholarship_applications", uniqueConstraints = {
    @UniqueConstraint(name = "uq_scholarship_applications_reference", columnNames = {"institution_id", "reference"}),
    @UniqueConstraint(name = "uq_scholarship_applications_period", columnNames = {
        "institution_id", "program_id", "student_id", "academic_period_id"
    })
})
public class ScholarshipApplication extends InstitutionScopedEntity {
    @Column(nullable = false, length = 40)
    private String reference;
    @Column(name = "program_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID programId;
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;
    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;
    @Column(name = "requested_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal requestedAmount;
    @Column(name = "personal_statement", nullable = false, length = 2000)
    private String personalStatement;
    @Column(name = "renewal_of_application_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID renewalOfApplicationId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ScholarshipApplicationStatus status = ScholarshipApplicationStatus.PENDING;
    @Column(name = "approved_amount", precision = 19, scale = 2)
    private BigDecimal approvedAmount;
    @Column(name = "decision_note", length = 1000)
    private String decisionNote;
    @Column(name = "created_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "reviewed_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reviewedBy;
    @Column(name = "reviewed_at")
    private Instant reviewedAt;
    @Column(name = "decided_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID decidedBy;
    @Column(name = "decided_at")
    private Instant decidedAt;

    protected ScholarshipApplication() {}

    public ScholarshipApplication(String reference, UUID programId, UUID studentId, UUID academicPeriodId,
                                  BigDecimal requestedAmount, String personalStatement,
                                  UUID renewalOfApplicationId, UUID createdBy) {
        this.reference = reference;
        this.programId = programId;
        this.studentId = studentId;
        this.academicPeriodId = academicPeriodId;
        this.requestedAmount = requestedAmount;
        this.personalStatement = personalStatement;
        this.renewalOfApplicationId = renewalOfApplicationId;
        this.createdBy = createdBy;
    }

    public String getReference() { return reference; }
    public UUID getProgramId() { return programId; }
    public UUID getStudentId() { return studentId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public BigDecimal getRequestedAmount() { return requestedAmount; }
    public String getPersonalStatement() { return personalStatement; }
    public UUID getRenewalOfApplicationId() { return renewalOfApplicationId; }
    public ScholarshipApplicationStatus getStatus() { return status; }
    public BigDecimal getApprovedAmount() { return approvedAmount; }
    public String getDecisionNote() { return decisionNote; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public UUID getReviewedBy() { return reviewedBy; }
    public Instant getReviewedAt() { return reviewedAt; }
    public UUID getDecidedBy() { return decidedBy; }
    public Instant getDecidedAt() { return decidedAt; }

    public void startReview(UUID actorId) {
        if (status != ScholarshipApplicationStatus.PENDING) {
            throw new IllegalArgumentException("Only pending scholarship applications can enter review");
        }
        status = ScholarshipApplicationStatus.UNDER_REVIEW;
        reviewedBy = actorId;
        reviewedAt = Instant.now();
    }

    public void decide(ScholarshipApplicationStatus status, BigDecimal approvedAmount, String note, UUID actorId) {
        if (this.status != ScholarshipApplicationStatus.PENDING
            && this.status != ScholarshipApplicationStatus.UNDER_REVIEW) {
            throw new IllegalArgumentException("Only open scholarship applications can be decided");
        }
        if (status != ScholarshipApplicationStatus.APPROVED && status != ScholarshipApplicationStatus.REJECTED) {
            throw new IllegalArgumentException("Decision must approve or reject the application");
        }
        this.status = status;
        this.approvedAmount = approvedAmount;
        this.decisionNote = note;
        this.decidedBy = actorId;
        this.decidedAt = Instant.now();
    }
}
