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
@Table(name = "examination_permit_verifications")
public class ExaminationPermitVerification extends InstitutionScopedEntity {
    @Column(name = "examination_permit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID examinationPermitId;

    @Column(name = "verification_code", nullable = false, length = 80)
    private String verificationCode;

    @Column(name = "verified_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID verifiedBy;

    @Column(name = "verified_at", nullable = false)
    private Instant verifiedAt = Instant.now();

    @Column(name = "verification_result", nullable = false, length = 30)
    private String verificationResult;

    @Column(name = "verifier_ip", length = 60)
    private String verifierIp;

    @Column(name = "verifier_user_agent", length = 500)
    private String verifierUserAgent;

    protected ExaminationPermitVerification() {}

    public ExaminationPermitVerification(UUID examinationPermitId, String verificationCode,
                                         String verificationResult, UUID verifiedBy,
                                         String verifierIp, String verifierUserAgent) {
        this.examinationPermitId = examinationPermitId;
        this.verificationCode = verificationCode;
        this.verificationResult = verificationResult;
        this.verifiedBy = verifiedBy;
        this.verifierIp = verifierIp;
        this.verifierUserAgent = verifierUserAgent;
    }

    public UUID getExaminationPermitId() { return examinationPermitId; }
    public String getVerificationCode() { return verificationCode; }
    public UUID getVerifiedBy() { return verifiedBy; }
    public Instant getVerifiedAt() { return verifiedAt; }
    public String getVerificationResult() { return verificationResult; }
    public String getVerifierIp() { return verifierIp; }
    public String getVerifierUserAgent() { return verifierUserAgent; }
}