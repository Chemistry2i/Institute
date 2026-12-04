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
@Table(name = "examination_eligibility_checks")
public class ExaminationEligibilityCheck extends InstitutionScopedEntity {
    @Column(name = "examination_permit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID examinationPermitId;

    @Column(name = "check_type", nullable = false, length = 40)
    private String checkType;

    @Column(name = "check_result", nullable = false, length = 30)
    private String checkResult;

    @Column(name = "details", length = 1000)
    private String details;

    @Column(name = "checked_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID checkedBy;

    @Column(name = "checked_at", nullable = false)
    private Instant checkedAt = Instant.now();

    protected ExaminationEligibilityCheck() {}

    public ExaminationEligibilityCheck(UUID examinationPermitId, String checkType,
                                       String checkResult, String details, UUID checkedBy) {
        this.examinationPermitId = examinationPermitId;
        this.checkType = checkType;
        this.checkResult = checkResult;
        this.details = details;
        this.checkedBy = checkedBy;
    }

    public UUID getExaminationPermitId() { return examinationPermitId; }
    public String getCheckType() { return checkType; }
    public String getCheckResult() { return checkResult; }
    public String getDetails() { return details; }
    public UUID getCheckedBy() { return checkedBy; }
    public Instant getCheckedAt() { return checkedAt; }
}