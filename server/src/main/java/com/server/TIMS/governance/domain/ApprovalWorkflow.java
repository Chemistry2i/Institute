package com.server.TIMS.governance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "approval_workflows")
public class ApprovalWorkflow extends InstitutionScopedEntity {
    @Column(nullable = false, length = 60)
    private String code;

    @Column(nullable = false, length = 140)
    private String name;

    @Column(name = "module_key", nullable = false, length = 40)
    private String moduleKey;

    @Column(name = "scope_level", nullable = false, length = 30)
    private String scopeLevel = "DEPARTMENT";

    @Column(name = "academic_unit_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicUnitId;

    @Column(nullable = false)
    private boolean sequential = true;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private int version = 1;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ApprovalWorkflow() {}

    public ApprovalWorkflow(String code, String name, String moduleKey, String scopeLevel,
                            UUID academicUnitId, boolean sequential) {
        this.code = code;
        this.name = name;
        this.moduleKey = moduleKey;
        this.scopeLevel = scopeLevel;
        this.academicUnitId = academicUnitId;
        this.sequential = sequential;
    }

    public String getCode() { return code; }
    public String getName() { return name; }
    public String getModuleKey() { return moduleKey; }
    public String getScopeLevel() { return scopeLevel; }
    public UUID getAcademicUnitId() { return academicUnitId; }
    public boolean isSequential() { return sequential; }
    public boolean isActive() { return active; }
    public int getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }

    public int revise(String name, boolean sequential) {
        this.name = name;
        this.sequential = sequential;
        return ++version;
    }
}
