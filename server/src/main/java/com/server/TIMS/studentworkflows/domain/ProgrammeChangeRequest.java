package com.server.TIMS.studentworkflows.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "programme_change_requests")
public class ProgrammeChangeRequest extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "from_programme_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID fromProgrammeId;

    @Column(name = "to_programme_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID toProgrammeId;

    @Column(nullable = false, length = 1000)
    private String reason;

    @Column(name = "academic_eligibility_notes", length = 500)
    private String academicEligibilityNotes;

    @Column(name = "credit_transfer_notes", length = 500)
    private String creditTransferNotes;

    @Column(nullable = false, length = 40)
    private String status = "SUBMITTED";

    @Column(name = "decision_notes", length = 500)
    private String decisionNotes;

    @Column(name = "reviewed_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ProgrammeChangeRequest() {}

    public ProgrammeChangeRequest(UUID studentId, UUID fromProgrammeId, UUID toProgrammeId, String reason) {
        this.studentId = studentId;
        this.fromProgrammeId = fromProgrammeId;
        this.toProgrammeId = toProgrammeId;
        this.reason = reason;
    }

    public void decide(String status, String decisionNotes, String eligibilityNotes, String creditNotes, UUID actorId) {
        this.status = status;
        this.decisionNotes = decisionNotes;
        if (eligibilityNotes != null) this.academicEligibilityNotes = eligibilityNotes;
        if (creditNotes != null) this.creditTransferNotes = creditNotes;
        this.reviewedBy = actorId;
        this.reviewedAt = Instant.now();
    }

    public UUID getStudentId() { return studentId; }
    public UUID getFromProgrammeId() { return fromProgrammeId; }
    public UUID getToProgrammeId() { return toProgrammeId; }
    public String getReason() { return reason; }
    public String getAcademicEligibilityNotes() { return academicEligibilityNotes; }
    public String getCreditTransferNotes() { return creditTransferNotes; }
    public String getStatus() { return status; }
    public String getDecisionNotes() { return decisionNotes; }
    public Instant getReviewedAt() { return reviewedAt; }
    public Instant getCreatedAt() { return createdAt; }
}
