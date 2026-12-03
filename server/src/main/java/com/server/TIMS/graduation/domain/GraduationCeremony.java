package com.server.TIMS.graduation.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "graduation_ceremonies")
public class GraduationCeremony extends InstitutionScopedEntity {
    @Column(nullable = false, length = 180)
    private String name;

    @Column(name = "ceremony_date", nullable = false)
    private LocalDate ceremonyDate;

    @Column(nullable = false, length = 180)
    private String venue;

    @Column(nullable = false, length = 1200)
    private String notes = "";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private GraduationCeremonyStatus status = GraduationCeremonyStatus.PLANNING;

    @Column(name = "created_by", nullable = false, length = 36)
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected GraduationCeremony() {}

    public GraduationCeremony(String name, LocalDate ceremonyDate, String venue, String notes, UUID createdBy) {
        this.name = name;
        this.ceremonyDate = ceremonyDate;
        this.venue = venue;
        this.notes = notes;
        this.createdBy = createdBy;
    }

    public String getName() { return name; }
    public LocalDate getCeremonyDate() { return ceremonyDate; }
    public String getVenue() { return venue; }
    public String getNotes() { return notes; }
    public GraduationCeremonyStatus getStatus() { return status; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void update(String name, LocalDate ceremonyDate, String venue, String notes,
                       GraduationCeremonyStatus status) {
        if (this.status == GraduationCeremonyStatus.COMPLETED
            || this.status == GraduationCeremonyStatus.CANCELLED) {
            throw new IllegalArgumentException("Completed or cancelled ceremonies cannot be changed");
        }
        if (this.status == GraduationCeremonyStatus.PLANNING
            && status == GraduationCeremonyStatus.COMPLETED) {
            throw new IllegalArgumentException("Confirm a ceremony before marking it completed");
        }
        boolean validTransition = switch (this.status) {
            case PLANNING -> status == GraduationCeremonyStatus.PLANNING
                || status == GraduationCeremonyStatus.CONFIRMED || status == GraduationCeremonyStatus.CANCELLED;
            case CONFIRMED -> status == GraduationCeremonyStatus.CONFIRMED
                || status == GraduationCeremonyStatus.COMPLETED || status == GraduationCeremonyStatus.CANCELLED;
            default -> false;
        };
        if (!validTransition) {
            throw new IllegalArgumentException("Unsupported graduation ceremony status transition");
        }
        this.name = name;
        this.ceremonyDate = ceremonyDate;
        this.venue = venue;
        this.notes = notes;
        this.status = status;
        this.updatedAt = Instant.now();
    }
}
