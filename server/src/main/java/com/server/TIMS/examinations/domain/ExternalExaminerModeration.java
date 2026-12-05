package com.server.TIMS.examinations.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "external_examiner_moderations", uniqueConstraints = {
    @UniqueConstraint(name = "uq_external_moderation_script",
        columnNames = {"institution_id", "grant_id", "script_code"})
})
public class ExternalExaminerModeration extends InstitutionScopedEntity {
    @Column(name = "grant_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID grantId;

    @Column(name = "script_code", nullable = false, length = 80)
    private String scriptCode;

    @Column(nullable = false, length = 24)
    private String decision;

    @Column(nullable = false, length = 1000)
    private String note;

    @Column(name = "examiner_name", nullable = false, length = 150)
    private String examinerName;

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt = Instant.now();

    protected ExternalExaminerModeration() {}

    public ExternalExaminerModeration(UUID grantId, String scriptCode, String decision,
                                      String note, String examinerName) {
        this.grantId = grantId;
        this.scriptCode = scriptCode;
        this.decision = decision;
        this.note = note;
        this.examinerName = examinerName;
    }

    public UUID getGrantId() { return grantId; }
    public String getScriptCode() { return scriptCode; }
    public String getDecision() { return decision; }
    public String getNote() { return note; }
    public String getExaminerName() { return examinerName; }
    public Instant getSubmittedAt() { return submittedAt; }
}
