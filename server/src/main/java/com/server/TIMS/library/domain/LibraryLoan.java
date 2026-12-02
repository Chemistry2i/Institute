package com.server.TIMS.library.domain;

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
@Table(name = "library_loans")
public class LibraryLoan extends InstitutionScopedEntity {
    @Column(name = "copy_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID copyId;

    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

    @Column(name = "due_on", nullable = false)
    private LocalDate dueOn;

    @Column(name = "returned_at")
    private Instant returnedAt;

    @Column(name = "renewal_count", nullable = false)
    private int renewalCount;

    protected LibraryLoan() {
    }

    public LibraryLoan(UUID copyId, UUID studentId, LocalDate dueOn) {
        this.copyId = copyId;
        this.studentId = studentId;
        this.dueOn = dueOn;
        this.issuedAt = Instant.now();
    }

    public UUID getCopyId() { return copyId; }
    public UUID getStudentId() { return studentId; }
    public Instant getIssuedAt() { return issuedAt; }
    public LocalDate getDueOn() { return dueOn; }
    public Instant getReturnedAt() { return returnedAt; }
    public int getRenewalCount() { return renewalCount; }
    public void renew(LocalDate dueOn) { this.dueOn = dueOn; this.renewalCount++; }
    public void markReturned() { this.returnedAt = Instant.now(); }
}
