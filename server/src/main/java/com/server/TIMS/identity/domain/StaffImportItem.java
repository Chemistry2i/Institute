package com.server.TIMS.identity.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "staff_import_items")
public class StaffImportItem extends InstitutionScopedEntity {
    @Column(name = "batch_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID batchId;

    @Column(name = "`row_number`", nullable = false)
    private int rowNumber;

    @Column(name = "employee_number", length = 30)
    private String employeeNumber;

    @Column(name = "first_name", length = 80)
    private String firstName;

    @Column(name = "last_name", length = 80)
    private String lastName;

    @Column(length = 180)
    private String email;

    @Column(name = "job_title", length = 100)
    private String jobTitle;

    @Column(name = "employment_type", length = 30)
    private String employmentType;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(length = 40)
    private String phone;

    @Column(name = "role_names", length = 1000)
    private String roleNames;

    @Column(name = "academic_unit_code", length = 24)
    private String academicUnitCode;

    @Column(name = "academic_unit_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicUnitId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StaffImportItemStatus status = StaffImportItemStatus.PENDING;

    @Column(name = "error_message", length = 1000)
    private String errorMessage;

    @Column(name = "staff_account_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID staffAccountId;

    protected StaffImportItem() {
    }

    public StaffImportItem(UUID batchId, int rowNumber, String employeeNumber, String firstName,
                           String lastName, String email, String jobTitle, String employmentType,
                           LocalDate startDate, String phone, List<String> roleNames,
                           String academicUnitCode, UUID academicUnitId) {
        this.batchId = batchId;
        this.rowNumber = rowNumber;
        this.employeeNumber = employeeNumber;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.jobTitle = jobTitle;
        this.employmentType = employmentType;
        this.startDate = startDate;
        this.phone = phone;
        this.roleNames = roleNames == null ? null : String.join("|", roleNames);
        this.academicUnitCode = academicUnitCode;
        this.academicUnitId = academicUnitId;
    }

    public UUID getBatchId() { return batchId; }
    public int getRowNumber() { return rowNumber; }
    public String getEmployeeNumber() { return employeeNumber; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getEmail() { return email; }
    public String getJobTitle() { return jobTitle; }
    public String getEmploymentType() { return employmentType; }
    public LocalDate getStartDate() { return startDate; }
    public String getPhone() { return phone; }
    public List<String> getRoleNames() {
        return roleNames == null || roleNames.isBlank() ? List.of() : List.of(roleNames.split("\\|"));
    }
    public String getAcademicUnitCode() { return academicUnitCode; }
    public UUID getAcademicUnitId() { return academicUnitId; }
    public StaffImportItemStatus getStatus() { return status; }
    public String getErrorMessage() { return errorMessage; }
    public UUID getStaffAccountId() { return staffAccountId; }

    public void reject(String error) {
        status = StaffImportItemStatus.REJECTED;
        errorMessage = error;
    }

    public void skip(String reason) {
        status = StaffImportItemStatus.SKIPPED;
        errorMessage = reason;
        staffAccountId = null;
    }

    public void fail(String error) {
        status = StaffImportItemStatus.FAILED;
        errorMessage = error;
        staffAccountId = null;
    }

    public void retry() {
        if (status == StaffImportItemStatus.FAILED) {
            status = StaffImportItemStatus.PENDING;
            errorMessage = null;
        }
    }

    public void created(UUID accountId) {
        status = StaffImportItemStatus.CREATED;
        errorMessage = null;
        staffAccountId = accountId;
    }
}
