package com.server.TIMS.identity.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "staff_vacancies")
public class StaffVacancy extends InstitutionScopedEntity {
    @Column(nullable = false, length = 140)
    private String title;

    @Column(length = 100)
    private String department;

    @Column(name = "employment_type", nullable = false, length = 30)
    private String employmentType;

    @Column(nullable = false, length = 3000)
    private String description;

    @Column(name = "closes_on", nullable = false)
    private LocalDate closesOn;

    @Column(nullable = false, length = 20)
    private String status = "DRAFT";

    @Column(name = "created_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected StaffVacancy() {}

    public StaffVacancy(String title, String department, String employmentType,
                        String description, LocalDate closesOn, UUID createdBy) {
        this.title = title;
        this.department = department;
        this.employmentType = employmentType;
        this.description = description;
        this.closesOn = closesOn;
        this.createdBy = createdBy;
    }

    public void publish() {
        if (!"DRAFT".equals(status)) throw new IllegalStateException("Only draft vacancies can be published");
        if (closesOn.isBefore(LocalDate.now())) throw new IllegalArgumentException("Vacancy closing date has passed");
        status = "OPEN";
    }

    public void close() {
        if (!"OPEN".equals(status) && !"DRAFT".equals(status)) {
            throw new IllegalStateException("Only open or draft vacancies can be closed");
        }
        status = "CLOSED";
    }

    public void markFilled() {
        if (!"OPEN".equals(status)) throw new IllegalStateException("Only open vacancies can be filled");
        status = "FILLED";
    }

    public boolean acceptsApplications(LocalDate date) {
        return "OPEN".equals(status) && !closesOn.isBefore(date);
    }

    public UUID getId() { return super.getId(); }
    public String getTitle() { return title; }
    public String getDepartment() { return department; }
    public String getEmploymentType() { return employmentType; }
    public String getDescription() { return description; }
    public LocalDate getClosesOn() { return closesOn; }
    public String getStatus() { return status; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
}
