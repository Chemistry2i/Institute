package com.server.TIMS.documents.domain;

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
@Table(name = "official_document_requests")
public class OfficialDocumentRequest extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "template_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID templateId;

    @Column(name = "request_note", length = 1000)
    private String requestNote;

    @Column(name = "requested_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID requestedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DocumentRequestStatus status = DocumentRequestStatus.PENDING;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt = Instant.now();

    @Column(name = "decided_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID decidedBy;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "decision_note", length = 1000)
    private String decisionNote;

    @Column(name = "issued_document_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID issuedDocumentId;

    protected OfficialDocumentRequest() {
    }

    public OfficialDocumentRequest(UUID studentId, UUID templateId, String requestNote, UUID requestedBy) {
        this.studentId = studentId;
        this.templateId = templateId;
        this.requestNote = requestNote;
        this.requestedBy = requestedBy;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getTemplateId() { return templateId; }
    public String getRequestNote() { return requestNote; }
    public UUID getRequestedBy() { return requestedBy; }
    public DocumentRequestStatus getStatus() { return status; }
    public Instant getRequestedAt() { return requestedAt; }
    public UUID getDecidedBy() { return decidedBy; }
    public Instant getDecidedAt() { return decidedAt; }
    public String getDecisionNote() { return decisionNote; }
    public UUID getIssuedDocumentId() { return issuedDocumentId; }

    public void issue(UUID issuedDocumentId, UUID actorId, String decisionNote) {
        requirePending();
        UUID requiredIssuedDocumentId = java.util.Objects.requireNonNull(issuedDocumentId, "issuedDocumentId");
        UUID requiredActorId = java.util.Objects.requireNonNull(actorId, "actorId");
        this.issuedDocumentId = requiredIssuedDocumentId;
        decide(requiredActorId, decisionNote);
        status = DocumentRequestStatus.ISSUED;
    }

    public void decline(UUID actorId, String decisionNote) {
        requirePending();
        if (decisionNote == null || decisionNote.isBlank()) {
            throw new IllegalArgumentException("A reason is required to decline a document request");
        }
        decide(actorId, decisionNote);
        status = DocumentRequestStatus.DECLINED;
    }

    private void decide(UUID actorId, String decisionNote) {
        this.decidedBy = java.util.Objects.requireNonNull(actorId, "actorId");
        this.decidedAt = Instant.now();
        this.decisionNote = decisionNote;
    }

    private void requirePending() {
        if (status != DocumentRequestStatus.PENDING) {
            throw new IllegalStateException("Only pending document requests can be decided");
        }
    }
}
