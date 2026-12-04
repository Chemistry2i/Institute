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
@Table(name = "alumni_confirmations")
public class AlumniConfirmation extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "alumni_profile_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID alumniProfileId;

    @Column(name = "document_number", nullable = false, length = 60)
    private String documentNumber;

    @Column(name = "verification_code", nullable = false, length = 80)
    private String verificationCode;

    @Column(name = "graduation_date", nullable = false)
    private java.time.LocalDate graduationDate;

    @Column(name = "programme_name", nullable = false, length = 200)
    private String programmeName;

    @Column(name = "award_classification", length = 60)
    private String awardClassification;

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

    protected AlumniConfirmation() {}

    public AlumniConfirmation(UUID studentId, UUID alumniProfileId, String documentNumber,
                              String verificationCode, java.time.LocalDate graduationDate,
                              String programmeName, String awardClassification, UUID issuedBy) {
        this.studentId = studentId;
        this.alumniProfileId = alumniProfileId;
        this.documentNumber = documentNumber;
        this.verificationCode = verificationCode;
        this.graduationDate = graduationDate;
        this.programmeName = programmeName;
        this.awardClassification = awardClassification;
        this.issuedBy = issuedBy;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getAlumniProfileId() { return alumniProfileId; }
    public String getDocumentNumber() { return documentNumber; }
    public String getVerificationCode() { return verificationCode; }
    public java.time.LocalDate getGraduationDate() { return graduationDate; }
    public String getProgrammeName() { return programmeName; }
    public String getAwardClassification() { return awardClassification; }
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