package com.server.TIMS.studentworkflows.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "student_disciplinary_cases")
public class StudentDisciplinaryCase extends InstitutionScopedEntity {
    @Column(name = "case_reference", nullable = false, length = 60)
    private String caseReference;

    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(name = "incident_date", nullable = false)
    private LocalDate incidentDate;

    @Column(nullable = false, length = 1000)
    private String summary;

    @Column(name = "hearing_date")
    private LocalDate hearingDate;

    @Column(length = 500)
    private String outcome;

    @Column(nullable = false, length = 40)
    private String status = "OPEN";

    @Column(name = "created_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected StudentDisciplinaryCase() {}

    public StudentDisciplinaryCase(String caseReference, UUID studentId, String category, LocalDate incidentDate,
                                   String summary, LocalDate hearingDate, UUID createdBy) {
        this.caseReference = caseReference;
        this.studentId = studentId;
        this.category = category;
        this.incidentDate = incidentDate;
        this.summary = summary;
        this.hearingDate = hearingDate;
        this.createdBy = createdBy;
    }

    public void updateOutcome(String status, LocalDate hearingDate, String outcome) {
        this.status = status;
        if (hearingDate != null) this.hearingDate = hearingDate;
        this.outcome = outcome;
    }

    public String getCaseReference() { return caseReference; }
    public UUID getStudentId() { return studentId; }
    public String getCategory() { return category; }
    public LocalDate getIncidentDate() { return incidentDate; }
    public String getSummary() { return summary; }
    public LocalDate getHearingDate() { return hearingDate; }
    public String getOutcome() { return outcome; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
