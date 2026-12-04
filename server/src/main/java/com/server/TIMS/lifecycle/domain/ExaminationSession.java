package com.server.TIMS.lifecycle.domain;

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
@Table(name = "examination_sessions")
public class ExaminationSession extends InstitutionScopedEntity {
    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(nullable = false, length = 40)
    private String code;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(name = "starts_on", nullable = false)
    private LocalDate startsOn;

    @Column(name = "ends_on", nullable = false)
    private LocalDate endsOn;

    @Column(nullable = false, length = 30)
    private String status = "OPEN";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ExaminationSession() {}

    public ExaminationSession(UUID academicPeriodId, String code, String title, LocalDate startsOn, LocalDate endsOn) {
        this.academicPeriodId = academicPeriodId;
        this.code = code;
        this.title = title;
        this.startsOn = startsOn;
        this.endsOn = endsOn;
    }

    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public String getCode() { return code; }
    public String getTitle() { return title; }
    public LocalDate getStartsOn() { return startsOn; }
    public LocalDate getEndsOn() { return endsOn; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }

    public void close() { this.status = "CLOSED"; }
}
