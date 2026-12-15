package com.server.TIMS.identity.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.StaffDisciplinaryCase;
import com.server.TIMS.identity.domain.StaffDisciplinaryDecision;
import com.server.TIMS.identity.domain.StaffDisciplinaryEvidence;
import com.server.TIMS.identity.domain.StaffDisciplinaryHearing;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.StaffDisciplinaryCaseRepository;
import com.server.TIMS.identity.repository.StaffDisciplinaryDecisionRepository;
import com.server.TIMS.identity.repository.StaffDisciplinaryEvidenceRepository;
import com.server.TIMS.identity.repository.StaffDisciplinaryHearingRepository;
import com.server.TIMS.identity.repository.StaffProfileRepository;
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

/**
 * Staff disciplinary workflow: case registration, investigation/evidence, hearings,
 * decisions/sanctions and appeals (mirrors the student disciplinary model).
 */
@Service
public class StaffDisciplinaryService {
    private static final Set<String> STATUSES = Set.of(
        "OPEN", "UNDER_INVESTIGATION", "HEARING_SCHEDULED", "DECIDED", "CLOSED", "APPEALED");

    private final StaffDisciplinaryCaseRepository cases;
    private final StaffDisciplinaryEvidenceRepository evidence;
    private final StaffDisciplinaryHearingRepository hearings;
    private final StaffDisciplinaryDecisionRepository decisions;
    private final StaffProfileRepository staffProfiles;
    private final UserAccountRepository users;
    private final AuditService audit;

    public StaffDisciplinaryService(StaffDisciplinaryCaseRepository cases,
                                    StaffDisciplinaryEvidenceRepository evidence,
                                    StaffDisciplinaryHearingRepository hearings,
                                    StaffDisciplinaryDecisionRepository decisions,
                                    StaffProfileRepository staffProfiles,
                                    UserAccountRepository users, AuditService audit) {
        this.cases = cases;
        this.evidence = evidence;
        this.hearings = hearings;
        this.decisions = decisions;
        this.staffProfiles = staffProfiles;
        this.users = users;
        this.audit = audit;
    }

    public record CreateCaseRequest(UUID staffAccountId, String category, String allegation, String caseReference) {}
    public record StatusRequest(String status) {}
    public record EvidenceRequest(String title, String description, String fileReference) {}
    public record HearingRequest(LocalDate hearingDate, String panelMembers, String outcomeNotes) {}
    public record DecisionRequest(String sanction, String decisionNote, Integer appealWindowDays) {}
    public record AppealRequest(String note) {}

    public record CaseResponse(UUID id, UUID staffAccountId, String staffNumber, String caseReference, String category,
                               String allegation, String status, UUID reportedBy, Instant reportedAt, Instant createdAt) {}
    public record EvidenceResponse(UUID id, UUID caseId, String title, String description, String fileReference,
                                   UUID submittedBy, Instant createdAt) {}
    public record HearingResponse(UUID id, UUID caseId, LocalDate hearingDate, String panelMembers,
                                  String outcomeNotes, Instant createdAt) {}
    public record DecisionResponse(UUID id, UUID caseId, String sanction, String decisionNote, UUID decidedBy,
                                   Instant decidedAt, LocalDate appealDeadline, String appealStatus, String appealNote) {}

    @Transactional(readOnly = true)
    public List<CaseResponse> listCases() {
        UUID tenant = TenantContext.requireInstitutionId();
        return cases.findAllByInstitutionIdOrderByCreatedAtDesc(tenant).stream().map(this::toCaseResponse).toList();
    }

