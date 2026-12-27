package com.server.TIMS.student.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

@Entity
@Table(name = "student_number_sequences", uniqueConstraints = @UniqueConstraint(
    name = "uq_student_number_sequence_scope",
    columnNames = {"institution_id", "programme_id", "admission_year"}))
public class StudentNumberSequence extends InstitutionScopedEntity {
    @Column(name = "programme_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID programmeId;

    @Column(name = "admission_year", nullable = false)
    private int admissionYear;

    @Column(name = "last_issued_sequence", nullable = false)
    private long lastIssuedSequence;

    protected StudentNumberSequence() {
    }

    public StudentNumberSequence(UUID programmeId, int admissionYear, long lastIssuedSequence) {
        this.programmeId = programmeId;
        this.admissionYear = admissionYear;
        this.lastIssuedSequence = lastIssuedSequence;
    }

    public long issueNextSequence() {
        return ++lastIssuedSequence;
    }

    public UUID getProgrammeId() { return programmeId; }
    public int getAdmissionYear() { return admissionYear; }
    public long getLastIssuedSequence() { return lastIssuedSequence; }
}
