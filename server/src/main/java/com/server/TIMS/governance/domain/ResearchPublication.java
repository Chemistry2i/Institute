package com.server.TIMS.governance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "research_publications")
public class ResearchPublication extends InstitutionScopedEntity {
    @Column(name = "academic_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicUnitId;

    @Column(name = "lead_account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID leadAccountId;

    @Column(nullable = false, length = 240)
    private String title;

    @Column(name = "publication_venue", nullable = false, length = 180)
    private String publicationVenue;

    @Column(name = "publication_year", nullable = false)
    private int publicationYear;

    @Column(name = "doi_or_isbn", length = 100)
    private String doiOrIsbn;

    @Column(nullable = false, length = 30)
    private String status = "PUBLISHED";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ResearchPublication() {}

    public ResearchPublication(UUID academicUnitId, UUID leadAccountId, String title,
                               String publicationVenue, int publicationYear, String doiOrIsbn) {
        this.academicUnitId = academicUnitId;
        this.leadAccountId = leadAccountId;
        this.title = title;
        this.publicationVenue = publicationVenue;
        this.publicationYear = publicationYear;
        this.doiOrIsbn = doiOrIsbn;
    }

    public UUID getAcademicUnitId() { return academicUnitId; }
    public UUID getLeadAccountId() { return leadAccountId; }
    public String getTitle() { return title; }
    public String getPublicationVenue() { return publicationVenue; }
    public int getPublicationYear() { return publicationYear; }
    public String getDoiOrIsbn() { return doiOrIsbn; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