    @Transactional
    public CaseResponse createCase(CreateCaseRequest request) {
        UUID tenant = TenantContext.requireInstitutionId();
        var profile = staffProfiles.findByAccountIdAndInstitutionId(request.staffAccountId(), tenant)
            .orElseThrow(() -> new IllegalArgumentException("Staff member not found"));
        String reference = request.caseReference() != null && !request.caseReference().isBlank()
            ? request.caseReference().trim()
            : "SDC-" + LocalDate.now().getYear() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        if (cases.existsByInstitutionIdAndCaseReference(tenant, reference)) {
            throw new IllegalArgumentException("A disciplinary case with this reference already exists");
        }
        StaffDisciplinaryCase disciplinaryCase = new StaffDisciplinaryCase(reference, request.staffAccountId(),
            profile.getEmployeeNumber(), required(request.category(), "Category"), required(request.allegation(), "Allegation"),
            actorId());
        disciplinaryCase.assignInstitutionId(tenant);
        disciplinaryCase = cases.save(disciplinaryCase);
        audit.record(actorId(), "CREATE", "STAFF_DISCIPLINARY_CASE", disciplinaryCase.getId().toString(),
            "Staff disciplinary case " + reference + " opened for staff " + profile.getEmployeeNumber());
        return toCaseResponse(disciplinaryCase);
    }

    @Transactional
    public CaseResponse changeStatus(UUID caseId, StatusRequest request) {
        UUID tenant = TenantContext.requireInstitutionId();
        String status = request.status() == null ? "" : request.status().trim().toUpperCase();
        if (!STATUSES.contains(status)) throw new IllegalArgumentException("Unsupported disciplinary case status: " + status);
        StaffDisciplinaryCase disciplinaryCase = requireCase(caseId, tenant);
        disciplinaryCase.changeStatus(status);
        audit.record(actorId(), "STATUS", "STAFF_DISCIPLINARY_CASE", caseId.toString(),
            "Case " + disciplinaryCase.getCaseReference() + " moved to " + status);
        return toCaseResponse(disciplinaryCase);
    }

    @Transactional(readOnly = true)
    public List<EvidenceResponse> listEvidence(UUID caseId) {
        UUID tenant = TenantContext.requireInstitutionId();
        requireCase(caseId, tenant);
        return evidence.findAllByInstitutionIdAndCaseIdOrderByCreatedAtDesc(tenant, caseId)
            .stream().map(this::toEvidenceResponse).toList();
    }

    @Transactional
    public EvidenceResponse addEvidence(UUID caseId, EvidenceRequest request) {
        UUID tenant = TenantContext.requireInstitutionId();
        requireCase(caseId, tenant);
        StaffDisciplinaryEvidence item = new StaffDisciplinaryEvidence(caseId,
            required(request.title(), "Evidence title"), blank(request.description()), blank(request.fileReference()), actorId());
        item.assignInstitutionId(tenant);
        item = evidence.save(item);
        audit.record(actorId(), "ADD_EVIDENCE", "STAFF_DISCIPLINARY_CASE", caseId.toString(),
            "Evidence added: " + item.getTitle());
        return toEvidenceResponse(item);
    }

    @Transactional(readOnly = true)
    public List<HearingResponse> listHearings(UUID caseId) {
        UUID tenant = TenantContext.requireInstitutionId();
        requireCase(caseId, tenant);
        return hearings.findAllByInstitutionIdAndCaseIdOrderByHearingDateAsc(tenant, caseId)
            .stream().map(this::toHearingResponse).toList();
    }

    @Transactional
    public HearingResponse scheduleHearing(UUID caseId, HearingRequest request) {
        UUID tenant = TenantContext.requireInstitutionId();
        StaffDisciplinaryCase disciplinaryCase = requireCase(caseId, tenant);
        StaffDisciplinaryHearing hearing = new StaffDisciplinaryHearing(caseId, request.hearingDate(),
            blank(request.panelMembers()), blank(request.outcomeNotes()));
        hearing.assignInstitutionId(tenant);
        hearing = hearings.save(hearing);
        disciplinaryCase.changeStatus("HEARING_SCHEDULED");
        audit.record(actorId(), "SCHEDULE_HEARING", "STAFF_DISCIPLINARY_CASE", caseId.toString(),
            "Hearing scheduled for case " + disciplinaryCase.getCaseReference());
        return toHearingResponse(hearing);
    }

