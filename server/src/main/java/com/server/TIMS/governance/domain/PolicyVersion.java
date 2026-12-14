package com.server.TIMS.governance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "policy_versions")
public class PolicyVersion extends InstitutionScopedEntity {
    @Column(name = "policy_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID policyId;
    @Column(name = "version_number", nullable = false)
    private int versionNumber;
    @Column(name = "change_summary", length = 2000)
    private String changeSummary;
    @Column(name = "document_reference", length = 500)
    private String documentReference;
    @Column(name = "effective_from")
    private LocalDate effectiveFrom;
    @Column(name = "approved_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID approvedBy;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected PolicyVersion() {}

    public PolicyVersion(UUID policyId, int versionNumber, String changeSummary, String documentReference, LocalDate effectiveFrom, UUID approvedBy) {
        this.policyId = policyId;
        this.versionNumber = versionNumber;
        this.changeSummary = changeSummary;
        this.documentReference = documentReference;
        this.effectiveFrom = effectiveFrom;
        this.approvedBy = approvedBy;
    }

    public UUID getPolicyId() { return policyId; }
    public int getVersionNumber() { return versionNumber; }
    public String getChangeSummary() { return changeSummary; }
    public String getDocumentReference() { return documentReference; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public UUID getApprovedBy() { return approvedBy; }
    public Instant getCreatedAt() { return createdAt; }
}
