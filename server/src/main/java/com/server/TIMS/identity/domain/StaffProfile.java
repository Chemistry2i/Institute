package com.server.TIMS.identity.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "staff_profiles", uniqueConstraints = {
    @UniqueConstraint(name = "uq_staff_profiles_account", columnNames = {"institution_id", "account_id"}),
    @UniqueConstraint(name = "uq_staff_profiles_employee", columnNames = {"institution_id", "employee_number"})
})
public class StaffProfile extends InstitutionScopedEntity {
    @Column(name = "account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID accountId;

    @Column(name = "person_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID personId;

    @Column(name = "employee_number", nullable = false, length = 30)
    private String employeeNumber;

    @Column(name = "job_title", nullable = false, length = 100)
    private String jobTitle;

    @Column(length = 100)
    private String department;

    @Column(name = "primary_academic_unit_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID primaryAcademicUnitId;

    @Enumerated(EnumType.STRING)
    @Column(name = "employment_status", nullable = false, length = 20)
    private StaffEmploymentStatus employmentStatus = StaffEmploymentStatus.ACTIVE;

    @Column(name = "employment_type", nullable = false, length = 30)
    private String employmentType;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(length = 40)
    private String phone;

    protected StaffProfile() {}

    public StaffProfile(UUID accountId, String employeeNumber, String jobTitle, String department,
                        String employmentType, LocalDate startDate, String phone) {
        this.accountId = accountId;
        this.employeeNumber = employeeNumber;
        this.jobTitle = jobTitle;
        this.department = department;
        this.employmentType = employmentType;
        this.startDate = startDate;
        this.phone = phone;
    }

    public UUID getAccountId() { return accountId; }
    public UUID getPersonId() { return personId; }
    public String getEmployeeNumber() { return employeeNumber; }
    public String getJobTitle() { return jobTitle; }
    public String getDepartment() { return department; }
    public UUID getPrimaryAcademicUnitId() { return primaryAcademicUnitId; }
    public StaffEmploymentStatus getEmploymentStatus() { return employmentStatus; }
    public String getEmploymentType() { return employmentType; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public String getPhone() { return phone; }

    public void update(String jobTitle, String department, String employmentType, LocalDate endDate, String phone) {
        this.jobTitle = jobTitle;
        this.department = department;
        this.employmentType = employmentType;
        this.endDate = endDate;
        this.phone = phone;
    }

    public void updateIdentity(String employeeNumber, LocalDate startDate) {
        if (employeeNumber != null && !employeeNumber.isBlank()) this.employeeNumber = employeeNumber.trim();
        if (startDate != null) this.startDate = startDate;
    }

    public void linkPerson(UUID personId) {
        this.personId = java.util.Objects.requireNonNull(personId, "personId");
    }

    public void assignAcademicUnit(UUID academicUnitId, String departmentName) {
        this.primaryAcademicUnitId = academicUnitId;
        this.department = departmentName;
    }

    public void changeEmploymentStatus(StaffEmploymentStatus status, LocalDate endDate) {
        if (status == StaffEmploymentStatus.TERMINATED && endDate == null) {
            throw new IllegalArgumentException("An end date is required for terminated staff");
        }
        this.employmentStatus = status;
        this.endDate = status == StaffEmploymentStatus.TERMINATED ? endDate : this.endDate;
    }
}
