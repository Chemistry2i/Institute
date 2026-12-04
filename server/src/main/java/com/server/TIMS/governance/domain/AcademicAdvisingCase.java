package com.server.TIMS.governance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "academic_advising_cases")
public class AcademicAdvisingCase extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "academic_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicUnitId;

    @Column(name = "advisor_account_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID advisorAccountId;

    @Column(name = "case_type", nullable = false, length = 30)
    private String caseType;

    @Column(nullable = false, length = 1000)
    private String summary;

    @Column(length = 1000)
    private String recommendation;

    @Column(nullable = false, length = 30)
    private String status = "OPEN";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected AcademicAdvisingCase() {}

    public AcademicAdvisingCase(UUID studentId, UUID academicUnitId, UUID advisorAccountId,
                                String caseType, String summary, String recommendation) {
        this.studentId = studentId;
        this.academicUnitId = academicUnitId;
        this.advisorAccountId = advisorAccountId;
        this.caseType = caseType;
        this.summary = summary;
        this.recommendation = recommendation;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getAcademicUnitId() { return academicUnitId; }
    public UUID getAdvisorAccountId() { return advisorAccountId; }
    public String getCaseType() { return caseType; }
    public String getSummary() { return summary; }
    public String getRecommendation() { return recommendation; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }

    public void updateStatus(String status, String recommendation) {
        this.status = status;
        if (recommendation != null && !recommendation.isBlank()) this.recommendation = recommendation;
    }
}
