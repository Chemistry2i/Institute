package com.server.TIMS.admissions.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "admission_education_records", uniqueConstraints = {
    @UniqueConstraint(name = "uq_admission_education_level",
        columnNames = {"institution_id", "application_id", "education_level"})
})
public class AdmissionEducationRecord extends InstitutionScopedEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private AdmissionApplication application;

    @Column(name = "education_level", nullable = false, length = 10)
    private String level;

    @Column(name = "school_name", nullable = false, length = 180)
    private String schoolName;

    @Column(name = "centre_number", nullable = false, length = 40)
    private String centreNumber;

    @Column(name = "candidate_number", nullable = false, length = 40)
    private String candidateNumber;

    @Column(name = "completion_year", nullable = false)
    private int completionYear;

    @OneToMany(mappedBy = "educationRecord", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AdmissionAcademicResult> academicResults = new ArrayList<>();

    protected AdmissionEducationRecord() {
    }

    public AdmissionEducationRecord(AdmissionApplication application, String level, String schoolName,
                                    String centreNumber, String candidateNumber, int completionYear) {
        this.application = application;
        this.level = level;
        this.schoolName = schoolName;
        this.centreNumber = centreNumber;
        this.candidateNumber = candidateNumber;
        this.completionYear = completionYear;
        if (application.getInstitutionId() != null) {
            assignInstitutionId(application.getInstitutionId());
        }
    }

    public void addAcademicResult(String subject, String grade, String examinationBody) {
        academicResults.add(new AdmissionAcademicResult(application, this, subject, grade, examinationBody));
    }

    public String getLevel() { return level; }
    public String getSchoolName() { return schoolName; }
    public String getCentreNumber() { return centreNumber; }
    public String getCandidateNumber() { return candidateNumber; }
    public int getCompletionYear() { return completionYear; }
    public List<AdmissionAcademicResult> getAcademicResults() { return academicResults; }
}
