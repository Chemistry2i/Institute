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
@Table(name = "financial_holds")
public class FinancialHold extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(name = "placed_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID placedBy;

    @Column(name = "placed_at", nullable = false)
    private Instant placedAt = Instant.now();

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "released_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID releasedBy;

    @Column(name = "released_at")
    private Instant releasedAt;

    @Column(name = "release_note", length = 500)
    private String releaseNote;

    protected FinancialHold() {}

    public FinancialHold(UUID studentId, String reason, UUID placedBy) {
        this.studentId = studentId;
        this.reason = reason;
        this.placedBy = placedBy;
    }

    public UUID getStudentId() { return studentId; }
    public String getReason() { return reason; }
    public UUID getPlacedBy() { return placedBy; }
    public Instant getPlacedAt() { return placedAt; }
    public boolean isActive() { return active; }
    public UUID getReleasedBy() { return releasedBy; }
    public Instant getReleasedAt() { return releasedAt; }
    public String getReleaseNote() { return releaseNote; }

    public void release(UUID releasedBy, String note) {
        this.active = false;
        this.releasedBy = releasedBy;
        this.releasedAt = Instant.now();
        this.releaseNote = note;
    }
}
