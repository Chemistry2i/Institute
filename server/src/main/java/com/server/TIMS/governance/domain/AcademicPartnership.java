package com.server.TIMS.governance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "academic_partnerships")
public class AcademicPartnership extends InstitutionScopedEntity {
    @Column(name = "academic_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicUnitId;

    @Column(name = "partner_name", nullable = false, length = 180)
    private String partnerName;

    @Column(name = "partnership_type", nullable = false, length = 40)
    private String partnershipType;

    @Column(name = "scope_summary", nullable = false, length = 1000)
    private String scopeSummary;

    @Column(name = "starts_on", nullable = false)
    private LocalDate startsOn;

    @Column(name = "ends_on")
    private LocalDate endsOn;

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected AcademicPartnership() {}

    public AcademicPartnership(UUID academicUnitId, String partnerName, String partnershipType,
                               String scopeSummary, LocalDate startsOn, LocalDate endsOn) {
        this.academicUnitId = academicUnitId;
        this.partnerName = partnerName;
        this.partnershipType = partnershipType;
        this.scopeSummary = scopeSummary;
        this.startsOn = startsOn;
        this.endsOn = endsOn;
    }

    public UUID getAcademicUnitId() { return academicUnitId; }
    public String getPartnerName() { return partnerName; }
    public String getPartnershipType() { return partnershipType; }
    public String getScopeSummary() { return scopeSummary; }
    public LocalDate getStartsOn() { return startsOn; }
    public LocalDate getEndsOn() { return endsOn; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
