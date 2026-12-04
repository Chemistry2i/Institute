package com.server.TIMS.governance.domain;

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
@Table(name = "course_coverage_records")
public class CourseCoverageRecord extends InstitutionScopedEntity {
    @Column(name = "offering_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID offeringId;

    @Column(name = "academic_unit_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicUnitId;

    @Column(name = "lecturer_account_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID lecturerAccountId;

    @Column(name = "topic_title", nullable = false, length = 180)
    private String topicTitle;

    @Column(name = "planned_date", nullable = false)
    private LocalDate plannedDate;

    @Column(name = "actual_date")
    private LocalDate actualDate;

    @Column(nullable = false, length = 30)
    private String status = "SCHEDULED";

    @Column(name = "delay_reason", length = 500)
    private String delayReason;

    @Column(length = 500)
    private String notes;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected CourseCoverageRecord() {}

    public CourseCoverageRecord(UUID offeringId, UUID academicUnitId, UUID lecturerAccountId,
                                String topicTitle, LocalDate plannedDate, String notes) {
        this.offeringId = offeringId;
        this.academicUnitId = academicUnitId;
        this.lecturerAccountId = lecturerAccountId;
        this.topicTitle = topicTitle;
        this.plannedDate = plannedDate;
        this.notes = notes;
    }

    public UUID getOfferingId() { return offeringId; }
    public UUID getAcademicUnitId() { return academicUnitId; }
    public UUID getLecturerAccountId() { return lecturerAccountId; }
    public String getTopicTitle() { return topicTitle; }
    public LocalDate getPlannedDate() { return plannedDate; }
    public LocalDate getActualDate() { return actualDate; }
    public String getStatus() { return status; }
    public String getDelayReason() { return delayReason; }
    public String getNotes() { return notes; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void updateProgress(String status, LocalDate actualDate, String delayReason, String notes) {
        this.status = status;
        this.actualDate = actualDate;
        this.delayReason = delayReason;
        this.notes = notes;
        this.updatedAt = Instant.now();
    }
}
