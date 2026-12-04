package com.server.TIMS.lifecycle.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "student_programme_enrolments")
public class StudentProgrammeEnrolment extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "programme_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID programmeId;

    @Column(name = "faculty_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID facultyId;

    @Column(name = "department_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID departmentId;

    @Column(name = "admission_category", length = 40)
    private String admissionCategory;

    @Column(name = "study_mode", length = 40)
    private String studyMode;

    @Column(name = "campus_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID campusId;

    @Column(name = "year_of_study", nullable = false)
    private int yearOfStudy = 1;

    @Column(name = "enrolment_date", nullable = false)
    private java.time.LocalDate enrolmentDate;

    @Column(name = "expected_completion_date")
    private java.time.LocalDate expectedCompletionDate;

    @Column(name = "enrolment_status", nullable = false, length = 30)
    private String enrolmentStatus = "ACTIVE";

    @Column(name = "previous_programme_enrolment_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID previousProgrammeEnrolmentId;

    @Column(name = "approved_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    protected StudentProgrammeEnrolment() {}

    public StudentProgrammeEnrolment(UUID studentId, UUID programmeId, UUID facultyId, UUID departmentId,
                                     String admissionCategory, String studyMode, UUID campusId,
                                     int yearOfStudy, java.time.LocalDate enrolmentDate,
                                     java.time.LocalDate expectedCompletionDate, UUID approvedBy) {
        this.studentId = studentId;
        this.programmeId = programmeId;
        this.facultyId = facultyId;
        this.departmentId = departmentId;
        this.admissionCategory = admissionCategory;
        this.studyMode = studyMode;
        this.campusId = campusId;
        this.yearOfStudy = yearOfStudy;
        this.enrolmentDate = enrolmentDate;
        this.expectedCompletionDate = expectedCompletionDate;
        this.approvedBy = approvedBy;
        this.approvedAt = Instant.now();
    }

    public UUID getStudentId() { return studentId; }
    public UUID getProgrammeId() { return programmeId; }
    public UUID getFacultyId() { return facultyId; }
    public UUID getDepartmentId() { return departmentId; }
    public String getAdmissionCategory() { return admissionCategory; }
    public String getStudyMode() { return studyMode; }
    public UUID getCampusId() { return campusId; }
    public int getYearOfStudy() { return yearOfStudy; }
    public java.time.LocalDate getEnrolmentDate() { return enrolmentDate; }
    public java.time.LocalDate getExpectedCompletionDate() { return expectedCompletionDate; }
    public String getEnrolmentStatus() { return enrolmentStatus; }
    public UUID getPreviousProgrammeEnrolmentId() { return previousProgrammeEnrolmentId; }
    public UUID getApprovedBy() { return approvedBy; }
    public Instant getApprovedAt() { return approvedAt; }

    public void updateStatus(String status) { this.enrolmentStatus = status; }
    public void setPreviousProgrammeEnrolmentId(UUID id) { this.previousProgrammeEnrolmentId = id; }
}