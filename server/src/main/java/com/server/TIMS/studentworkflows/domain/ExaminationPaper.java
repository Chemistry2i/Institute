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
@Table(name = "examination_papers")
public class ExaminationPaper extends InstitutionScopedEntity {
    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "course_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID courseUnitId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(name = "version_number", nullable = false)
    private int versionNumber = 1;

    @Column(name = "moderation_notes", length = 600)
    private String moderationNotes;

    @Column(nullable = false, length = 40)
    private String status = "DRAFT";

    @Column(name = "submitted_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID submittedBy;

    @Column(name = "approved_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID approvedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ExaminationPaper() {}

    public ExaminationPaper(UUID academicPeriodId, UUID courseUnitId, String title, int versionNumber,
                            String moderationNotes, UUID submittedBy) {
        this.academicPeriodId = academicPeriodId;
        this.courseUnitId = courseUnitId;
        this.title = title;
        this.versionNumber = versionNumber;
        this.moderationNotes = moderationNotes;
        this.submittedBy = submittedBy;
    }

    public void moderate(String status, String moderationNotes, UUID actorId) {
        this.status = status;
        if (moderationNotes != null) this.moderationNotes = moderationNotes;
        if ("APPROVED".equals(status)) this.approvedBy = actorId;
    }

    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public UUID getCourseUnitId() { return courseUnitId; }
    public String getTitle() { return title; }
    public int getVersionNumber() { return versionNumber; }
    public String getModerationNotes() { return moderationNotes; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
