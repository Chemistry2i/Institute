package com.server.TIMS.student.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "student_digital_id_cards", uniqueConstraints = {
    @UniqueConstraint(name = "uk_student_id_card_number", columnNames = {"institution_id", "card_number"}),
    @UniqueConstraint(name = "uk_student_id_card_code", columnNames = {"institution_id", "verification_code"})
})
public class StudentDigitalIdCard extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;
    @Column(name = "card_number", nullable = false, length = 60)
    private String cardNumber;
    @Column(name = "verification_code", nullable = false, length = 80)
    private String verificationCode;
    @Column(name = "version_number", nullable = false)
    private int versionNumber = 1;
    @Column(nullable = false, length = 20)
    private String status = "ACTIVE";
    @Column(name = "valid_from", nullable = false)
    private LocalDate validFrom;
    @Column(name = "valid_until", nullable = false)
    private LocalDate validUntil;
    @Column(name = "lost_reported_at")
    private Instant lostReportedAt;
    @Column(name = "replacement_of", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID replacementOf;
    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt = Instant.now();

    protected StudentDigitalIdCard() {}

    public StudentDigitalIdCard(UUID studentId, String cardNumber, String verificationCode,
                                LocalDate validFrom, LocalDate validUntil, UUID replacementOf) {
        this.studentId = studentId;
        this.cardNumber = cardNumber;
        this.verificationCode = verificationCode;
        this.validFrom = validFrom;
        this.validUntil = validUntil;
        this.replacementOf = replacementOf;
    }

    public void reportLost() {
        if (!"ACTIVE".equals(status)) throw new IllegalStateException("Only an active card can be reported lost");
        status = "LOST";
        lostReportedAt = Instant.now();
    }

    public UUID getStudentId() { return studentId; }
    public String getCardNumber() { return cardNumber; }
    public String getVerificationCode() { return verificationCode; }
    public int getVersionNumber() { return versionNumber; }
    public String getStatus() { return status; }
    public LocalDate getValidFrom() { return validFrom; }
    public LocalDate getValidUntil() { return validUntil; }
    public UUID getReplacementOf() { return replacementOf; }
    public Instant getIssuedAt() { return issuedAt; }
}
