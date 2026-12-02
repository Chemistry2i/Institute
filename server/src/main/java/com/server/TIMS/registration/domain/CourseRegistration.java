package com.server.TIMS.registration.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

@Entity
@Table(name = "course_registrations")
public class CourseRegistration extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "course_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID courseUnitId;

    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "offering_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID offeringId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RegistrationStatus status = RegistrationStatus.REGISTERED;

    protected CourseRegistration() {
    }

    public CourseRegistration(UUID studentId, UUID courseUnitId, UUID academicPeriodId, UUID offeringId) {
        this.studentId = studentId;
        this.courseUnitId = courseUnitId;
        this.academicPeriodId = academicPeriodId;
        this.offeringId = offeringId;
    }

    public CourseRegistration(UUID studentId, UUID courseUnitId, UUID academicPeriodId) {
        this(studentId, courseUnitId, academicPeriodId, null);
    }

    public UUID getStudentId() { return studentId; }
    public UUID getCourseUnitId() { return courseUnitId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public UUID getOfferingId() { return offeringId; }
    public RegistrationStatus getStatus() { return status; }
    public void requestDrop() { if (status != RegistrationStatus.REGISTERED) throw new IllegalArgumentException("Only a registered course can be dropped"); status = RegistrationStatus.PENDING_DROP; }
    public void approveDrop() { if (status != RegistrationStatus.PENDING_DROP) throw new IllegalArgumentException("Course is not awaiting drop approval"); status = RegistrationStatus.DROPPED; }
}
