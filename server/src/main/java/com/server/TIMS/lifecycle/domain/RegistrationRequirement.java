package com.server.TIMS.lifecycle.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "registration_requirements")
public class RegistrationRequirement extends InstitutionScopedEntity {
    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "require_active_student", nullable = false)
    private boolean requireActiveStudent = true;

    @Column(name = "require_enrolment_verified", nullable = false)
    private boolean requireEnrolmentVerified = false;

    @Column(name = "require_financial_clearance", nullable = false)
    private boolean requireFinancialClearance = true;

    @Column(name = "late_registration_allowed", nullable = false)
    private boolean lateRegistrationAllowed = false;

    @Column(name = "registration_deadline")
    private LocalDate registrationDeadline;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected RegistrationRequirement() {}

    public RegistrationRequirement(UUID academicPeriodId, boolean requireActiveStudent,
                                   boolean requireEnrolmentVerified, boolean requireFinancialClearance,
                                   boolean lateRegistrationAllowed, LocalDate registrationDeadline) {
        this.academicPeriodId = academicPeriodId;
        this.requireActiveStudent = requireActiveStudent;
        this.requireEnrolmentVerified = requireEnrolmentVerified;
        this.requireFinancialClearance = requireFinancialClearance;
        this.lateRegistrationAllowed = lateRegistrationAllowed;
        this.registrationDeadline = registrationDeadline;
    }

    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public boolean isRequireActiveStudent() { return requireActiveStudent; }
    public boolean isRequireEnrolmentVerified() { return requireEnrolmentVerified; }
    public boolean isRequireFinancialClearance() { return requireFinancialClearance; }
    public boolean isLateRegistrationAllowed() { return lateRegistrationAllowed; }
    public LocalDate getRegistrationDeadline() { return registrationDeadline; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void update(boolean requireActiveStudent, boolean requireEnrolmentVerified,
                       boolean requireFinancialClearance, boolean lateRegistrationAllowed,
                       LocalDate registrationDeadline) {
        this.requireActiveStudent = requireActiveStudent;
        this.requireEnrolmentVerified = requireEnrolmentVerified;
        this.requireFinancialClearance = requireFinancialClearance;
        this.lateRegistrationAllowed = lateRegistrationAllowed;
        this.registrationDeadline = registrationDeadline;
        this.updatedAt = Instant.now();
    }
}
