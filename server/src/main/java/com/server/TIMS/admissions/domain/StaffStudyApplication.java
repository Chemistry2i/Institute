package com.server.TIMS.admissions.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "staff_study_applications")
public class StaffStudyApplication extends InstitutionScopedEntity {
    @Column(name = "application_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID applicationId;
    @Column(name = "staff_number", length = 60)
    private String staffNumber;
    @Column(name = "job_title", length = 120)
    private String jobTitle;
    @Column(name = "department", length = 120)
    private String department;
    @Column(name = "requests_study_leave", nullable = false)
    private boolean requestsStudyLeave;
    @Column(name = "requests_financial_support", nullable = false)
    private boolean requestsFinancialSupport;
    @Column(name = "status", nullable = false, length = 30)
    private String status = "SUBMITTED";
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected StaffStudyApplication() {}

    public StaffStudyApplication(UUID applicationId) { this.applicationId = applicationId; }

    public UUID getApplicationId() { return applicationId; }
    public void setApplicationId(UUID applicationId) { this.applicationId = applicationId; }
    public String getStaffNumber() { return staffNumber; }
    public void setStaffNumber(String staffNumber) { this.staffNumber = staffNumber; }
    public String getJobTitle() { return jobTitle; }
    public void setJobTitle(String jobTitle) { this.jobTitle = jobTitle; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public boolean isRequestsStudyLeave() { return requestsStudyLeave; }
    public void setRequestsStudyLeave(boolean requestsStudyLeave) { this.requestsStudyLeave = requestsStudyLeave; }
    public boolean isRequestsFinancialSupport() { return requestsFinancialSupport; }
    public void setRequestsFinancialSupport(boolean requestsFinancialSupport) { this.requestsFinancialSupport = requestsFinancialSupport; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status == null ? "SUBMITTED" : status; }
    public Instant getCreatedAt() { return createdAt; }
}
