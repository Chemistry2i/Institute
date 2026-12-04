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
@Table(name = "student_registrations")
public class StudentRegistration extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "programme_enrolment_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID programmeEnrolmentId;

    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "registration_type", nullable = false, length = 40)
    private String registrationType;

    @Column(name = "year_of_study", nullable = false)
    private int yearOfStudy = 1;

    @Column(name = "registration_status", nullable = false, length = 30)
    private String registrationStatus = "PENDING";

    @Column(name = "confirmation_reference", length = 60)
    private String confirmationReference;

    @Column(name = "registered_at", nullable = false)
    private Instant registeredAt = Instant.now();

    @Column(name = "approved_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    protected StudentRegistration() {}

    public StudentRegistration(UUID studentId, UUID programmeEnrolmentId, UUID academicPeriodId,
                               String registrationType, int yearOfStudy, UUID approvedBy) {
        this.studentId = studentId;
        this.programmeEnrolmentId = programmeEnrolmentId;
        this.academicPeriodId = academicPeriodId;
        this.registrationType = registrationType;
        this.yearOfStudy = yearOfStudy;
        this.approvedBy = approvedBy;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getProgrammeEnrolmentId() { return programmeEnrolmentId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public String getRegistrationType() { return registrationType; }
    public int getYearOfStudy() { return yearOfStudy; }
    public String getRegistrationStatus() { return registrationStatus; }
    public String getConfirmationReference() { return confirmationReference; }
    public Instant getRegisteredAt() { return registeredAt; }
    public UUID getApprovedBy() { return approvedBy; }
    public Instant getApprovedAt() { return approvedAt; }

    public void approve(UUID actorId, String confirmationReference) {
        this.registrationStatus = "APPROVED";
        this.confirmationReference = confirmationReference;
        this.approvedBy = actorId;
        this.approvedAt = Instant.now();
    }

    public void reject() {
        this.registrationStatus = "REJECTED";
    }
}