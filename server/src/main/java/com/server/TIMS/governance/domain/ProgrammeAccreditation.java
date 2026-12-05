package com.server.TIMS.governance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "programme_accreditations")
public class ProgrammeAccreditation extends InstitutionScopedEntity {
    @Column(name = "programme_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID programmeId;

    @Column(name = "academic_unit_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicUnitId;

    @Column(name = "accrediting_body", nullable = false, length = 140)
    private String accreditingBody;

    @Column(name = "reference_number", length = 80)
    private String referenceNumber;

    @Column(nullable = false, length = 30)
    private String status = "ACCREDITED";

    @Column(name = "accredited_on")
    private LocalDate accreditedOn;

    @Column(name = "expires_on")
    private LocalDate expiresOn;

    @Column(name = "next_review_on")
    private LocalDate nextReviewOn;

    @Column(length = 1000)
    private String notes;

    @Column(nullable = false, length = 2000)
    private String recommendations = "";

    protected ProgrammeAccreditation() {}

    public ProgrammeAccreditation(UUID programmeId, UUID academicUnitId, String accreditingBody,
                                  String referenceNumber, String status, LocalDate accreditedOn,
                                  LocalDate expiresOn, LocalDate nextReviewOn, String notes,
                                  String recommendations) {
        this.programmeId = programmeId;
        this.academicUnitId = academicUnitId;
        this.accreditingBody = accreditingBody;
        this.referenceNumber = referenceNumber;
        this.status = status;
        this.accreditedOn = accreditedOn;
        this.expiresOn = expiresOn;
        this.nextReviewOn = nextReviewOn;
        this.notes = notes;
        this.recommendations = recommendations == null ? "" : recommendations;
    }

    public UUID getProgrammeId() { return programmeId; }
    public UUID getAcademicUnitId() { return academicUnitId; }
    public String getAccreditingBody() { return accreditingBody; }
    public String getReferenceNumber() { return referenceNumber; }
    public String getStatus() { return status; }
    public LocalDate getAccreditedOn() { return accreditedOn; }
    public LocalDate getExpiresOn() { return expiresOn; }
    public LocalDate getNextReviewOn() { return nextReviewOn; }
    public String getNotes() { return notes; }
    public String getRecommendations() { return recommendations; }

    public void updateStatus(String status, LocalDate expiresOn, LocalDate nextReviewOn, String notes) {
        this.status = status;
        this.expiresOn = expiresOn;
        this.nextReviewOn = nextReviewOn;
        this.notes = notes;
    }
}
