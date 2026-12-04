package com.server.TIMS.institutionalops.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "staff_movement_requests")
public class StaffMovementRequest extends InstitutionScopedEntity {
    @Column(name = "staff_name", nullable = false, length = 160)
    private String staffName;

    @Column(name = "staff_number", nullable = false, length = 60)
    private String staffNumber;

    @Column(name = "request_type", nullable = false, length = 30)
    private String requestType;

    @Column(name = "current_role_or_unit", nullable = false, length = 160)
    private String currentRoleOrUnit;

    @Column(name = "target_role_or_unit", nullable = false, length = 160)
    private String targetRoleOrUnit;

    @Column(nullable = false, length = 600)
    private String reason;

    @Column(nullable = false, length = 30)
    private String status = "SUBMITTED";

    @Column(name = "decision_notes", length = 500)
    private String decisionNotes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected StaffMovementRequest() {}

    public StaffMovementRequest(String staffName, String staffNumber, String requestType,
                                String currentRoleOrUnit, String targetRoleOrUnit, String reason) {
        this.staffName = staffName;
        this.staffNumber = staffNumber;
        this.requestType = requestType;
        this.currentRoleOrUnit = currentRoleOrUnit;
        this.targetRoleOrUnit = targetRoleOrUnit;
        this.reason = reason;
    }

    public void decide(String status, String decisionNotes) {
        this.status = status;
        this.decisionNotes = decisionNotes;
    }

    public String getStaffName() { return staffName; }
    public String getStaffNumber() { return staffNumber; }
    public String getRequestType() { return requestType; }
    public String getCurrentRoleOrUnit() { return currentRoleOrUnit; }
    public String getTargetRoleOrUnit() { return targetRoleOrUnit; }
    public String getReason() { return reason; }
    public String getStatus() { return status; }
    public String getDecisionNotes() { return decisionNotes; }
    public Instant getCreatedAt() { return createdAt; }
}
