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
@Table(name = "registration_confirmations")
public class RegistrationConfirmation extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "registration_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID registrationId;

    @Column(name = "document_number", nullable = false, length = 60)
    private String documentNumber;

    @Column(name = "verification_code", nullable = false, length = 80)
    private String verificationCode;

    @Column(name = "registration_type", nullable = false, length = 40)
    private String registrationType;

    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "programme_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID programmeId;

    @Column(name = "year_of_study") private Integer yearOfStudy;

    @Column(name = "course_units_csv", length = 2000)
    private String courseUnitsCsv;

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

    protected RegistrationConfirmation() {}

    public RegistrationConfirmation(UUID studentId, UUID registrationId, String documentNumber,
                                    String verificationCode, String registrationType,
                                    UUID academicPeriodId, UUID programmeId, Integer yearOfStudy,
                                    String courseUnitsCsv, UUID issuedBy) {
        this.studentId = studentId;
        this.registrationId = registrationId;
        this.documentNumber = documentNumber;
        this.verificationCode = verificationCode;
        this.registrationType = registrationType;
        this.academicPeriodId = academicPeriodId;
        this.programmeId = programmeId;
        this.yearOfStudy = yearOfStudy;
        this.courseUnitsCsv = courseUnitsCsv;
        this.issuedBy = issuedBy;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getRegistrationId() { return registrationId; }
    public String getDocumentNumber() { return documentNumber; }
    public String getVerificationCode() { return verificationCode; }
    public String getRegistrationType() { return registrationType; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public UUID getProgrammeId() { return programmeId; }
    public Integer getYearOfStudy() { return yearOfStudy; }
    public String getCourseUnitsCsv() { return courseUnitsCsv; }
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
}