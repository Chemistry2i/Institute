package com.server.TIMS.identity.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.StaffProfile;
import com.server.TIMS.identity.domain.StaffPromotionTransfer;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.StaffProfileRepository;
import com.server.TIMS.identity.repository.StaffPromotionTransferRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class StaffPromotionTransferService {
    private static final Set<String> ACTION_TYPES = Set.of("PROMOTION", "TRANSFER");
    private final StaffPromotionTransferRepository transfers;
    private final StaffProfileRepository staffProfiles;
    private final UserAccountRepository users;
    private final AuditService audit;

    public StaffPromotionTransferService(StaffPromotionTransferRepository transfers, StaffProfileRepository staffProfiles,
                                         UserAccountRepository users, AuditService audit) {
        this.transfers = transfers;
        this.staffProfiles = staffProfiles;
        this.users = users;
        this.audit = audit;
    }

    public record CreateRequest(UUID staffAccountId, String staffName, String staffNumber, String actionType,
                                String fromDesignation, String toDesignation, UUID fromUnitId, UUID toUnitId,
                                String fromUnitName, String toUnitName, String fromSalaryGrade, String toSalaryGrade,
                                LocalDate effectiveDate, String reason) {}
    public record DecisionRequest(String notes) {}
    public record Response(UUID id, UUID staffAccountId, String staffName, String staffNumber, String actionType,
                           String fromDesignation, String toDesignation, UUID fromUnitId, UUID toUnitId,
                           String fromUnitName, String toUnitName, String fromSalaryGrade, String toSalaryGrade,
                           LocalDate effectiveDate, String reason, String status, String endorsedBy, String approvedBy,
                           Instant implementedAt, String decisionNotes, Instant createdAt) {}

    @Transactional
    public Response create(CreateRequest request) {
        String actionType = request.actionType() == null ? "" : request.actionType().trim().toUpperCase();
        if (!ACTION_TYPES.contains(actionType)) throw new IllegalArgumentException("Action type must be PROMOTION or TRANSFER");
        StaffPromotionTransfer transfer = new StaffPromotionTransfer(
            request.staffAccountId(), request.staffName().trim(), request.staffNumber().trim(), actionType,
            request.fromDesignation().trim(), request.toDesignation().trim(), request.fromUnitId(), request.toUnitId(),
            blank(request.fromUnitName()), blank(request.toUnitName()), blank(request.fromSalaryGrade()),
            blank(request.toSalaryGrade()), request.effectiveDate(), request.reason().trim());
        transfer.assignInstitutionId(TenantContext.requireInstitutionId());
        transfers.save(transfer);
        audit.record(actorId(), "CREATE", "STAFF_PROMOTION_TRANSFER", transfer.getId().toString(),
            actionType + " request for " + transfer.getStaffName() + " (" + transfer.getStaffNumber() + ")");
        return respond(transfer);
    }

    @Transactional(readOnly = true)
    public List<Response> list(String status) {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<StaffPromotionTransfer> rows = status == null || status.isBlank()
            ? transfers.findByInstitutionIdOrderByCreatedAtDesc(institutionId)
            : transfers.findByInstitutionIdAndStatusOrderByCreatedAtDesc(institutionId, status.trim().toUpperCase());
        return rows.stream().map(this::respond).toList();
    }

    @Transactional
    public Response endorse(UUID id) {
        StaffPromotionTransfer transfer = owned(id);
        transfer.endorse(actorName());
        transfers.save(transfer);
        audit.record(actorId(), "ENDORSE", "STAFF_PROMOTION_TRANSFER", id.toString(), "Endorsed by " + actorName());
        return respond(transfer);
    }

    @Transactional
    public Response approve(UUID id) {
        StaffPromotionTransfer transfer = owned(id);
        transfer.approve(actorName());
        transfers.save(transfer);
        audit.record(actorId(), "APPROVE", "STAFF_PROMOTION_TRANSFER", id.toString(), "Approved by " + actorName());
        return respond(transfer);
    }

    @Transactional
    public Response reject(UUID id, DecisionRequest request) {
        StaffPromotionTransfer transfer = owned(id);
        transfer.reject(request == null ? null : blank(request.notes()));
        transfers.save(transfer);
        audit.record(actorId(), "REJECT", "STAFF_PROMOTION_TRANSFER", id.toString(),
            "Rejected by " + actorName() + (transfer.getDecisionNotes() == null ? "" : ": " + transfer.getDecisionNotes()));
        return respond(transfer);
    }

    @Transactional
    public Response implement(UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        StaffPromotionTransfer transfer = owned(id);
        transfer.implement();
        transfers.save(transfer);
        syncStaffProfile(transfer, institutionId);
        audit.record(actorId(), "IMPLEMENT", "STAFF_PROMOTION_TRANSFER", id.toString(),
            transfer.getActionType() + " implemented for " + transfer.getStaffName() + ": "
                + transfer.getFromDesignation() + " -> " + transfer.getToDesignation());
        return respond(transfer);
    }

    private void syncStaffProfile(StaffPromotionTransfer transfer, UUID institutionId) {
        if (transfer.getStaffAccountId() == null) return;
        staffProfiles.findByAccountIdAndInstitutionId(transfer.getStaffAccountId(), institutionId).ifPresent(profile -> {
            String department = transfer.getToUnitName() != null ? transfer.getToUnitName() : profile.getDepartment();
            profile.update(transfer.getToDesignation(), department, profile.getEmploymentType(), profile.getEndDate(), profile.getPhone());
            if (transfer.getToUnitId() != null) profile.assignAcademicUnit(transfer.getToUnitId(), profile.getDepartment());
            staffProfiles.save(profile);
        });
    }

    private StaffPromotionTransfer owned(UUID id) {
        return transfers.findByIdAndInstitutionId(id, TenantContext.requireInstitutionId())
            .orElseThrow(() -> new IllegalArgumentException("Promotion/transfer request not found"));
    }

    private Response respond(StaffPromotionTransfer t) {
        return new Response(t.getId(), t.getStaffAccountId(), t.getStaffName(), t.getStaffNumber(), t.getActionType(),
            t.getFromDesignation(), t.getToDesignation(), t.getFromUnitId(), t.getToUnitId(), t.getFromUnitName(),
            t.getToUnitName(), t.getFromSalaryGrade(), t.getToSalaryGrade(), t.getEffectiveDate(), t.getReason(),
            t.getStatus(), t.getEndorsedBy(), t.getApprovedBy(), t.getImplementedAt(), t.getDecisionNotes(), t.getCreatedAt());
    }

    private String blank(String value) { return value == null || value.isBlank() ? null : value.trim(); }

    private String actorName() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth == null ? "system" : auth.getName();
    }

    private UUID actorId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return null;
        return users.findByEmailIgnoreCaseAndInstitutionId(auth.getName(), TenantContext.requireInstitutionId())
            .map(UserAccount::getId).orElse(null);
    }
}
