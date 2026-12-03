package com.server.TIMS.quality.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "quality_surveys")
public class QualitySurvey extends InstitutionScopedEntity {
    @Column(nullable = false, length = 180)
    private String title;

    @Column(nullable = false, length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "survey_type", nullable = false, length = 24)
    private QualitySurveyType surveyType;

    @Column(name = "course_offering_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID courseOfferingId;

    @Column(name = "programme_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID programmeId;

    @Column(name = "opens_on", nullable = false)
    private LocalDate opensOn;

    @Column(name = "closes_on", nullable = false)
    private LocalDate closesOn;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private QualitySurveyStatus status = QualitySurveyStatus.DRAFT;

    @Column(name = "created_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "opened_at")
    private Instant openedAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected QualitySurvey() {}

    public QualitySurvey(String title, String description, QualitySurveyType surveyType,
                         UUID courseOfferingId, UUID programmeId, LocalDate opensOn,
                         LocalDate closesOn, UUID createdBy) {
        this.title = title;
        this.description = description;
        this.surveyType = surveyType;
        this.courseOfferingId = courseOfferingId;
        this.programmeId = programmeId;
        this.opensOn = opensOn;
        this.closesOn = closesOn;
        this.createdBy = createdBy;
    }

    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public QualitySurveyType getSurveyType() { return surveyType; }
    public UUID getCourseOfferingId() { return courseOfferingId; }
    public UUID getProgrammeId() { return programmeId; }
    public LocalDate getOpensOn() { return opensOn; }
    public LocalDate getClosesOn() { return closesOn; }
    public QualitySurveyStatus getStatus() { return status; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getPublishedAt() { return publishedAt; }
    public Instant getOpenedAt() { return openedAt; }
    public Instant getClosedAt() { return closedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void updateDraft(String title, String description, UUID courseOfferingId,
                            UUID programmeId, LocalDate opensOn, LocalDate closesOn) {
        if (status != QualitySurveyStatus.DRAFT) {
            throw new IllegalArgumentException("Only draft surveys can be edited");
        }
        this.title = title;
        this.description = description;
        this.courseOfferingId = courseOfferingId;
        this.programmeId = programmeId;
        this.opensOn = opensOn;
        this.closesOn = closesOn;
        this.updatedAt = Instant.now();
    }

    public void open(LocalDate today) {
        if (status != QualitySurveyStatus.DRAFT) {
            throw new IllegalArgumentException("Only draft surveys can be opened");
        }
        if (today.isBefore(opensOn) || today.isAfter(closesOn)) {
            throw new IllegalArgumentException("Survey can only be opened within its response window");
        }
        status = QualitySurveyStatus.OPEN;
        openedAt = Instant.now();
        updatedAt = openedAt;
    }

    public void close() {
        if (status != QualitySurveyStatus.OPEN) {
            throw new IllegalArgumentException("Only open surveys can be closed");
        }
        status = QualitySurveyStatus.CLOSED;
        closedAt = Instant.now();
        updatedAt = closedAt;
    }

    public void publishResults() {
        if (status != QualitySurveyStatus.CLOSED) {
            throw new IllegalArgumentException("Survey results can only be published after the survey is closed");
        }
        status = QualitySurveyStatus.PUBLISHED;
        publishedAt = Instant.now();
        updatedAt = publishedAt;
    }
}
