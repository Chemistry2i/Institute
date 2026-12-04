package com.server.TIMS.enterprise.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "convocation_events")
public class ConvocationEvent extends InstitutionScopedEntity {
    @Column(nullable = false, length = 200)
    private String title;
    @Column(name = "ceremony_date", nullable = false)
    private LocalDate ceremonyDate;
    @Column(nullable = false, length = 160)
    private String venue;
    @Column(name = "gown_fee", nullable = false, precision = 14, scale = 2)
    private BigDecimal gownFee = BigDecimal.ZERO;
    @Column(nullable = false, length = 30)
    private String status = "PLANNED";
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ConvocationEvent() {}

    public ConvocationEvent(String title, LocalDate ceremonyDate, String venue, BigDecimal gownFee) {
        this.title = title;
        this.ceremonyDate = ceremonyDate;
        this.venue = venue;
        this.gownFee = gownFee == null ? BigDecimal.ZERO : gownFee;
    }

    public String getTitle() { return title; }
    public LocalDate getCeremonyDate() { return ceremonyDate; }
    public String getVenue() { return venue; }
    public BigDecimal getGownFee() { return gownFee; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
