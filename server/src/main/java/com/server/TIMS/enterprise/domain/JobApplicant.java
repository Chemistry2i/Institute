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
    @Column(nullable = false, length = 30)
    private String status = "APPLIED";
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected JobApplicant() {}

    public JobApplicant(UUID jobPostingId, String fullName, String email, String phone, String qualification) {
        this.jobPostingId = jobPostingId;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.qualification = qualification;
    }

    public void updateStatus(String status, Integer interviewScore) {
        this.status = status;
        if (interviewScore != null) this.interviewScore = interviewScore;
    }

    public UUID getJobPostingId() { return jobPostingId; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getQualification() { return qualification; }
    public Integer getInterviewScore() { return interviewScore; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
