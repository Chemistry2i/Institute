package com.server.TIMS.student.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

@Entity
@Table(name = "student_import_items")
public class StudentImportItem extends InstitutionScopedEntity {
    @Column(name = "batch_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID batchId;

    @Column(name = "`row_number`", nullable = false)
    private int rowNumber;

    @Column(name = "student_number", length = 30)
    private String studentNumber;

    @Column(name = "first_name", length = 80)
    private String firstName;

    @Column(name = "last_name", length = 80)
    private String lastName;

    @Column(length = 180)
    private String email;

    @Column(name = "programme_code", length = 20)
    private String programmeCode;

    @Column(name = "admission_year")
    private Integer admissionYear;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StudentImportItemStatus status = StudentImportItemStatus.PENDING;

    @Column(name = "error_message", length = 1000)
    private String errorMessage;

    @Column(name = "student_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    protected StudentImportItem() {}

    public StudentImportItem(UUID batchId, int rowNumber, String studentNumber, String firstName,
                             String lastName, String email, String programmeCode, Integer admissionYear) {
        this.batchId = batchId;
        this.rowNumber = rowNumber;
        this.studentNumber = studentNumber;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.programmeCode = programmeCode;
        this.admissionYear = admissionYear;
    }

    public UUID getBatchId() { return batchId; }
    public int getRowNumber() { return rowNumber; }
    public String getStudentNumber() { return studentNumber; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getEmail() { return email; }
    public String getProgrammeCode() { return programmeCode; }
    public Integer getAdmissionYear() { return admissionYear; }
    public StudentImportItemStatus getStatus() { return status; }
    public String getErrorMessage() { return errorMessage; }
    public UUID getStudentId() { return studentId; }

    public void reject(String error) {
        status = StudentImportItemStatus.REJECTED;
        errorMessage = error;
    }

    public void skip(String reason) {
        status = StudentImportItemStatus.SKIPPED;
        errorMessage = reason;
        studentId = null;
    }

    public void resetPending() {
        status = StudentImportItemStatus.PENDING;
        errorMessage = null;
        studentId = null;
    }

    public void fail(String error) {
        status = StudentImportItemStatus.FAILED;
        errorMessage = error;
        studentId = null;
    }

    public void created(UUID studentId) {
        status = StudentImportItemStatus.CREATED;
        errorMessage = null;
        this.studentId = studentId;
    }
}
