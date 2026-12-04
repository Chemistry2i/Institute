package com.server.TIMS.finance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "general_ledger_journals")
public class GeneralLedgerJournal extends InstitutionScopedEntity {
    @Column(name = "source_type", nullable = false, length = 30)
    private String sourceType;

    @Column(name = "source_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID sourceId;

    @Column(nullable = false, length = 12)
    private String currency;

    @Column(nullable = false, length = 240)
    private String description;

    @Column(name = "posted_at", nullable = false)
    private Instant postedAt = Instant.now();

    protected GeneralLedgerJournal() {}

    public GeneralLedgerJournal(String sourceType, UUID sourceId, String currency, String description) {
        this.sourceType = sourceType;
        this.sourceId = sourceId;
        this.currency = currency;
        this.description = description;
    }

    public String getSourceType() { return sourceType; }
    public UUID getSourceId() { return sourceId; }
    public String getCurrency() { return currency; }
    public String getDescription() { return description; }
    public Instant getPostedAt() { return postedAt; }
}
