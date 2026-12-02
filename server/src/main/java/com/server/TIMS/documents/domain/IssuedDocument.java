package com.server.TIMS.documents.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "issued_documents")
public class IssuedDocument extends InstitutionScopedEntity {
    @Column(nullable = false, unique = true, length = 40)
    private String reference;

    @Column(name = "template_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID templateId;

    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "student_number", nullable = false, length = 30)
    private String studentNumber;

    @Column(name = "student_name", nullable = false, length = 170)
    private String studentName;

    @Column(name = "issued_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID issuedBy;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

    protected IssuedDocument() {
    }

    public IssuedDocument(String reference, UUID templateId, UUID studentId, String studentNumber,
                          String studentName, UUID issuedBy) {
        this.reference = reference;
        this.templateId = templateId;
        this.studentId = studentId;
        this.studentNumber = studentNumber;
        this.studentName = studentName;
        this.issuedBy = issuedBy;
        this.issuedAt = Instant.now();
    }

    public String getReference() { return reference; }
    public UUID getTemplateId() { return templateId; }
    public UUID getStudentId() { return studentId; }
    public String getStudentNumber() { return studentNumber; }
    public String getStudentName() { return studentName; }
    public UUID getIssuedBy() { return issuedBy; }
    public Instant getIssuedAt() { return issuedAt; }
}
