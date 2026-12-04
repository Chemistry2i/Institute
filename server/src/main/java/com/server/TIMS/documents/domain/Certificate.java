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
@Table(name = "certificates")
public class Certificate extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "graduation_ceremony_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID graduationCeremonyId;

    @Column(name = "document_number", nullable = false, length = 60)
    private String documentNumber;

    @Column(name = "verification_code", nullable = false, length = 80)
    private String verificationCode;

    @Column(name = "programme_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID programmeId;

    @Column(name = "certificate_type", nullable = false, length = 60)
    private String certificateType;

    @Column(name = "award_classification", length = 60)
    private String awardClassification;

    @Column(name = "award_date", nullable = false)
    private java.time.LocalDate awardDate;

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

    protected Certificate() {}

    public Certificate(UUID studentId, UUID graduationCeremonyId, String documentNumber,
                       String verificationCode, UUID programmeId, String certificateType,
                       String awardClassification, java.time.LocalDate awardDate, UUID issuedBy) {
        this.studentId = studentId;
        this.graduationCeremonyId = graduationCeremonyId;
        this.documentNumber = documentNumber;
        this.verificationCode = verificationCode;
        this.programmeId = programmeId;
        this.certificateType = certificateType;
        this.awardClassification = awardClassification;
        this.awardDate = awardDate;
        this.issuedBy = issuedBy;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getGraduationCeremonyId() { return graduationCeremonyId; }
    public String getDocumentNumber() { return documentNumber; }
    public String getVerificationCode() { return verificationCode; }
    public UUID getProgrammeId() { return programmeId; }
    public String getCertificateType() { return certificateType; }
    public String getAwardClassification() { return awardClassification; }
    public java.time.LocalDate getAwardDate() { return awardDate; }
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