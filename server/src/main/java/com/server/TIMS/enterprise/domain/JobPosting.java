package com.server.TIMS.enterprise.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "job_postings")
public class JobPosting extends InstitutionScopedEntity {
    @Column(nullable = false, length = 40)
    private String code;
    @Column(nullable = false, length = 180)
    private String title;
    @Column(nullable = false, length = 140)
    private String department;
    @Column(name = "employment_type", nullable = false, length = 40)
    private String employmentType;
    @Column(name = "closes_on", nullable = false)
    private LocalDate closesOn;
    @Column(nullable = false, length = 30)
    private String status = "OPEN";
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected JobPosting() {}

    public JobPosting(String code, String title, String department, String employmentType, LocalDate closesOn) {
        this.code = code;
        this.title = title;
        this.department = department;
        this.employmentType = employmentType;
        this.closesOn = closesOn;
    }

    public String getCode() { return code; }
    public String getTitle() { return title; }
    public String getDepartment() { return department; }
    public String getEmploymentType() { return employmentType; }
    public LocalDate getClosesOn() { return closesOn; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
