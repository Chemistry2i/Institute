package com.server.TIMS.enterprise.domain;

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

@Entity(name = "EnterpriseAlumniDonation")
@Table(name = "alumni_donations")
public class AlumniDonation extends InstitutionScopedEntity {
    @Column(name = "alumni_profile_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID alumniProfileId;

    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency = "UGX";

    @Column(name = "donation_date", nullable = false)
    private LocalDate donationDate;

    @Column(length = 200)
    private String purpose;

    @Column(length = 60)
    private String channel;

    @Column(length = 100)
    private String reference;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected AlumniDonation() {}

    public AlumniDonation(UUID alumniProfileId, UUID studentId, BigDecimal amount, String currency,
                          LocalDate donationDate, String purpose, String channel, String reference) {
        this.alumniProfileId = alumniProfileId;
        this.studentId = studentId;
        this.amount = amount;
        this.currency = currency;
        this.donationDate = donationDate;
        this.purpose = purpose;
        this.channel = channel;
        this.reference = reference;
    }

    public UUID getAlumniProfileId() { return alumniProfileId; }
    public UUID getStudentId() { return studentId; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public LocalDate getDonationDate() { return donationDate; }
    public String getPurpose() { return purpose; }
    public String getChannel() { return channel; }
    public String getReference() { return reference; }
    public Instant getCreatedAt() { return createdAt; }
}
