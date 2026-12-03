package com.server.TIMS.graduation.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "graduation_candidates")
public class GraduationCandidate extends InstitutionScopedEntity {
    @Column(name = "candidate_reference", nullable = false, length = 40)
    private String candidateReference;

    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "cohort_year", nullable = false)
    private int cohortYear;

    @Enumerated(EnumType.STRING)
    @Column(name = "academic_clearance", nullable = false, length = 16)
    private GraduationClearanceStatus academicClearance = GraduationClearanceStatus.PENDING;

    @Column(name = "academic_clearance_note", nullable = false, length = 1200)
    private String academicClearanceNote = "";

    @Column(name = "ceremony_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID ceremonyId;

    @Column(name = "seat_number", length = 24)
    private String seatNumber;

    @Column(name = "graduated_at")
    private Instant graduatedAt;

    @Column(name = "created_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected GraduationCandidate() {}

    public GraduationCandidate(String candidateReference, UUID studentId, int cohortYear, UUID createdBy) {
        this.candidateReference = candidateReference;
        this.studentId = studentId;
        this.cohortYear = cohortYear;
        this.createdBy = createdBy;
    }

    public String getCandidateReference() { return candidateReference; }
    public UUID getStudentId() { return studentId; }
    public int getCohortYear() { return cohortYear; }
    public GraduationClearanceStatus getAcademicClearance() { return academicClearance; }
    public String getAcademicClearanceNote() { return academicClearanceNote; }
    public UUID getCeremonyId() { return ceremonyId; }
    public String getSeatNumber() { return seatNumber; }
    public Instant getGraduatedAt() { return graduatedAt; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void updateAcademicClearance(GraduationClearanceStatus status, String note) {
        if (graduatedAt != null) {
            throw new IllegalArgumentException("Graduated candidates cannot have clearance changed");
        }
        if (status == GraduationClearanceStatus.PENDING) {
            throw new IllegalArgumentException("Academic clearance must be marked cleared or blocked");
        }
        academicClearance = status;
        academicClearanceNote = note;
        updatedAt = Instant.now();
    }

    public void assignCeremony(UUID ceremonyId, String seatNumber) {
        if (graduatedAt != null) {
            throw new IllegalArgumentException("Graduated candidates cannot be reassigned to a ceremony");
        }
        this.ceremonyId = ceremonyId;
        this.seatNumber = seatNumber;
        updatedAt = Instant.now();
    }

    public void graduate() {
        if (graduatedAt != null) {
            throw new IllegalArgumentException("Candidate has already graduated");
        }
        graduatedAt = Instant.now();
        updatedAt = graduatedAt;
    }
}
