package com.server.TIMS.identity.domain;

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
@Table(name = "staff_contract_alerts")
public class StaffContractAlert extends InstitutionScopedEntity {
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "contract_id", nullable = false, length = 36)
    private UUID contractId;

    @Column(name = "alert_type", nullable = false, length = 24)
    private String alertType;

    @Column(name = "alert_date", nullable = false)
    private LocalDate alertDate;

    @Column(name = "delivered_at", nullable = false)
    private Instant deliveredAt = Instant.now();

    protected StaffContractAlert() {}

    public StaffContractAlert(UUID contractId, String alertType, LocalDate alertDate) {
        this.contractId = contractId;
        this.alertType = alertType;
        this.alertDate = alertDate;
    }

    public UUID getContractId() { return contractId; }
    public String getAlertType() { return alertType; }
    public LocalDate getAlertDate() { return alertDate; }
    public Instant getDeliveredAt() { return deliveredAt; }
}
