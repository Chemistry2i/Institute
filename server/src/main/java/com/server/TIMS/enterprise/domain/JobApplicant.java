package com.server.TIMS.enterprise.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "job_applicants")
public class JobApplicant extends InstitutionScopedEntity {
    @Column(name = "job_posting_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID jobPostingId;
    @Column(name = "full_name", nullable = false, length = 160)
    private String fullName;
    @Column(nullable = false, length = 160)
    private String email;
    @Column(length = 60)
    private String phone;
    @Column(nullable = false, length = 200)
    private String qualification;
    @Column(name = "interview_score")
    private Integer interviewScore;
    @Column(name = "panel_score", precision = 5, scale = 2)
    private java.math.BigDecimal panelScore;
    @Column(name = "panel_notes", length = 2000)
    private String panelNotes;
    @Column(name = "panel_members_json", length = 65535)
    private String panelMembersJson;
    @Column(name = "shortlisting_notes", length = 2000)
    private String shortlistingNotes;
    @Column(nullable = false, length = 30)
    private String status = "APPLIED";
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "converted_staff_account_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID convertedStaffAccountId;

    @Column(name = "converted_at")
    private Instant convertedAt;

    protected JobApplicant() {}

    public JobApplicant(UUID jobPostingId, String fullName, String email, String phone, String qualification) {
        this.jobPostingId = jobPostingId;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.qualification = qualification;
    }

    public void updateStatus(String status, Integer interviewScore, java.math.BigDecimal panelScore,
                             String panelNotes, String panelMembersJson, String shortlistingNotes) {
        if (convertedStaffAccountId != null && !"HIRED".equals(status)) {
            throw new IllegalArgumentException("A converted hired candidate must remain in the hired status");
        }
        this.status = status;
        if (interviewScore != null) this.interviewScore = interviewScore;
        if (panelScore != null) this.panelScore = panelScore;
        if (panelNotes != null) this.panelNotes = panelNotes;
        if (panelMembersJson != null) this.panelMembersJson = panelMembersJson;
        if (shortlistingNotes != null) this.shortlistingNotes = shortlistingNotes;
    }

    public void markConvertedToStaff(UUID staffAccountId) {
        if (!"HIRED".equals(status)) {
            throw new IllegalArgumentException("Only a hired candidate can be converted to staff");
        }
        if (convertedStaffAccountId != null) {
            throw new IllegalArgumentException("This hired candidate has already been converted to staff");
        }
        convertedStaffAccountId = java.util.Objects.requireNonNull(staffAccountId, "staffAccountId");
        convertedAt = Instant.now();
    }

    public UUID getJobPostingId() { return jobPostingId; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getQualification() { return qualification; }
    public Integer getInterviewScore() { return interviewScore; }
    public java.math.BigDecimal getPanelScore() { return panelScore; }
    public String getPanelNotes() { return panelNotes; }
    public String getPanelMembersJson() { return panelMembersJson; }
    public String getShortlistingNotes() { return shortlistingNotes; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public UUID getConvertedStaffAccountId() { return convertedStaffAccountId; }
    public Instant getConvertedAt() { return convertedAt; }
}
