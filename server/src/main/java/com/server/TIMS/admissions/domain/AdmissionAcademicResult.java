package com.server.TIMS.admissions.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "admission_academic_results")
public class AdmissionAcademicResult extends InstitutionScopedEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private AdmissionApplication application;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "education_record_id")
    private AdmissionEducationRecord educationRecord;

    @Column(nullable = false, length = 100)
    private String subject;

    @Column(nullable = false, length = 30)
    private String grade;

    @Column(name = "examination_body", nullable = false, length = 80)
    private String examinationBody;

    protected AdmissionAcademicResult() {
    }

    public AdmissionAcademicResult(AdmissionApplication application, String subject, String grade, String examinationBody) {
        this(application, null, subject, grade, examinationBody);
    }

    public AdmissionAcademicResult(AdmissionApplication application, AdmissionEducationRecord educationRecord,
                                   String subject, String grade, String examinationBody) {
        this.application = application;
        this.educationRecord = educationRecord;
        this.subject = subject;
        this.grade = grade;
        this.examinationBody = examinationBody;
        if (application.getInstitutionId() != null) {
            assignInstitutionId(application.getInstitutionId());
        }
    }

    public String getSubject() { return subject; }
    public String getGrade() { return grade; }
    public String getExaminationBody() { return examinationBody; }
}
