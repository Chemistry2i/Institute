package com.server.TIMS.governance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;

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

    @Column(nullable = false)
    private boolean sequential = true;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ApprovalWorkflow() {}

    public ApprovalWorkflow(String code, String name, String moduleKey, String scopeLevel, boolean sequential) {
        this.code = code;
        this.name = name;
        this.moduleKey = moduleKey;
        this.scopeLevel = scopeLevel;
        this.sequential = sequential;
    }

    public String getCode() { return code; }
    public String getName() { return name; }
    public String getModuleKey() { return moduleKey; }
    public String getScopeLevel() { return scopeLevel; }
    public boolean isSequential() { return sequential; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
}
