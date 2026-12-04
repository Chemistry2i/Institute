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
@Table(name = "student_credit_exemptions")
public class StudentCreditExemption extends InstitutionScopedEntity {
    @Column(name = "credit_transfer_request_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID creditTransferRequestId;
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;
    @Column(name = "programme_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID programmeId;
    @Column(name = "curriculum_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID curriculumId;
    @Column(name = "course_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID courseUnitId;
    @Column(name = "credits_awarded", nullable = false)
    private int creditsAwarded;
    @Column(name = "exemption_reference", nullable = false, length = 60)
    private String exemptionReference;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected StudentCreditExemption() {}

    public StudentCreditExemption(UUID requestId, UUID studentId, UUID programmeId, UUID courseUnitId,
                                  UUID curriculumId, int creditsAwarded, String reference) {
        this.creditTransferRequestId = requestId;
        this.studentId = studentId;
        this.programmeId = programmeId;
        this.curriculumId = curriculumId;
        this.courseUnitId = courseUnitId;
        this.creditsAwarded = creditsAwarded;
        this.exemptionReference = reference;
    }

    public UUID getCourseUnitId() { return courseUnitId; }
    public UUID getProgrammeId() { return programmeId; }
    public UUID getCurriculumId() { return curriculumId; }
    public int getCreditsAwarded() { return creditsAwarded; }
    public String getExemptionReference() { return exemptionReference; }
}
