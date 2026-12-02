package com.server.TIMS.academic.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "curriculum_versions", uniqueConstraints = @UniqueConstraint(
    name = "uq_curriculum_versions_tenant_code", columnNames = {"institution_id", "code"}))
public class CurriculumVersion extends InstitutionScopedEntity {
    @Column(name = "programme_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID programmeId;
    @Column(nullable = false, length = 24)
    private String code;
    @Column(nullable = false, length = 150)
    private String name;
    @Column(name = "academic_year", nullable = false, length = 9)
    private String academicYear;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CurriculumStatus status = CurriculumStatus.DRAFT;
    @Column(name = "locked_at")
    private LocalDateTime lockedAt;

    protected CurriculumVersion() {}

    public CurriculumVersion(UUID programmeId, String code, String name, String academicYear) {
        this.programmeId = programmeId;
        this.code = code;
        this.name = name;
        this.academicYear = academicYear;
    }

    public UUID getProgrammeId() { return programmeId; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getAcademicYear() { return academicYear; }
    public CurriculumStatus getStatus() { return status; }
    public LocalDateTime getLockedAt() { return lockedAt; }
    public void publish() { if (status != CurriculumStatus.DRAFT && status != CurriculumStatus.UNDER_REVIEW) throw new IllegalArgumentException("Only draft or reviewed curricula can be published"); status = CurriculumStatus.PUBLISHED; lockedAt = LocalDateTime.now(); }
    public void archive() { status = CurriculumStatus.ARCHIVED; }
}
