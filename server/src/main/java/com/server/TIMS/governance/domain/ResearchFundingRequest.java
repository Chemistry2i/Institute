package com.server.TIMS.governance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "research_funding_requests")
public class ResearchFundingRequest extends InstitutionScopedEntity {
    @Column(name = "academic_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicUnitId;

    @Column(name = "applicant_account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID applicantAccountId;

    @Column(name = "project_title", nullable = false, length = 180)
    private String projectTitle;

    @Column(name = "funder_name", nullable = false, length = 160)
    private String funderName;

    @Column(name = "requested_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal requestedAmount;

    @Column(nullable = false, length = 3)
    private String currency = "UGX";

    @Column(nullable = false, length = 30)
    private String status = "SUBMITTED";

    @Column(name = "submitted_on", nullable = false)
    private LocalDate submittedOn;

    protected ResearchFundingRequest() {}

    public ResearchFundingRequest(UUID academicUnitId, UUID applicantAccountId, String projectTitle,
                                  String funderName, BigDecimal requestedAmount, String currency, LocalDate submittedOn) {
        this.academicUnitId = academicUnitId;
        this.applicantAccountId = applicantAccountId;
        this.projectTitle = projectTitle;
        this.funderName = funderName;
        this.requestedAmount = requestedAmount;
        this.currency = currency;
        this.submittedOn = submittedOn;
    }

    public UUID getAcademicUnitId() { return academicUnitId; }
    public UUID getApplicantAccountId() { return applicantAccountId; }
    public String getProjectTitle() { return projectTitle; }
    public String getFunderName() { return funderName; }
    public BigDecimal getRequestedAmount() { return requestedAmount; }
    public String getCurrency() { return currency; }
    public String getStatus() { return status; }
    public LocalDate getSubmittedOn() { return submittedOn; }

    public void changeStatus(String status) { this.status = status; }
}
