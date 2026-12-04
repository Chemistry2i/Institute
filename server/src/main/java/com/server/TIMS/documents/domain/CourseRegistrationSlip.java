package com.server.TIMS.documents.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "course_registration_slips")
public class CourseRegistrationSlip extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "course_registration_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID courseRegistrationId;

    @Column(name = "document_number", nullable = false, length = 60)
    private String documentNumber;

    @Column(name = "verification_code", nullable = false, length = 80)
    private String verificationCode;

    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "course_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID courseUnitId;

    @Column(name = "course_code", nullable = false, length = 30)
    private String courseCode;

    @Column(name = "course_name", nullable = false, length = 200)
    private String courseName;

    @Column(name = "credit_units") private Integer creditUnits;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "ISSUED";

    @Column(name = "version_number", nullable = false)
    private int versionNumber = 1;

    @Column(name = "revoked_reason", length = 500)
    private String revokedReason;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt = Instant.now();

    @Column(name = "issued_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID issuedBy;

    protected CourseRegistrationSlip() {}

    public CourseRegistrationSlip(UUID studentId, UUID courseRegistrationId, String documentNumber,
                                  String verificationCode, UUID academicPeriodId, UUID courseUnitId,
                                  String courseCode, String courseName, Integer creditUnits, UUID issuedBy) {
        this(studentId, courseRegistrationId, documentNumber, verificationCode, academicPeriodId,
            courseUnitId, courseCode, courseName, creditUnits, issuedBy, 1);
    }

    public CourseRegistrationSlip(UUID studentId, UUID courseRegistrationId, String documentNumber,
                                  String verificationCode, UUID academicPeriodId, UUID courseUnitId,
                                  String courseCode, String courseName, Integer creditUnits, UUID issuedBy,
                                  int versionNumber) {
        this.studentId = studentId;
        this.courseRegistrationId = courseRegistrationId;
        this.documentNumber = documentNumber;
        this.verificationCode = verificationCode;
        this.academicPeriodId = academicPeriodId;
        this.courseUnitId = courseUnitId;
        this.courseCode = courseCode;
        this.courseName = courseName;
        this.creditUnits = creditUnits;
        this.issuedBy = issuedBy;
        this.versionNumber = versionNumber;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getCourseRegistrationId() { return courseRegistrationId; }
    public String getDocumentNumber() { return documentNumber; }
    public String getVerificationCode() { return verificationCode; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public UUID getCourseUnitId() { return courseUnitId; }
    public String getCourseCode() { return courseCode; }
    public String getCourseName() { return courseName; }
    public Integer getCreditUnits() { return creditUnits; }
    public String getStatus() { return status; }
    public int getVersionNumber() { return versionNumber; }
    public String getRevokedReason() { return revokedReason; }
    public Instant getIssuedAt() { return issuedAt; }
    public UUID getIssuedBy() { return issuedBy; }

    public void revoke(UUID actorId, String reason) {
        this.status = "REVOKED";
        this.revokedReason = reason;
    }

    public void reissue(UUID actorId) {
        this.versionNumber++;
        this.status = "REISSUED";
        this.revokedReason = null;
        this.issuedBy = actorId;
        this.issuedAt = Instant.now();
    }

    public void markDropped() {
        this.status = "DROPPED";
    }
}