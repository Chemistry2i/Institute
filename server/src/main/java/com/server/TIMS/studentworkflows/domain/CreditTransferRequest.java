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
@Table(name = "credit_transfer_requests")
public class CreditTransferRequest extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "previous_institution", nullable = false, length = 200)
    private String previousInstitution;

    @Column(name = "previous_programme", nullable = false, length = 200)
    private String previousProgramme;

    @Column(name = "previous_course_code", nullable = false, length = 80)
    private String previousCourseCode;

    @Column(name = "previous_course_title", nullable = false, length = 200)
    private String previousCourseTitle;

    @Column(name = "previous_grade", nullable = false, length = 20)
    private String previousGrade;

    @Column(name = "credits_requested", nullable = false)
    private int creditsRequested;

    @Column(name = "target_course_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID targetCourseUnitId;

    @Column(name = "exemption_reference", length = 60)
    private String exemptionReference;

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

    protected CreditTransferRequest() {}

    public CreditTransferRequest(UUID studentId, String previousInstitution, String previousProgramme,
                                 String previousCourseCode, String previousCourseTitle, String previousGrade,
                                 int creditsRequested, UUID targetCourseUnitId) {
        this.studentId = studentId;
        this.previousInstitution = previousInstitution;
        this.previousProgramme = previousProgramme;
        this.previousCourseCode = previousCourseCode;
        this.previousCourseTitle = previousCourseTitle;
        this.previousGrade = previousGrade;
        this.creditsRequested = creditsRequested;
        this.targetCourseUnitId = targetCourseUnitId;
    }

    public void decide(String status, String exemptionReference, String decisionNotes, UUID actorId) {
        this.status = status;
        if (exemptionReference != null) this.exemptionReference = exemptionReference;
        this.decisionNotes = decisionNotes;
        this.reviewedBy = actorId;
        this.reviewedAt = Instant.now();
    }

    public UUID getStudentId() { return studentId; }
    public String getPreviousInstitution() { return previousInstitution; }
    public String getPreviousProgramme() { return previousProgramme; }
    public String getPreviousCourseCode() { return previousCourseCode; }
    public String getPreviousCourseTitle() { return previousCourseTitle; }
    public String getPreviousGrade() { return previousGrade; }
    public int getCreditsRequested() { return creditsRequested; }
    public UUID getTargetCourseUnitId() { return targetCourseUnitId; }
    public String getExemptionReference() { return exemptionReference; }
    public String getStatus() { return status; }
    public String getDecisionNotes() { return decisionNotes; }
    public Instant getReviewedAt() { return reviewedAt; }
    public Instant getCreatedAt() { return createdAt; }
}
