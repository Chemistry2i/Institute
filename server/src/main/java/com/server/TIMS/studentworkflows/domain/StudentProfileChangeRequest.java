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
@Table(name = "student_profile_change_requests")
public class StudentProfileChangeRequest extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "field_name", nullable = false, length = 60)
    private String fieldName;

    @Column(name = "current_value", length = 255)
    private String currentValue;

    @Column(name = "requested_value", nullable = false, length = 255)
    private String requestedValue;

    @Column(nullable = false, length = 600)
    private String reason;

    @Column(name = "supporting_reference", length = 255)
    private String supportingReference;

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

    protected StudentProfileChangeRequest() {}

    public StudentProfileChangeRequest(UUID studentId, String fieldName, String currentValue,
                                       String requestedValue, String reason, String supportingReference) {
        this.studentId = studentId;
        this.fieldName = fieldName;
        this.currentValue = currentValue;
        this.requestedValue = requestedValue;
        this.reason = reason;
        this.supportingReference = supportingReference;
    }

    public void decide(String status, String decisionNotes, UUID actorId) {
        this.status = status;
        this.decisionNotes = decisionNotes;
        this.reviewedBy = actorId;
        this.reviewedAt = Instant.now();
    }

    public UUID getStudentId() { return studentId; }
    public String getFieldName() { return fieldName; }
    public String getCurrentValue() { return currentValue; }
    public String getRequestedValue() { return requestedValue; }
    public String getReason() { return reason; }
    public String getSupportingReference() { return supportingReference; }
    public String getStatus() { return status; }
    public String getDecisionNotes() { return decisionNotes; }
    public Instant getCreatedAt() { return createdAt; }
}
