package com.server.TIMS.enterprise.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity(name = "EnterpriseAlumniCareerOutcome")
@Table(name = "alumni_career_outcomes")
public class AlumniCareerOutcome extends InstitutionScopedEntity {
    @Column(name = "alumni_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID alumniId;

    @Column(name = "employment_status", nullable = false, length = 40)
    private String employmentStatus;

    @Column(name = "employer_name", length = 200)
    private String employerName;

    @Column(name = "job_title", length = 160)
    private String jobTitle;

    @Column(length = 120)
    private String industry;

    @Column(name = "salary_band", length = 80)
    private String salaryBand;

    @Column(name = "further_study_institution", length = 200)
    private String furtherStudyInstitution;

    @Column(length = 1000)
    private String notes;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt = Instant.now();

    protected AlumniCareerOutcome() {}

    public AlumniCareerOutcome(UUID alumniId, String employmentStatus, String employerName, String jobTitle,
                               String industry, String salaryBand, String furtherStudyInstitution, String notes) {
        this.alumniId = alumniId;
        this.employmentStatus = employmentStatus;
        this.employerName = employerName;
        this.jobTitle = jobTitle;
        this.industry = industry;
        this.salaryBand = salaryBand;
        this.furtherStudyInstitution = furtherStudyInstitution;
        this.notes = notes;
    }

    public UUID getAlumniId() { return alumniId; }
    public String getEmploymentStatus() { return employmentStatus; }
    public String getEmployerName() { return employerName; }
    public String getJobTitle() { return jobTitle; }
    public String getIndustry() { return industry; }
    public String getSalaryBand() { return salaryBand; }
    public String getFurtherStudyInstitution() { return furtherStudyInstitution; }
    public String getNotes() { return notes; }
    public Instant getRecordedAt() { return recordedAt; }
}
