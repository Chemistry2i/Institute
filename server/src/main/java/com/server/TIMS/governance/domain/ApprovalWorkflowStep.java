package com.server.TIMS.governance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

@Entity
@Table(name = "approval_workflow_steps")
public class ApprovalWorkflowStep extends InstitutionScopedEntity {
    @Column(name = "workflow_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID workflowId;

    @Column(name = "workflow_version", nullable = false)
    private int workflowVersion = 1;

    @Column(name = "step_order", nullable = false)
    private int stepOrder;

    @Column(name = "step_name", nullable = false, length = 120)
    private String stepName;

    @Column(name = "approver_role", nullable = false, length = 60)
    private String approverRole;

    @Column(name = "required_permission", length = 100)
    private String requiredPermission;

    @Column(name = "allow_return", nullable = false)
    private boolean allowReturn = true;

    @Column(name = "allow_delegate", nullable = false)
    private boolean allowDelegate = true;

    @Column(name = "sla_hours")
    private Integer slaHours;

    protected ApprovalWorkflowStep() {}

    public ApprovalWorkflowStep(UUID workflowId, int workflowVersion, int stepOrder, String stepName, String approverRole,
                                String requiredPermission, boolean allowReturn, boolean allowDelegate, Integer slaHours) {
        this.workflowId = workflowId;
        this.workflowVersion = workflowVersion;
        this.stepOrder = stepOrder;
        this.stepName = stepName;
        this.approverRole = approverRole;
        this.requiredPermission = requiredPermission;
        this.allowReturn = allowReturn;
        this.allowDelegate = allowDelegate;
        this.slaHours = slaHours;
    }

    public UUID getWorkflowId() { return workflowId; }
    public int getWorkflowVersion() { return workflowVersion; }
    public int getStepOrder() { return stepOrder; }
    public String getStepName() { return stepName; }
    public String getApproverRole() { return approverRole; }
    public String getRequiredPermission() { return requiredPermission; }
    public boolean isAllowReturn() { return allowReturn; }
    public boolean isAllowDelegate() { return allowDelegate; }
    public Integer getSlaHours() { return slaHours; }
}