    @Transactional(readOnly = true)
    public List<DecisionResponse> listDecisions(UUID caseId) {
        UUID tenant = TenantContext.requireInstitutionId();
        requireCase(caseId, tenant);
        return decisions.findAllByInstitutionIdAndCaseIdOrderByCreatedAtDesc(tenant, caseId)
            .stream().map(this::toDecisionResponse).toList();
    }

    @Transactional
    public DecisionResponse recordDecision(UUID caseId, DecisionRequest request) {
        UUID tenant = TenantContext.requireInstitutionId();
        StaffDisciplinaryCase disciplinaryCase = requireCase(caseId, tenant);
        int windowDays = request.appealWindowDays() == null ? 14 : Math.max(0, request.appealWindowDays());
        StaffDisciplinaryDecision decision = new StaffDisciplinaryDecision(caseId,
            required(request.sanction(), "Sanction"), blank(request.decisionNote()), actorId(),
            LocalDate.now().plusDays(windowDays));
        decision.assignInstitutionId(tenant);
        decision = decisions.save(decision);
        disciplinaryCase.changeStatus("DECIDED");
        audit.record(actorId(), "DECIDE", "STAFF_DISCIPLINARY_CASE", caseId.toString(),
            "Decision recorded for case " + disciplinaryCase.getCaseReference() + ": " + decision.getSanction());
        return toDecisionResponse(decision);
    }

    @Transactional
    public DecisionResponse fileAppeal(UUID caseId, AppealRequest request) {
        UUID tenant = TenantContext.requireInstitutionId();
        StaffDisciplinaryCase disciplinaryCase = requireCase(caseId, tenant);
        StaffDisciplinaryDecision decision = decisions.findFirstByInstitutionIdAndCaseIdOrderByCreatedAtDesc(tenant, caseId)
            .orElseThrow(() -> new IllegalArgumentException("No decision exists for this case"));
        decision.fileAppeal(required(request.note(), "Appeal note"));
        disciplinaryCase.changeStatus("APPEALED");
        audit.record(actorId(), "APPEAL", "STAFF_DISCIPLINARY_CASE", caseId.toString(),
            "Appeal filed for case " + disciplinaryCase.getCaseReference());
        return toDecisionResponse(decision);
    }

    private StaffDisciplinaryCase requireCase(UUID caseId, UUID tenant) {
        return cases.findByIdAndInstitutionId(caseId, tenant)
            .orElseThrow(() -> new IllegalArgumentException("Staff disciplinary case not found"));
    }

    private CaseResponse toCaseResponse(StaffDisciplinaryCase row) {
        return new CaseResponse(row.getId(), row.getStaffAccountId(), row.getStaffNumber(), row.getCaseReference(),
            row.getCategory(), row.getAllegation(), row.getStatus(), row.getReportedBy(), row.getReportedAt(), row.getCreatedAt());
    }

    private EvidenceResponse toEvidenceResponse(StaffDisciplinaryEvidence row) {
        return new EvidenceResponse(row.getId(), row.getCaseId(), row.getTitle(), row.getDescription(),
            row.getFileReference(), row.getSubmittedBy(), row.getCreatedAt());
    }

    private HearingResponse toHearingResponse(StaffDisciplinaryHearing row) {
        return new HearingResponse(row.getId(), row.getCaseId(), row.getHearingDate(), row.getPanelMembers(),
            row.getOutcomeNotes(), row.getCreatedAt());
    }

    private DecisionResponse toDecisionResponse(StaffDisciplinaryDecision row) {
        return new DecisionResponse(row.getId(), row.getCaseId(), row.getSanction(), row.getDecisionNote(),
            row.getDecidedBy(), row.getDecidedAt(), row.getAppealDeadline(), row.getAppealStatus(), row.getAppealNote());
    }

    private static String required(String value, String label) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(label + " is required");
        return value.trim();
    }

    private static String blank(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private UUID actorId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return null;
        return users.findByEmailIgnoreCaseAndInstitutionId(auth.getName(), TenantContext.requireInstitutionId())
            .map(UserAccount::getId).orElse(null);
    }
}
