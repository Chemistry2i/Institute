package com.server.TIMS.lifecycle.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "student_semester_registrations")
public class StudentSemesterRegistration extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "programme_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID programmeId;

    @Column(name = "year_of_study", nullable = false)
    private int yearOfStudy = 1;

    @Column(name = "academic_eligible", nullable = false)
    private boolean academicEligible = true;

    @Column(name = "financial_status", nullable = false, length = 40)
    private String financialStatus;

    @Column(nullable = false, length = 30)
    private String status = "REGISTERED";

    @Column(name = "confirmation_reference", nullable = false, length = 60)
    private String confirmationReference;

    @Column(name = "registered_at", nullable = false)
    private Instant registeredAt = Instant.now();

    @Column(name = "approved_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID approvedBy;

    protected StudentSemesterRegistration() {}

    public StudentSemesterRegistration(UUID studentId, UUID academicPeriodId, UUID programmeId,
                                       int yearOfStudy, boolean academicEligible, String financialStatus,
                                       String confirmationReference, UUID approvedBy) {
        this.studentId = studentId;
        this.academicPeriodId = academicPeriodId;
        this.programmeId = programmeId;
        this.yearOfStudy = yearOfStudy;
        this.academicEligible = academicEligible;
        this.financialStatus = financialStatus;
        this.confirmationReference = confirmationReference;
        this.approvedBy = approvedBy;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public UUID getProgrammeId() { return programmeId; }
    public int getYearOfStudy() { return yearOfStudy; }
    public boolean isAcademicEligible() { return academicEligible; }
    public String getFinancialStatus() { return financialStatus; }
    public String getStatus() { return status; }
    public String getConfirmationReference() { return confirmationReference; }
    public Instant getRegisteredAt() { return registeredAt; }
    public UUID getApprovedBy() { return approvedBy; }

    public void updateYearOfStudy(int yearOfStudy) {
        if (yearOfStudy < 1) throw new IllegalArgumentException("Year of study must be positive");
        this.yearOfStudy = yearOfStudy;
    }
}
