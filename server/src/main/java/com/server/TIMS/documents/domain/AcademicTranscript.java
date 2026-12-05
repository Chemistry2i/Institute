package com.server.TIMS.documents.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "academic_transcripts")
public class AcademicTranscript extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "document_number", nullable = false, length = 60)
    private String documentNumber;

    @Column(name = "verification_code", nullable = false, length = 80)
    private String verificationCode;

    @Column(name = "programme_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID programmeId;

    @Column(name = "academic_period_start_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodStartId;

    @Column(name = "academic_period_end_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodEndId;

    @Column(name = "cumulative_gpa", precision = 5, scale = 2)
    private BigDecimal cumulativeGpa;

    @Column(name = "total_credits_earned") private Integer totalCreditsEarned;

    @Column(name = "transcript_type", nullable = false, length = 40)
    private String transcriptType;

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
    @Column(name = "sha256_hash", length = 64)
    private String sha256Hash;
    @Column(name = "storage_key", length = 255)
    private String storageKey;
    @Column(name = "signed_payload", length = 65535)
    private String signedPayload;

    protected AcademicTranscript() {}

    public AcademicTranscript(UUID studentId, String documentNumber, String verificationCode,
                              UUID programmeId, UUID academicPeriodStartId, UUID academicPeriodEndId,
                              BigDecimal cumulativeGpa, Integer totalCreditsEarned, String transcriptType,
                              UUID issuedBy) {
        this.studentId = studentId;
        this.documentNumber = documentNumber;
        this.verificationCode = verificationCode;
        this.programmeId = programmeId;
        this.academicPeriodStartId = academicPeriodStartId;
        this.academicPeriodEndId = academicPeriodEndId;
        this.cumulativeGpa = cumulativeGpa;
        this.totalCreditsEarned = totalCreditsEarned;
        this.transcriptType = transcriptType;
        this.issuedBy = issuedBy;
    }

    public UUID getStudentId() { return studentId; }
    public String getDocumentNumber() { return documentNumber; }
    public String getVerificationCode() { return verificationCode; }
    public UUID getProgrammeId() { return programmeId; }
    public UUID getAcademicPeriodStartId() { return academicPeriodStartId; }
    public UUID getAcademicPeriodEndId() { return academicPeriodEndId; }
    public BigDecimal getCumulativeGpa() { return cumulativeGpa; }
    public Integer getTotalCreditsEarned() { return totalCreditsEarned; }
    public String getTranscriptType() { return transcriptType; }
    public String getStatus() { return status; }
    public int getVersionNumber() { return versionNumber; }
    public String getRevokedReason() { return revokedReason; }
    public Instant getIssuedAt() { return issuedAt; }
    public UUID getIssuedBy() { return issuedBy; }
    public String getSha256Hash() { return sha256Hash; }
    public String getStorageKey() { return storageKey; }
    public String getSignedPayload() { return signedPayload; }

    public void attachIntegrity(String sha256Hash, String storageKey, String signedPayload) {
        this.sha256Hash = sha256Hash;
        this.storageKey = storageKey;
        this.signedPayload = signedPayload;
    }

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