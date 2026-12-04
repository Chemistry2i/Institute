package com.server.TIMS.admissions.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "admission_fee_payments", uniqueConstraints = @UniqueConstraint(
    name = "uk_admission_fee_payment_ref", columnNames = {"institution_id", "payment_reference"}))
public class AdmissionFeePayment extends InstitutionScopedEntity {
    @Column(name = "application_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID applicationId;
    @Column(name = "payment_reference", nullable = false, length = 100)
    private String paymentReference;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;
    @Column(nullable = false, length = 3)
    private String currency = "UGX";
    @Column(nullable = false, length = 20)
    private String status = "VERIFIED";
    @Column(name = "verified_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID verifiedBy;
    @Column(name = "verified_at", nullable = false)
    private Instant verifiedAt = Instant.now();

    protected AdmissionFeePayment() {}

    public AdmissionFeePayment(UUID applicationId, String paymentReference, BigDecimal amount, String currency, UUID verifiedBy) {
        this.applicationId = applicationId;
        this.paymentReference = paymentReference;
        this.amount = amount;
        this.currency = currency;
        this.verifiedBy = verifiedBy;
    }
}
