package com.server.TIMS.lifecycle.domain;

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
@Table(name = "examination_restrictions")
public class ExaminationRestriction extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "examination_session_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID examinationSessionId;

    @Column(name = "course_unit_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID courseUnitId;

    @Column(name = "restriction_type", nullable = false, length = 40)
    private String restrictionType;

    @Column(name = "reason", nullable = false, length = 1000)
    private String reason;

    @Column(name = "starts_on", nullable = false)
    private LocalDate startsOn;

    @Column(name = "ends_on")
    private LocalDate endsOn;

    @Column(name = "imposed_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID imposedBy;

    @Column(name = "imposed_at", nullable = false)
    private Instant imposedAt = Instant.now();

    @Column(name = "lifted_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID liftedBy;

    @Column(name = "lifted_at")
    private Instant liftedAt;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    protected ExaminationRestriction() {}

    public ExaminationRestriction(UUID studentId, UUID examinationSessionId, UUID courseUnitId,
                                  String restrictionType, String reason, LocalDate startsOn,
                                  LocalDate endsOn, UUID imposedBy) {
        this.studentId = studentId;
        this.examinationSessionId = examinationSessionId;
        this.courseUnitId = courseUnitId;
        this.restrictionType = restrictionType;
        this.reason = reason;
        this.startsOn = startsOn;
        this.endsOn = endsOn;
        this.imposedBy = imposedBy;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getExaminationSessionId() { return examinationSessionId; }
    public UUID getCourseUnitId() { return courseUnitId; }
    public String getRestrictionType() { return restrictionType; }
    public String getReason() { return reason; }
    public LocalDate getStartsOn() { return startsOn; }
    public LocalDate getEndsOn() { return endsOn; }
    public UUID getImposedBy() { return imposedBy; }
    public Instant getImposedAt() { return imposedAt; }
    public UUID getLiftedBy() { return liftedBy; }
    public Instant getLiftedAt() { return liftedAt; }
    public boolean isActive() { return active; }

    public void lift(UUID actorId) {
        this.active = false;
        this.liftedBy = actorId;
        this.liftedAt = Instant.now();
    }
}