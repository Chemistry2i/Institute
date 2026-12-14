package com.server.TIMS.governance.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.governance.api.Check5GovernanceDtos;
import com.server.TIMS.governance.domain.AuditFinding;
import com.server.TIMS.governance.domain.ComplianceReview;
import com.server.TIMS.governance.domain.IntegrationLog;
import com.server.TIMS.governance.domain.MeetingActionItem;
import com.server.TIMS.governance.domain.MeetingAgenda;
import com.server.TIMS.governance.domain.MeetingAttendee;
import com.server.TIMS.governance.domain.MeetingMinute;
import com.server.TIMS.governance.domain.PolicyVersion;
import com.server.TIMS.governance.domain.RiskMitigationAction;
import com.server.TIMS.governance.repository.AuditFindingRepository;
import com.server.TIMS.governance.repository.ComplianceReviewRepository;
import com.server.TIMS.governance.repository.IntegrationLogRepository;
import com.server.TIMS.governance.repository.MeetingActionItemRepository;
import com.server.TIMS.governance.repository.MeetingAgendaRepository;
import com.server.TIMS.governance.repository.MeetingAttendeeRepository;
import com.server.TIMS.governance.repository.MeetingMinuteRepository;
import com.server.TIMS.governance.repository.PolicyVersionRepository;
import com.server.TIMS.governance.repository.RiskMitigationActionRepository;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.internship.domain.ResearchEthicsApproval;
import com.server.TIMS.internship.domain.ResearchExpenditure;
import com.server.TIMS.internship.domain.ResearchProgressReport;
import com.server.TIMS.internship.repository.ResearchEthicsApprovalRepository;
import com.server.TIMS.internship.repository.ResearchExpenditureRepository;
import com.server.TIMS.internship.repository.ResearchProgressReportRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class Check5GovernanceService {
    private final MeetingAgendaRepository agendas;
    private final MeetingAttendeeRepository attendees;
    private final MeetingMinuteRepository minutes;
    private final MeetingActionItemRepository actionItems;
    private final PolicyVersionRepository policyVersions;
    private final RiskMitigationActionRepository mitigationActions;
    private final ComplianceReviewRepository complianceReviews;
    private final AuditFindingRepository auditFindings;
    private final IntegrationLogRepository integrationLogs;
    private final ResearchEthicsApprovalRepository ethicsApprovals;
    private final ResearchExpenditureRepository expenditures;
    private final ResearchProgressReportRepository progressReports;
    private final UserAccountRepository users;
    private final AuditService audit;

    public Check5GovernanceService(MeetingAgendaRepository agendas, MeetingAttendeeRepository attendees,
                                   MeetingMinuteRepository minutes, MeetingActionItemRepository actionItems,
                                   PolicyVersionRepository policyVersions, RiskMitigationActionRepository mitigationActions,
                                   ComplianceReviewRepository complianceReviews, AuditFindingRepository auditFindings,
                                   IntegrationLogRepository integrationLogs, ResearchEthicsApprovalRepository ethicsApprovals,
                                   ResearchExpenditureRepository expenditures, ResearchProgressReportRepository progressReports,
                                   UserAccountRepository users, AuditService audit) {
        this.agendas = agendas; this.attendees = attendees; this.minutes = minutes; this.actionItems = actionItems;
        this.policyVersions = policyVersions; this.mitigationActions = mitigationActions;
        this.complianceReviews = complianceReviews; this.auditFindings = auditFindings; this.integrationLogs = integrationLogs;
        this.ethicsApprovals = ethicsApprovals; this.expenditures = expenditures; this.progressReports = progressReports;
        this.users = users; this.audit = audit;
    }

    private UUID inst() { return TenantContext.requireInstitutionId(); }
    private UUID actor() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return null;
        return users.findByEmailIgnoreCaseAndInstitutionId(auth.getName(), inst()).map(UserAccount::getId).orElse(null);
    }
    private <T> T require(java.util.Optional<T> value, String label) {
        return value.orElseThrow(() -> new IllegalArgumentException(label + " not found"));
    }

    @Transactional
    public Check5GovernanceDtos.MeetingAgendaResponse createAgenda(Check5GovernanceDtos.MeetingAgendaRequest r) {
        var e = new MeetingAgenda(r.meetingId(), r.title(), r.description(), r.presenterId(), r.sortOrder() == null ? 0 : r.sortOrder());
        e.assignInstitutionId(inst()); agendas.save(e);
        audit.record(actor(), "CREATE", "MEETING_AGENDA", e.getId().toString(), r.title());
        return agenda(e);
    }
    @Transactional(readOnly = true)
    public List<Check5GovernanceDtos.MeetingAgendaResponse> agendas(UUID meetingId) {
        return (meetingId == null ? agendas.findByInstitutionIdOrderByCreatedAtDesc(inst())
            : agendas.findAllByInstitutionIdAndMeetingIdOrderBySortOrderAsc(inst(), meetingId)).stream().map(this::agenda).toList();
    }
    private Check5GovernanceDtos.MeetingAgendaResponse agenda(MeetingAgenda e) {
        return new Check5GovernanceDtos.MeetingAgendaResponse(e.getId(), e.getMeetingId(), e.getTitle(), e.getDescription(), e.getPresenterId(), e.getSortOrder(), e.getCreatedAt());
    }

    @Transactional
    public Check5GovernanceDtos.MeetingAttendeeResponse createAttendee(Check5GovernanceDtos.MeetingAttendeeRequest r) {
        var e = new MeetingAttendee(r.meetingId(), r.userId(), r.attended(), r.apologies());
        e.assignInstitutionId(inst()); attendees.save(e); return attendee(e);
    }
    @Transactional(readOnly = true)
    public List<Check5GovernanceDtos.MeetingAttendeeResponse> attendees(UUID meetingId) {
        return (meetingId == null ? attendees.findByInstitutionIdOrderByCreatedAtDesc(inst())
            : attendees.findAllByInstitutionIdAndMeetingId(inst(), meetingId)).stream().map(this::attendee).toList();
    }
    private Check5GovernanceDtos.MeetingAttendeeResponse attendee(MeetingAttendee e) {
        return new Check5GovernanceDtos.MeetingAttendeeResponse(e.getId(), e.getMeetingId(), e.getUserId(), e.getAttended(), e.getApologies());
    }

    @Transactional
    public Check5GovernanceDtos.MeetingMinuteResponse createMinute(Check5GovernanceDtos.MeetingMinuteRequest r) {
        var e = new MeetingMinute(r.meetingId(), r.minuteText(), r.recordedBy(), r.approved());
        e.assignInstitutionId(inst()); minutes.save(e); return minute(e);
    }
    @Transactional(readOnly = true)
    public List<Check5GovernanceDtos.MeetingMinuteResponse> minutes(UUID meetingId) {
        return (meetingId == null ? minutes.findByInstitutionIdOrderByCreatedAtDesc(inst())
            : minutes.findAllByInstitutionIdAndMeetingIdOrderByCreatedAtDesc(inst(), meetingId)).stream().map(this::minute).toList();
    }
    private Check5GovernanceDtos.MeetingMinuteResponse minute(MeetingMinute e) {
        return new Check5GovernanceDtos.MeetingMinuteResponse(e.getId(), e.getMeetingId(), e.getMinuteText(), e.getRecordedBy(), e.getApproved(), e.getCreatedAt());
    }

    @Transactional
    public Check5GovernanceDtos.MeetingActionItemResponse createActionItem(Check5GovernanceDtos.MeetingActionItemRequest r) {
        var e = new MeetingActionItem(r.meetingId(), r.resolutionId(), r.title(), r.responsibleUserId(), r.dueDate(), r.status() == null ? "OPEN" : r.status());
        e.assignInstitutionId(inst()); actionItems.save(e); return actionItem(e);
    }
    @Transactional(readOnly = true)
    public List<Check5GovernanceDtos.MeetingActionItemResponse> actionItems(UUID meetingId) {
        return (meetingId == null ? actionItems.findByInstitutionIdOrderByCreatedAtDesc(inst())
            : actionItems.findAllByInstitutionIdAndMeetingIdOrderByCreatedAtDesc(inst(), meetingId)).stream().map(this::actionItem).toList();
    }
    @Transactional
    public Check5GovernanceDtos.MeetingActionItemResponse updateActionItemStatus(UUID id, String status) {
        var e = require(actionItems.findByIdAndInstitutionId(id, inst()), "Meeting action item");
        e.setStatus(status); actionItems.save(e);
        audit.record(actor(), "UPDATE_STATUS", "MEETING_ACTION_ITEM", id.toString(), status);
        return actionItem(e);
    }
    private Check5GovernanceDtos.MeetingActionItemResponse actionItem(MeetingActionItem e) {
        return new Check5GovernanceDtos.MeetingActionItemResponse(e.getId(), e.getMeetingId(), e.getResolutionId(), e.getTitle(), e.getResponsibleUserId(), e.getDueDate(), e.getStatus(), e.getCreatedAt());
    }

    @Transactional
    public Check5GovernanceDtos.PolicyVersionResponse createPolicyVersion(Check5GovernanceDtos.PolicyVersionRequest r) {
        var e = new PolicyVersion(r.policyId(), r.versionNumber(), r.changeSummary(), r.documentReference(), r.effectiveFrom(), r.approvedBy());
        e.assignInstitutionId(inst()); policyVersions.save(e); return policyVersion(e);
    }
    @Transactional(readOnly = true)
    public List<Check5GovernanceDtos.PolicyVersionResponse> policyVersions(UUID policyId) {
        return (policyId == null ? policyVersions.findByInstitutionIdOrderByCreatedAtDesc(inst())
            : policyVersions.findAllByInstitutionIdAndPolicyIdOrderByVersionNumberDesc(inst(), policyId)).stream().map(this::policyVersion).toList();
    }
    private Check5GovernanceDtos.PolicyVersionResponse policyVersion(PolicyVersion e) {
        return new Check5GovernanceDtos.PolicyVersionResponse(e.getId(), e.getPolicyId(), e.getVersionNumber(), e.getChangeSummary(), e.getDocumentReference(), e.getEffectiveFrom(), e.getApprovedBy());
    }

    @Transactional
    public Check5GovernanceDtos.RiskMitigationResponse createMitigation(Check5GovernanceDtos.RiskMitigationRequest r) {
        var e = new RiskMitigationAction(r.riskRegisterId(), r.action(), r.responsibleUserId(), r.dueDate(), r.status() == null ? "OPEN" : r.status());
        e.assignInstitutionId(inst()); mitigationActions.save(e); return mitigation(e);
    }
    @Transactional(readOnly = true)
    public List<Check5GovernanceDtos.RiskMitigationResponse> mitigations(UUID riskRegisterId) {
        return (riskRegisterId == null ? mitigationActions.findByInstitutionIdOrderByCreatedAtDesc(inst())
            : mitigationActions.findAllByInstitutionIdAndRiskRegisterId(inst(), riskRegisterId)).stream().map(this::mitigation).toList();
    }
    @Transactional
    public Check5GovernanceDtos.RiskMitigationResponse updateMitigationStatus(UUID id, String status) {
        var e = require(mitigationActions.findByIdAndInstitutionId(id, inst()), "Risk mitigation action");
        e.setStatus(status); mitigationActions.save(e); return mitigation(e);
    }
    private Check5GovernanceDtos.RiskMitigationResponse mitigation(RiskMitigationAction e) {
        return new Check5GovernanceDtos.RiskMitigationResponse(e.getId(), e.getRiskRegisterId(), e.getAction(), e.getResponsibleUserId(), e.getDueDate(), e.getStatus());
    }

    @Transactional
    public Check5GovernanceDtos.ComplianceReviewResponse createComplianceReview(Check5GovernanceDtos.ComplianceReviewRequest r) {
        var e = new ComplianceReview(r.title(), r.scope(), r.reviewedBy(), r.reviewDate(), r.status() == null ? "SCHEDULED" : r.status(), r.summary());
        e.assignInstitutionId(inst()); complianceReviews.save(e); return compliance(e);
    }
    @Transactional(readOnly = true)
    public List<Check5GovernanceDtos.ComplianceReviewResponse> complianceReviews() {
        return complianceReviews.findByInstitutionIdOrderByCreatedAtDesc(inst()).stream().map(this::compliance).toList();
    }
    @Transactional
    public Check5GovernanceDtos.ComplianceReviewResponse updateComplianceStatus(UUID id, String status) {
        var e = require(complianceReviews.findByIdAndInstitutionId(id, inst()), "Compliance review");
        e.setStatus(status); complianceReviews.save(e); return compliance(e);
    }
    private Check5GovernanceDtos.ComplianceReviewResponse compliance(ComplianceReview e) {
        return new Check5GovernanceDtos.ComplianceReviewResponse(e.getId(), e.getTitle(), e.getScope(), e.getReviewedBy(), e.getReviewDate(), e.getStatus(), e.getSummary());
    }

    @Transactional
    public Check5GovernanceDtos.AuditFindingResponse createAuditFinding(Check5GovernanceDtos.AuditFindingRequest r) {
        var e = new AuditFinding(r.title(), r.category(), r.severity(), r.recommendation(), r.responsibleUserId(), r.dueDate(), r.status() == null ? "OPEN" : r.status(), r.linkedPolicyId());
        e.assignInstitutionId(inst()); auditFindings.save(e); return finding(e);
    }
    @Transactional(readOnly = true)
    public List<Check5GovernanceDtos.AuditFindingResponse> auditFindings() {
        return auditFindings.findByInstitutionIdOrderByCreatedAtDesc(inst()).stream().map(this::finding).toList();
    }
    @Transactional
    public Check5GovernanceDtos.AuditFindingResponse updateFindingStatus(UUID id, String status) {
        var e = require(auditFindings.findByIdAndInstitutionId(id, inst()), "Audit finding");
        e.setStatus(status); auditFindings.save(e); return finding(e);
    }
    private Check5GovernanceDtos.AuditFindingResponse finding(AuditFinding e) {
        return new Check5GovernanceDtos.AuditFindingResponse(e.getId(), e.getTitle(), e.getCategory(), e.getSeverity(), e.getRecommendation(), e.getResponsibleUserId(), e.getDueDate(), e.getStatus(), e.getLinkedPolicyId());
    }

    @Transactional
    public Check5GovernanceDtos.IntegrationLogResponse createIntegrationLog(Check5GovernanceDtos.IntegrationLogRequest r) {
        var e = new IntegrationLog(r.integrationName(), r.direction(), r.status(), r.message(), r.entityType(), r.entityId());
        e.assignInstitutionId(inst()); integrationLogs.save(e); return log(e);
    }
    @Transactional(readOnly = true)
    public List<Check5GovernanceDtos.IntegrationLogResponse> integrationLogs() {
        return integrationLogs.findByInstitutionIdOrderByCreatedAtDesc(inst()).stream().map(this::log).toList();
    }
    private Check5GovernanceDtos.IntegrationLogResponse log(IntegrationLog e) {
        return new Check5GovernanceDtos.IntegrationLogResponse(e.getId(), e.getIntegrationName(), e.getDirection(), e.getStatus(), e.getMessage(), e.getEntityType(), e.getEntityId(), e.getCreatedAt());
    }

    @Transactional
    public Check5GovernanceDtos.ResearchEthicsResponse createEthicsApproval(Check5GovernanceDtos.ResearchEthicsRequest r) {
        var e = new ResearchEthicsApproval(r.projectId(), r.proposalId(), r.committeeDecision(), r.conditions(), r.approvedBy(), r.expiresOn(), r.status());
        e.assignInstitutionId(inst()); ethicsApprovals.save(e); return ethics(e);
    }
    @Transactional(readOnly = true)
    public List<Check5GovernanceDtos.ResearchEthicsResponse> ethicsApprovals(UUID projectId) {
        return (projectId == null ? ethicsApprovals.findByInstitutionIdOrderByCreatedAtDesc(inst())
            : ethicsApprovals.findAllByInstitutionIdAndProjectId(inst(), projectId)).stream().map(this::ethics).toList();
    }
    private Check5GovernanceDtos.ResearchEthicsResponse ethics(ResearchEthicsApproval e) {
        return new Check5GovernanceDtos.ResearchEthicsResponse(e.getId(), e.getProjectId(), e.getProposalId(), e.getCommitteeDecision(), e.getConditions(), e.getApprovedBy(), e.getExpiresOn(), e.getStatus());
    }

    @Transactional
    public Check5GovernanceDtos.ResearchExpenditureResponse createExpenditure(Check5GovernanceDtos.ResearchExpenditureRequest r) {
        var e = new ResearchExpenditure(r.fundingRequestId(), r.projectId(), r.amount(), r.currency(), r.description(), r.spentOn(), r.status() == null ? "PENDING" : r.status());
        e.assignInstitutionId(inst()); expenditures.save(e); return expenditure(e);
    }
    @Transactional(readOnly = true)
    public List<Check5GovernanceDtos.ResearchExpenditureResponse> expenditures(UUID projectId) {
        return (projectId == null ? expenditures.findByInstitutionIdOrderByCreatedAtDesc(inst())
            : expenditures.findAllByInstitutionIdAndProjectIdOrderByCreatedAtDesc(inst(), projectId)).stream().map(this::expenditure).toList();
    }
    @Transactional
    public Check5GovernanceDtos.ResearchExpenditureResponse updateExpenditureStatus(UUID id, String status) {
        var e = require(expenditures.findByIdAndInstitutionId(id, inst()), "Research expenditure");
        e.setStatus(status); expenditures.save(e); return expenditure(e);
    }
    private Check5GovernanceDtos.ResearchExpenditureResponse expenditure(ResearchExpenditure e) {
        return new Check5GovernanceDtos.ResearchExpenditureResponse(e.getId(), e.getFundingRequestId(), e.getProjectId(), e.getAmount(), e.getCurrency(), e.getDescription(), e.getSpentOn(), e.getStatus());
    }

    @Transactional
    public Check5GovernanceDtos.ResearchProgressReportResponse createProgressReport(Check5GovernanceDtos.ResearchProgressReportRequest r) {
        var e = new ResearchProgressReport(r.projectId(), r.reportedBy(), r.progressSummary(), r.percentageComplete(), r.reportDate());
        e.assignInstitutionId(inst()); progressReports.save(e); return progress(e);
    }
    @Transactional(readOnly = true)
    public List<Check5GovernanceDtos.ResearchProgressReportResponse> progressReports(UUID projectId) {
        return (projectId == null ? progressReports.findByInstitutionIdOrderByCreatedAtDesc(inst())
            : progressReports.findAllByInstitutionIdAndProjectIdOrderByCreatedAtDesc(inst(), projectId)).stream().map(this::progress).toList();
    }
    private Check5GovernanceDtos.ResearchProgressReportResponse progress(ResearchProgressReport e) {
        return new Check5GovernanceDtos.ResearchProgressReportResponse(e.getId(), e.getProjectId(), e.getReportedBy(), e.getProgressSummary(), e.getPercentageComplete(), e.getReportDate());
    }
}
