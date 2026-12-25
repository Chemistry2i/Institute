package com.server.TIMS.admissions.applicant.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "admission_application_drafts")
public class AdmissionApplicationDraft {
    @Id
    @Column(length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID id = UUID.randomUUID();

    @Column(name = "institution_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID institutionId;

    @Column(name = "applicant_account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID applicantAccountId;

    @Column(name = "intake", length = 120)
    private String intake;

    @Column(name = "programme_name", length = 200)
    private String programmeName;

    @Column(name = "current_step", nullable = false)
    private int currentStep = 1;

    @Column(name = "payload_json", nullable = false, columnDefinition = "TEXT")
    private String payloadJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected AdmissionApplicationDraft() {}

    public AdmissionApplicationDraft(UUID institutionId, UUID applicantAccountId,
                                     String intake, String programmeName,
                                     int currentStep, String payloadJson) {
        this.institutionId = institutionId;
        this.applicantAccountId = applicantAccountId;
        this.intake = intake;
        this.programmeName = programmeName;
        this.currentStep = Math.max(1, currentStep);
        this.payloadJson = payloadJson;
    }

    public void update(String intake, String programmeName, int currentStep, String payloadJson) {
        this.intake = intake;
        this.programmeName = programmeName;
        this.currentStep = Math.max(1, currentStep);
        this.payloadJson = payloadJson;
        this.updatedAt = Instant.now();
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (this.createdAt == null) this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getInstitutionId() { return institutionId; }
    public UUID getApplicantAccountId() { return applicantAccountId; }
    public String getIntake() { return intake; }
    public String getProgrammeName() { return programmeName; }
    public int getCurrentStep() { return currentStep; }
    public String getPayloadJson() { return payloadJson; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
