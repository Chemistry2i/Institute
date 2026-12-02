package com.server.TIMS.library.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "library_clearances")
public class LibraryClearance extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(name = "checked_at", nullable = false)
    private Instant checkedAt;

    protected LibraryClearance() {
    }

    public LibraryClearance(UUID studentId, String status, String reason) {
        this.studentId = studentId;
        this.status = status;
        this.reason = reason;
        this.checkedAt = Instant.now();
    }

    public UUID getStudentId() { return studentId; }
    public String getStatus() { return status; }
    public String getReason() { return reason; }
    public Instant getCheckedAt() { return checkedAt; }
}
