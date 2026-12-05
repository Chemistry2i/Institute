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
@Table(name = "external_examiner_marksheet_signoffs", uniqueConstraints = {
    @UniqueConstraint(name = "uq_external_marksheet_signoff",
        columnNames = {"institution_id", "grant_id", "course_unit_id"})
})
public class ExternalExaminerMarksheetSignoff extends InstitutionScopedEntity {
    @Column(name = "grant_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID grantId;

    @Column(name = "course_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID courseUnitId;

    @Column(nullable = false, length = 24)
    private String decision;

    @Column(nullable = false, length = 1000)
    private String note;

    @Column(name = "examiner_name", nullable = false, length = 150)
    private String examinerName;

    @Column(name = "signed_at", nullable = false)
    private Instant signedAt = Instant.now();

    protected ExternalExaminerMarksheetSignoff() {}

    public ExternalExaminerMarksheetSignoff(UUID grantId, UUID courseUnitId, String decision,
                                            String note, String examinerName) {
        this.grantId = grantId;
        this.courseUnitId = courseUnitId;
        this.decision = decision;
        this.note = note;
        this.examinerName = examinerName;
    }

    public UUID getGrantId() { return grantId; }
    public UUID getCourseUnitId() { return courseUnitId; }
    public String getDecision() { return decision; }
    public String getNote() { return note; }
    public String getExaminerName() { return examinerName; }
    public Instant getSignedAt() { return signedAt; }
}
