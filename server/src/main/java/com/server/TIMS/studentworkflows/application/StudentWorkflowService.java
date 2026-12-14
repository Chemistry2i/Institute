package com.server.TIMS.studentworkflows.application;

import com.server.TIMS.academic.domain.AcademicPeriod;
import com.server.TIMS.academic.domain.CourseUnit;
import com.server.TIMS.academic.domain.Programme;
import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.CourseUnitRepository;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentStatus;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.studentworkflows.api.StudentWorkflowDtos;
import com.server.TIMS.studentworkflows.domain.*;
import com.server.TIMS.studentworkflows.repository.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.UUID;

@Service
public class StudentWorkflowService {
    private final ProgrammeChangeRequestRepository programmeChanges;
    private final CourseAddDropRequestRepository courseAddDrops;
    private final CreditTransferRequestRepository creditTransfers;
    private final RetakeRegistrationRepository retakes;
    private final SpecialExaminationRequestRepository specialExams;
    private final ResultsAppealRepository resultsAppeals;
    private final StudentDefermentRequestRepository deferments;
    private final StudentDisciplinaryCaseRepository disciplinaryCases;
    private final StudentComplaintRepository complaints;
    private final ExaminationPaperRepository examPapers;
    private final ExaminationTimetableRepository examTimetables;
    private final StudentRepository students;
    private final ProgrammeRepository programmes;
    private final CourseUnitRepository courseUnits;
    private final AcademicPeriodRepository periods;
    private final UserAccountRepository users;
    private final AuditService audit;
    private com.server.TIMS.finance.application.FinanceService financeService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setFinanceService(com.server.TIMS.finance.application.FinanceService financeService) {
        this.financeService = financeService;
    }
    private AcademicProbationRecordRepository probationRecords;
    private StudentProfileChangeRequestRepository profileChangeRequests;
    private com.server.TIMS.institutionalops.repository.InstitutionalRuleRepository institutionalRules;
    private com.server.TIMS.registration.repository.CourseRegistrationRepository courseRegistrations;
    private com.server.TIMS.lifecycle.repository.RegistrationPeriodRepository registrationPeriods;
    private com.server.TIMS.governance.application.OrganisationalScopeService organisationalScope;
    private com.server.TIMS.finance.repository.InvoiceRepository invoices;
    private com.server.TIMS.finance.repository.InvoiceLineRepository invoiceLines;
    private jakarta.persistence.EntityManager entityManager;
    private com.server.TIMS.governance.application.ApprovalEngineService approvalEngine;
    private StudentCreditExemptionRepository creditExemptions;
    private com.server.TIMS.governance.repository.ApprovalInstanceRepository approvalInstances;
    private com.server.TIMS.registration.application.RegistrationService registrationService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setExtendedWorkflowRepos(
            AcademicProbationRecordRepository probationRecords,
            StudentProfileChangeRequestRepository profileChangeRequests,
            com.server.TIMS.institutionalops.repository.InstitutionalRuleRepository institutionalRules,
            com.server.TIMS.registration.repository.CourseRegistrationRepository courseRegistrations,
            com.server.TIMS.lifecycle.repository.RegistrationPeriodRepository registrationPeriods,
            com.server.TIMS.governance.application.OrganisationalScopeService organisationalScope,
            com.server.TIMS.finance.repository.InvoiceRepository invoices,
            com.server.TIMS.finance.repository.InvoiceLineRepository invoiceLines,
            jakarta.persistence.EntityManager entityManager,
            com.server.TIMS.governance.application.ApprovalEngineService approvalEngine,
            StudentCreditExemptionRepository creditExemptions,
            com.server.TIMS.governance.repository.ApprovalInstanceRepository approvalInstances) {
        this.probationRecords = probationRecords;
        this.profileChangeRequests = profileChangeRequests;
        this.institutionalRules = institutionalRules;
        this.courseRegistrations = courseRegistrations;
        this.registrationPeriods = registrationPeriods;
        this.organisationalScope = organisationalScope;
        this.invoices = invoices;
        this.invoiceLines = invoiceLines;
        this.entityManager = entityManager;
        this.approvalEngine = approvalEngine;
        this.creditExemptions = creditExemptions;
        this.approvalInstances = approvalInstances;
    }

    public void setExtendedWorkflowRepos(
            AcademicProbationRecordRepository probationRecords,
            StudentProfileChangeRequestRepository profileChangeRequests,
            com.server.TIMS.institutionalops.repository.InstitutionalRuleRepository institutionalRules,
            com.server.TIMS.registration.repository.CourseRegistrationRepository courseRegistrations,
            com.server.TIMS.lifecycle.repository.RegistrationPeriodRepository registrationPeriods,
            com.server.TIMS.governance.application.OrganisationalScopeService organisationalScope,
            com.server.TIMS.finance.repository.InvoiceRepository invoices,
            com.server.TIMS.finance.repository.InvoiceLineRepository invoiceLines,
            jakarta.persistence.EntityManager entityManager,
            com.server.TIMS.governance.application.ApprovalEngineService approvalEngine) {
        setExtendedWorkflowRepos(probationRecords, profileChangeRequests, institutionalRules,
            courseRegistrations, registrationPeriods, organisationalScope, invoices, invoiceLines,
            entityManager, approvalEngine, null, null);
    }

    private com.server.TIMS.student.application.CurrentStudentProvider currentStudentProvider;
    private com.server.TIMS.academic.repository.GradeBandRepository gradeBands;
    private com.server.TIMS.student.repository.StudentStatusHistoryRepository studentStatusHistory;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setWorkflowLifecycleHelpers(
            com.server.TIMS.student.application.CurrentStudentProvider currentStudentProvider,
            com.server.TIMS.academic.repository.GradeBandRepository gradeBands,
            com.server.TIMS.student.repository.StudentStatusHistoryRepository studentStatusHistory) {
        this.currentStudentProvider = currentStudentProvider;
        this.gradeBands = gradeBands;
        this.studentStatusHistory = studentStatusHistory;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setRegistrationService(
            com.server.TIMS.registration.application.RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    private ResultsRemarkRequestRepository resultsRemarks;
    private AcademicImprovementPlanRepository improvementPlans;
    private DiscontinuationRecordRepository discontinuations;
    private SupplementaryExaminationRepository supplementaryExams;
    private DisciplinaryEvidenceRepository disciplinaryEvidence;
    private DisciplinaryHearingRepository disciplinaryHearings;
    private DisciplinaryDecisionRepository disciplinaryDecisions;
    private ComplaintAssignmentRepository complaintAssignments;
    private ComplaintResolutionRepository complaintResolutions;
    private StudentReturnRequestRepository studentReturns;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setCheck5StudentWorkflowRepos(
            ResultsRemarkRequestRepository resultsRemarks,
            AcademicImprovementPlanRepository improvementPlans,
            DiscontinuationRecordRepository discontinuations,
            SupplementaryExaminationRepository supplementaryExams,
            DisciplinaryEvidenceRepository disciplinaryEvidence,
            DisciplinaryHearingRepository disciplinaryHearings,
            DisciplinaryDecisionRepository disciplinaryDecisions,
            ComplaintAssignmentRepository complaintAssignments,
            ComplaintResolutionRepository complaintResolutions,
            StudentReturnRequestRepository studentReturns) {
        this.resultsRemarks = resultsRemarks;
        this.improvementPlans = improvementPlans;
        this.discontinuations = discontinuations;
        this.supplementaryExams = supplementaryExams;
        this.disciplinaryEvidence = disciplinaryEvidence;
        this.disciplinaryHearings = disciplinaryHearings;
        this.disciplinaryDecisions = disciplinaryDecisions;
        this.complaintAssignments = complaintAssignments;
        this.complaintResolutions = complaintResolutions;
        this.studentReturns = studentReturns;
    }

    private void requireCheck5Repo(Object repo, String name) {
        if (repo == null) {
            throw new IllegalStateException(name + " repository is not available");
        }
    }

    private void requireApprovalDecision(UUID institutionId, String entityType, UUID entityId, String decision) {
        if (approvalInstances == null) return;
        var instance = approvalInstances.findFirstByInstitutionIdAndEntityTypeAndEntityIdOrderByUpdatedAtDesc(
            institutionId, entityType, entityId.toString()).orElse(null);
        if (instance == null) return;
        boolean approved = "APPROVED".equals(instance.getStatus());
        boolean rejected = "REJECTED".equals(instance.getStatus());
        if (!approved && !rejected) {
            throw new IllegalArgumentException("Complete the configured approval-engine workflow before deciding this request");
        }
        boolean businessApproval = "APPROVED".equals(decision) || "ACCEPTED".equals(decision);
        if (approved != businessApproval) {
            throw new IllegalArgumentException("The business decision must match the approval-engine outcome");
        }
    }

    private void trySubmitApprovalEngine(UUID inst, UUID studentId, String entityType, UUID entityId, String title) {
        if (approvalEngine == null) return;
        try {
            UUID unitId = students.findByIdAndInstitutionId(studentId, inst)
                .flatMap(s -> programmes.findByIdAndInstitutionId(s.getProgrammeId(), inst))
                .map(Programme::getDepartmentId)
                .orElse(null);
            approvalEngine.submit(new com.server.TIMS.governance.api.GovernanceDtos.ApprovalSubmitRequest(
                entityType, entityType, entityId.toString(), unitId, title, title));
        } catch (IllegalArgumentException exception) {
            if (exception.getMessage() == null || !exception.getMessage().startsWith("Approval workflow not found:")) {
                throw exception;
            }
        }
    }

    private com.server.TIMS.institutionalops.domain.InstitutionalRule currentRule(UUID inst) {
        if (institutionalRules == null) return new com.server.TIMS.institutionalops.domain.InstitutionalRule();
        return institutionalRules.findByInstitutionId(inst)
            .orElseGet(com.server.TIMS.institutionalops.domain.InstitutionalRule::new);
    }

    private boolean isStudentInScope(UUID inst, UUID studentId) {
        if (organisationalScope == null) return true;
        var scopedUnits = organisationalScope.scopedUnitIdsIfRestricted();
        if (scopedUnits.isEmpty()) return true;
        return students.findByIdAndInstitutionId(studentId, inst)
            .flatMap(s -> programmes.findByIdAndInstitutionId(s.getProgrammeId(), inst))
            .map(p -> p.getDepartmentId() != null && scopedUnits.get().contains(p.getDepartmentId()))
            .orElse(false);
    }

    public StudentWorkflowService(
            ProgrammeChangeRequestRepository programmeChanges,
            CourseAddDropRequestRepository courseAddDrops,
            CreditTransferRequestRepository creditTransfers,
            RetakeRegistrationRepository retakes,
            SpecialExaminationRequestRepository specialExams,
            ResultsAppealRepository resultsAppeals,
            StudentDefermentRequestRepository deferments,
            StudentDisciplinaryCaseRepository disciplinaryCases,
            StudentComplaintRepository complaints,
            ExaminationPaperRepository examPapers,
            ExaminationTimetableRepository examTimetables,
            StudentRepository students,
            ProgrammeRepository programmes,
            CourseUnitRepository courseUnits,
            AcademicPeriodRepository periods,
            UserAccountRepository users,
            AuditService audit) {
        this.programmeChanges = programmeChanges;
        this.courseAddDrops = courseAddDrops;
        this.creditTransfers = creditTransfers;
        this.retakes = retakes;
        this.specialExams = specialExams;
        this.resultsAppeals = resultsAppeals;
        this.deferments = deferments;
        this.disciplinaryCases = disciplinaryCases;
        this.complaints = complaints;
        this.examPapers = examPapers;
        this.examTimetables = examTimetables;
        this.students = students;
        this.programmes = programmes;
        this.courseUnits = courseUnits;
        this.periods = periods;
        this.users = users;
        this.audit = audit;
    }

    private UUID currentActorId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) return null;
        return users.findByEmail(auth.getName()).map(UserAccount::getId).orElse(null);
    }

    private Student requireCurrentStudent(UUID institutionId) {
        if (currentStudentProvider != null) {
            return currentStudentProvider.currentStudent();
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) {
            throw new IllegalArgumentException("Authentication required");
        }
        UserAccount user = users.findByEmail(auth.getName())
            .orElseThrow(() -> new IllegalArgumentException("User account not found"));
        return students.findByEmailIgnoreCaseAndInstitutionId(user.getEmail(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student profile not found for current user"));
    }

    private Student resolveStudent(UUID institutionId, UUID requestedStudentId, boolean selfOnly) {
        if (selfOnly || requestedStudentId == null) {
            return requireCurrentStudent(institutionId);
        }
        return students.findByIdAndInstitutionId(requestedStudentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
    }

    private String studentLabel(UUID institutionId, UUID studentId) {
        return students.findByIdAndInstitutionId(studentId, institutionId)
            .map(s -> s.getStudentNumber() + " · " + s.getFirstName() + " " + s.getLastName())
            .orElse(studentId.toString());
    }

    private String programmeLabel(UUID institutionId, UUID programmeId) {
        return programmes.findByIdAndInstitutionId(programmeId, institutionId)
            .map(p -> p.getCode() + " · " + p.getName())
            .orElse(programmeId.toString());
    }

    private String courseLabel(UUID institutionId, UUID courseUnitId) {
        return courseUnits.findByIdAndInstitutionId(courseUnitId, institutionId)
            .map(c -> c.getCode() + " · " + c.getTitle())
            .orElse(courseUnitId.toString());
    }

    private String periodLabel(UUID institutionId, UUID periodId) {
        return periods.findByIdAndInstitutionId(periodId, institutionId)
            .map(p -> p.getAcademicYear() + " · " + p.getSemester().name())
            .orElse(periodId.toString());
    }

    // ---- 1.1 Programme Change ----
    @Transactional(readOnly = true)
    public List<StudentWorkflowDtos.ProgrammeChangeResponse> listProgrammeChanges() {
        UUID inst = TenantContext.requireInstitutionId();
        return programmeChanges.findByInstitutionIdOrderByCreatedAtDesc(inst).stream()
            .filter(r -> isStudentInScope(inst, r.getStudentId()))
            .map(r -> toProgrammeChangeResponse(r, inst)).toList();
    }

    @Transactional
    public StudentWorkflowDtos.ProgrammeChangeResponse createProgrammeChange(
            StudentWorkflowDtos.ProgrammeChangeCreateRequest req, boolean selfOnly) {
        UUID inst = TenantContext.requireInstitutionId();
        Student student = resolveStudent(inst, req.studentId(), selfOnly);
        programmes.findByIdAndInstitutionId(req.toProgrammeId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Requested programme not found"));
        if (student.getProgrammeId().equals(req.toProgrammeId())) {
            throw new IllegalArgumentException("Requested programme is already assigned to the student");
        }
        ProgrammeChangeRequest entity = new ProgrammeChangeRequest(
            student.getId(), student.getProgrammeId(), req.toProgrammeId(), req.reason().trim());
        entity.assignInstitutionId(inst);
        programmeChanges.save(entity);
        trySubmitApprovalEngine(inst, student.getId(), "PROGRAMME_CHANGE", entity.getId(),
            "Programme change for " + student.getStudentNumber());
        audit.record(currentActorId(), "SUBMIT_PROGRAMME_CHANGE", "PROGRAMME_CHANGE_REQUEST",
            entity.getId().toString(), student.getStudentNumber());
        return toProgrammeChangeResponse(entity, inst);
    }

    @Transactional
    public StudentWorkflowDtos.ProgrammeChangeResponse decideProgrammeChange(
            UUID id, StudentWorkflowDtos.ProgrammeChangeDecisionRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        ProgrammeChangeRequest entity = programmeChanges.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Programme change request not found"));
        UUID actor = currentActorId();
        String status = req.status().trim().toUpperCase();
        requireApprovalDecision(inst, "PROGRAMME_CHANGE", entity.getId(), status);
        entity.decide(status, req.decisionNotes(), req.academicEligibilityNotes(), req.creditTransferNotes(), actor);
        if ("APPROVED".equals(status)) {
            Student student = students.findByIdAndInstitutionId(entity.getStudentId(), inst)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));
            if (courseRegistrations != null) {
                for (AcademicPeriod p : periods.findAllByInstitutionIdAndActiveTrue(inst)) {
                    boolean hasActive = courseRegistrations.findByInstitutionIdAndStudentIdAndAcademicPeriodId(
                            inst, student.getId(), p.getId()).stream()
                        .anyMatch(r -> r.getStatus() != com.server.TIMS.registration.domain.RegistrationStatus.DROPPED);
                    if (hasActive) {
                        throw new IllegalArgumentException("Drop active course registrations before approving a programme change");
                    }
                }
            }
            UUID oldProgrammeId = student.getProgrammeId();
            student.changeProgramme(entity.getToProgrammeId());
            students.save(student);
            if (studentStatusHistory != null && actor != null) {
                var hist = new com.server.TIMS.student.domain.StudentStatusHistory(
                    student.getId(), student.getStatus(), student.getStatus(),
                    "Programme changed from " + programmeLabel(inst, oldProgrammeId) + " to " + programmeLabel(inst, entity.getToProgrammeId()),
                    null, actor);
                hist.assignInstitutionId(inst);
                studentStatusHistory.save(hist);
            }
        }
        programmeChanges.save(entity);
        audit.record(actor, "DECIDE_PROGRAMME_CHANGE", "PROGRAMME_CHANGE_REQUEST", id.toString(), status);
        return toProgrammeChangeResponse(entity, inst);
    }

    // ---- 1.2 Course Add & Drop ----
    @Transactional(readOnly = true)
    public List<StudentWorkflowDtos.CourseAddDropResponse> listCourseAddDrops() {
        UUID inst = TenantContext.requireInstitutionId();
        return courseAddDrops.findByInstitutionIdOrderByCreatedAtDesc(inst).stream()
            .filter(r -> isStudentInScope(inst, r.getStudentId()))
            .map(r -> toCourseAddDropResponse(r, inst)).toList();
    }

    @Transactional
    public StudentWorkflowDtos.CourseAddDropResponse createCourseAddDrop(
            StudentWorkflowDtos.CourseAddDropCreateRequest req, boolean selfOnly) {
        UUID inst = TenantContext.requireInstitutionId();
        Student student = resolveStudent(inst, req.studentId(), selfOnly);
        periods.findByIdAndInstitutionId(req.academicPeriodId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        courseUnits.findByIdAndInstitutionId(req.courseUnitId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Course unit not found"));
        if (selfOnly && registrationPeriods != null) {
            var activeWindow = registrationPeriods
                .findFirstByInstitutionIdAndAcademicPeriodIdAndActiveTrue(inst, req.academicPeriodId())
                .orElse(null);
            if (activeWindow != null && !activeWindow.isOpenOn(java.time.LocalDate.now())) {
                throw new IllegalArgumentException("Course add/drop window is currently closed for this academic period");
            }
        }
        CourseAddDropRequest entity = new CourseAddDropRequest(
            student.getId(), req.academicPeriodId(), req.courseUnitId(),
            req.actionType().trim().toUpperCase(), req.reason().trim());
        entity.assignInstitutionId(inst);
        courseAddDrops.save(entity);
        trySubmitApprovalEngine(inst, student.getId(), "COURSE_ADD_DROP", entity.getId(),
            "Course " + entity.getActionType().toLowerCase() + " request for " + student.getStudentNumber());
        audit.record(currentActorId(), "SUBMIT_ADD_DROP", "COURSE_ADD_DROP", entity.getId().toString(), entity.getActionType());
        return toCourseAddDropResponse(entity, inst);
    }

    @Transactional
    public StudentWorkflowDtos.CourseAddDropResponse decideCourseAddDrop(
            UUID id, StudentWorkflowDtos.CourseAddDropDecisionRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        CourseAddDropRequest entity = courseAddDrops.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Course add/drop request not found"));
        UUID actor = currentActorId();
        String status = req.status().trim().toUpperCase();
        requireApprovalDecision(inst, "COURSE_ADD_DROP", entity.getId(), status);
        entity.decide(status, req.prerequisiteChecked(), req.creditLimitChecked(), req.decisionNotes(), actor);
        if ("APPROVED".equals(status) && courseRegistrations != null) {
            List<com.server.TIMS.registration.domain.CourseRegistration> existingRegs =
                courseRegistrations.findByInstitutionIdAndStudentIdAndAcademicPeriodId(
                    inst, entity.getStudentId(), entity.getAcademicPeriodId());
            if ("ADD".equals(entity.getActionType())) {
                boolean alreadyRegistered = existingRegs.stream().anyMatch(r ->
                    r.getCourseUnitId().equals(entity.getCourseUnitId())
                        && r.getStatus() == com.server.TIMS.registration.domain.RegistrationStatus.REGISTERED);
                if (!alreadyRegistered) {
                    if (registrationService != null) {
                        registrationService.register(new com.server.TIMS.registration.api.RegistrationDtos.CreateRequest(
                            entity.getStudentId(), entity.getCourseUnitId(), entity.getAcademicPeriodId()));
                    } else {
                    int maxCredits = currentRule(inst).getMaxCreditsPerSemester();
                    int currentCredits = existingRegs.stream()
                        .filter(r -> r.getStatus() == com.server.TIMS.registration.domain.RegistrationStatus.REGISTERED)
                        .mapToInt(r -> courseUnits.findByIdAndInstitutionId(r.getCourseUnitId(), inst)
                            .map(CourseUnit::getCreditUnits).orElse(3))
                        .sum();
                    int addingCredits = courseUnits.findByIdAndInstitutionId(entity.getCourseUnitId(), inst)
                        .map(CourseUnit::getCreditUnits).orElse(3);
                    if (currentCredits + addingCredits > maxCredits) {
                        throw new IllegalArgumentException("Adding this course exceeds the maximum semester credit limit (" + maxCredits + ")");
                    }
                    var reg = new com.server.TIMS.registration.domain.CourseRegistration(
                        entity.getStudentId(), entity.getCourseUnitId(), entity.getAcademicPeriodId());
                    reg.assignInstitutionId(inst);
                    courseRegistrations.save(reg);
                    }
                }
            } else if ("DROP".equals(entity.getActionType())) {
                existingRegs.stream()
                    .filter(r -> r.getCourseUnitId().equals(entity.getCourseUnitId())
                        && r.getStatus() == com.server.TIMS.registration.domain.RegistrationStatus.REGISTERED)
                    .forEach(r -> {
                        if (registrationService != null) {
                            registrationService.requestDrop(r.getId());
                            registrationService.approveDrop(r.getId());
                        } else {
                            r.requestDrop();
                            r.approveDrop();
                            courseRegistrations.save(r);
                        }
                    });
            }
        }
        if ("APPROVED".equals(status) && financeService != null) {
            financeService.reassessCourseChange(entity.getStudentId(), entity.getAcademicPeriodId(),
                entity.getCourseUnitId(), "ADD".equals(entity.getActionType()), entity.getReason());
        }
        courseAddDrops.save(entity);
        audit.record(actor, "DECIDE_ADD_DROP", "COURSE_ADD_DROP", id.toString(), status);
        return toCourseAddDropResponse(entity, inst);
    }

    // ---- 1.3 Credit Transfer & Exemptions ----
    @Transactional(readOnly = true)
    public List<StudentWorkflowDtos.CreditTransferResponse> listCreditTransfers() {
        UUID inst = TenantContext.requireInstitutionId();
        return creditTransfers.findByInstitutionIdOrderByCreatedAtDesc(inst).stream()
            .filter(r -> isStudentInScope(inst, r.getStudentId()))
            .map(r -> toCreditTransferResponse(r, inst)).toList();
    }

    @Transactional
    public StudentWorkflowDtos.CreditTransferResponse createCreditTransfer(
            StudentWorkflowDtos.CreditTransferCreateRequest req, boolean selfOnly) {
        UUID inst = TenantContext.requireInstitutionId();
        Student student = resolveStudent(inst, req.studentId(), selfOnly);
        courseUnits.findByIdAndInstitutionId(req.targetCourseUnitId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Target course unit not found"));
        CreditTransferRequest entity = new CreditTransferRequest(
            student.getId(), req.previousInstitution().trim(), req.previousProgramme().trim(),
            req.previousCourseCode().trim(), req.previousCourseTitle().trim(),
            req.previousGrade().trim(), req.creditsRequested(), req.targetCourseUnitId());
        entity.assignInstitutionId(inst);
        creditTransfers.save(entity);
        trySubmitApprovalEngine(inst, student.getId(), "CREDIT_TRANSFER", entity.getId(),
            "Credit transfer request for " + student.getStudentNumber());
        audit.record(currentActorId(), "SUBMIT_CREDIT_TRANSFER", "CREDIT_TRANSFER", entity.getId().toString(), req.previousCourseCode());
        return toCreditTransferResponse(entity, inst);
    }

    @Transactional
    public StudentWorkflowDtos.CreditTransferResponse decideCreditTransfer(
            UUID id, StudentWorkflowDtos.CreditTransferDecisionRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        CreditTransferRequest entity = creditTransfers.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Credit transfer request not found"));
        String status = req.status().trim().toUpperCase();
        requireApprovalDecision(inst, "CREDIT_TRANSFER", entity.getId(), status);
        if (!"SUBMITTED".equals(entity.getStatus()) || !List.of("APPROVED", "REJECTED").contains(status)) {
            throw new IllegalArgumentException("Credit transfer requests may only be decided once as approved or rejected");
        }
        String ref = "APPROVED".equals(status) && entity.getExemptionReference() == null
            ? "EXM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase()
            : entity.getExemptionReference();
        UUID actor = currentActorId();
        entity.decide(status, ref, req.decisionNotes(), actor);
        if ("APPROVED".equals(status) && creditExemptions != null) {
            Student student = students.findByIdAndInstitutionId(entity.getStudentId(), inst)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));
            CourseUnit target = courseUnits.findByIdAndInstitutionId(entity.getTargetCourseUnitId(), inst)
                .orElseThrow(() -> new IllegalArgumentException("Target course unit not found"));
            if (creditExemptions.existsByInstitutionIdAndStudentIdAndCourseUnitId(
                inst, student.getId(), target.getId())) {
                throw new IllegalArgumentException("Credits for this course unit have already been transferred");
            }
            int creditsAwarded = Math.min(entity.getCreditsRequested(), target.getCreditUnits());
            if (creditsAwarded < 1) {
                throw new IllegalArgumentException("The selected course unit has no transferable credits");
            }
            UUID curriculumId = null;
            var curriculum = currentPublishedCurriculum(inst, student.getProgrammeId());
            if (curriculum != null && entityManager != null && entityManager.createQuery(
                "SELECT item FROM CurriculumItem item WHERE item.institutionId = :inst "
                    + "AND item.curriculumId = :curriculumId AND item.courseUnitId = :courseId",
                com.server.TIMS.academic.domain.CurriculumItem.class)
                .setParameter("inst", inst).setParameter("curriculumId", curriculum.getId())
                .setParameter("courseId", target.getId()).setMaxResults(1).getResultList().size() > 0) {
                curriculumId = curriculum.getId();
            }
            StudentCreditExemption exemption = new StudentCreditExemption(entity.getId(), student.getId(),
                student.getProgrammeId(), target.getId(), curriculumId, creditsAwarded, ref);
            exemption.assignInstitutionId(inst);
            creditExemptions.save(exemption);
        }
        creditTransfers.save(entity);
        audit.record(actor, "DECIDE_CREDIT_TRANSFER", "CREDIT_TRANSFER", id.toString(), status);
        return toCreditTransferResponse(entity, inst);
    }

    // ---- 1.4 Retake & Supplementary ----
    @Transactional(readOnly = true)
    public List<StudentWorkflowDtos.RetakeResponse> listRetakes() {
        UUID inst = TenantContext.requireInstitutionId();
        return retakes.findByInstitutionIdOrderByCreatedAtDesc(inst).stream()
            .map(r -> toRetakeResponse(r, inst)).toList();
    }

    @Transactional
    public StudentWorkflowDtos.RetakeResponse createRetake(
            StudentWorkflowDtos.RetakeCreateRequest req, boolean selfOnly) {
        UUID inst = TenantContext.requireInstitutionId();
        Student student = resolveStudent(inst, req.studentId(), selfOnly);
        periods.findByIdAndInstitutionId(req.academicPeriodId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        courseUnits.findByIdAndInstitutionId(req.courseUnitId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Course unit not found"));
        java.math.BigDecimal fee = req.feeAmount() != null ? req.feeAmount() : currentRule(inst).getRetakeFeeAmount();
        RetakeRegistration entity = new RetakeRegistration(
            student.getId(), req.academicPeriodId(), req.courseUnitId(),
            req.examType().trim().toUpperCase(), req.attemptNumber(), fee, req.notes());
        entity.assignInstitutionId(inst);
        retakes.save(entity);
        if (fee != null && fee.compareTo(java.math.BigDecimal.ZERO) > 0 && invoices != null && invoiceLines != null) {
            String currency = invoices.findAllByInstitutionIdAndStudentIdOrderByDueOnAsc(inst, student.getId()).stream()
                .map(com.server.TIMS.finance.domain.Invoice::getCurrency)
                .filter(c -> c != null && !c.isBlank())
                .findFirst()
                .orElse("UGX");
            String invNo = "INV-RTK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            var inv = new com.server.TIMS.finance.domain.Invoice(
                invNo, student.getId(), req.academicPeriodId(), currency, fee, java.time.LocalDate.now().plusDays(14));
            inv.assignInstitutionId(inst);
            inv.post();
            invoices.save(inv);
            var line = new com.server.TIMS.finance.domain.InvoiceLine(
                inv.getId(), entity.getExamType() + " examination fee (" + courseLabel(inst, req.courseUnitId()) + ")",
                java.math.BigDecimal.ONE, fee, fee);
            line.assignInstitutionId(inst);
            invoiceLines.save(line);
        }
        audit.record(currentActorId(), "REGISTER_RETAKE", "RETAKE_REGISTRATION", entity.getId().toString(), entity.getExamType());
        return toRetakeResponse(entity, inst);
    }

    // ---- 1.5 Special Examinations ----
    @Transactional(readOnly = true)
    public List<StudentWorkflowDtos.SpecialExamResponse> listSpecialExams() {
        UUID inst = TenantContext.requireInstitutionId();
        return specialExams.findByInstitutionIdOrderByCreatedAtDesc(inst).stream()
            .map(r -> toSpecialExamResponse(r, inst)).toList();
    }

    @Transactional
    public StudentWorkflowDtos.SpecialExamResponse createSpecialExam(
            StudentWorkflowDtos.SpecialExamCreateRequest req, boolean selfOnly) {
        UUID inst = TenantContext.requireInstitutionId();
        Student student = resolveStudent(inst, req.studentId(), selfOnly);
        periods.findByIdAndInstitutionId(req.academicPeriodId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        courseUnits.findByIdAndInstitutionId(req.courseUnitId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Course unit not found"));
        SpecialExaminationRequest entity = new SpecialExaminationRequest(
            student.getId(), req.academicPeriodId(), req.courseUnitId(),
            req.reason().trim(), req.supportingReference());
        entity.assignInstitutionId(inst);
        specialExams.save(entity);
        trySubmitApprovalEngine(inst, student.getId(), "SPECIAL_EXAM", entity.getId(),
            "Special examination request for " + student.getStudentNumber());
        audit.record(currentActorId(), "SUBMIT_SPECIAL_EXAM", "SPECIAL_EXAM", entity.getId().toString(), student.getStudentNumber());
        return toSpecialExamResponse(entity, inst);
    }

    @Transactional
    public StudentWorkflowDtos.SpecialExamResponse decideSpecialExam(
            UUID id, StudentWorkflowDtos.SpecialExamDecisionRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        SpecialExaminationRequest entity = specialExams.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Special exam request not found"));
        UUID actor = currentActorId();
        String status = req.status().trim().toUpperCase();
        requireApprovalDecision(inst, "SPECIAL_EXAM", entity.getId(), status);
        entity.decide(status, req.scheduledDate(), req.venue(), req.decisionNotes(), actor);
        specialExams.save(entity);
        audit.record(actor, "DECIDE_SPECIAL_EXAM", "SPECIAL_EXAM", id.toString(), status);
        return toSpecialExamResponse(entity, inst);
    }

    // ---- 1.6 Results Appeals ----
    @Transactional(readOnly = true)
    public List<StudentWorkflowDtos.ResultsAppealResponse> listResultsAppeals() {
        UUID inst = TenantContext.requireInstitutionId();
        return resultsAppeals.findByInstitutionIdOrderByCreatedAtDesc(inst).stream()
            .map(r -> toResultsAppealResponse(r, inst)).toList();
    }

    @Transactional
    public StudentWorkflowDtos.ResultsAppealResponse createResultsAppeal(
            StudentWorkflowDtos.ResultsAppealCreateRequest req, boolean selfOnly) {
        UUID inst = TenantContext.requireInstitutionId();
        Student student = resolveStudent(inst, req.studentId(), selfOnly);
        periods.findByIdAndInstitutionId(req.academicPeriodId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        courseUnits.findByIdAndInstitutionId(req.courseUnitId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Course unit not found"));
        String ref = "APL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        ResultsAppeal entity = new ResultsAppeal(
            ref, student.getId(), req.academicPeriodId(), req.courseUnitId(),
            req.originalGrade().trim(), req.reason().trim());
        entity.assignInstitutionId(inst);
        resultsAppeals.save(entity);
        trySubmitApprovalEngine(inst, student.getId(), "RESULTS_APPEAL", entity.getId(),
            "Results appeal for " + student.getStudentNumber());
        audit.record(currentActorId(), "SUBMIT_RESULTS_APPEAL", "RESULTS_APPEAL", entity.getId().toString(), ref);
        return toResultsAppealResponse(entity, inst);
    }

    @Transactional
    public StudentWorkflowDtos.ResultsAppealResponse decideResultsAppeal(
            UUID id, StudentWorkflowDtos.ResultsAppealDecisionRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        ResultsAppeal entity = resultsAppeals.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Results appeal not found"));
        UUID actor = currentActorId();
        String status = req.status().trim().toUpperCase();
        requireApprovalDecision(inst, "RESULTS_APPEAL", entity.getId(), status);
        entity.decide(status, req.amendedGrade(), req.decisionNotes(), actor);
        if ("ACCEPTED".equals(status) && req.amendedGrade() != null && !req.amendedGrade().isBlank() && entityManager != null) {
            List<com.server.TIMS.examinations.domain.CourseResult> matches = entityManager.createQuery(
                "SELECT r FROM CourseResult r JOIN CourseOffering o ON o.id = r.offeringId "
                    + "WHERE r.institutionId = :inst AND r.studentId = :sid "
                    + "AND o.academicPeriodId = :pid AND o.courseUnitId = :cid",
                com.server.TIMS.examinations.domain.CourseResult.class)
                .setParameter("inst", inst)
                .setParameter("sid", entity.getStudentId())
                .setParameter("pid", entity.getAcademicPeriodId())
                .setParameter("cid", entity.getCourseUnitId())
                .getResultList();
            for (var r : matches) {
                if (r.getStatus() == com.server.TIMS.examinations.domain.ResultStatus.PUBLISHED) {
                    String nextGrade = req.amendedGrade().trim();
                    java.math.BigDecimal nextPoints = r.getGradePoints();
                    boolean nextPass = r.isPassStatus();
                    if (gradeBands != null) {
                        var matchedBand = gradeBands.findAllByInstitutionIdAndGradingScaleId(inst, r.getGradingScaleId()).stream()
                            .filter(b -> b.getGrade().equalsIgnoreCase(nextGrade))
                            .findFirst()
                            .orElse(null);
                        if (matchedBand != null) {
                            nextPoints = matchedBand.getGradePoints();
                            nextPass = matchedBand.isPassGrade();
                        }
                    }
                    r.applyCorrection(r.getTotalScore(), nextGrade, nextPoints, nextPass);
                }
            }
        }
        resultsAppeals.save(entity);
        audit.record(actor, "DECIDE_RESULTS_APPEAL", "RESULTS_APPEAL", id.toString(), status);
        return toResultsAppealResponse(entity, inst);
    }

    // ---- 2.4 Deferment & Return to Study ----
    @Transactional(readOnly = true)
    public List<StudentWorkflowDtos.DefermentResponse> listDeferments() {
        UUID inst = TenantContext.requireInstitutionId();
        return deferments.findByInstitutionIdOrderByCreatedAtDesc(inst).stream()
            .map(r -> toDefermentResponse(r, inst)).toList();
    }

    @Transactional
    public StudentWorkflowDtos.DefermentResponse createDeferment(
            StudentWorkflowDtos.DefermentCreateRequest req, boolean selfOnly) {
        UUID inst = TenantContext.requireInstitutionId();
        Student student = resolveStudent(inst, req.studentId(), selfOnly);
        periods.findByIdAndInstitutionId(req.academicPeriodId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        String requestType = req.requestType().trim().toUpperCase();
        if (selfOnly && "DEFERMENT".equals(requestType)) {
            int maxSem = currentRule(inst).getDefermentMaxSemesters();
            long approvedDeferments = deferments.findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(inst, student.getId())
                .stream().filter(d -> "DEFERMENT".equals(d.getRequestType()) && "APPROVED".equals(d.getStatus())).count();
            if (approvedDeferments >= maxSem) {
                throw new IllegalArgumentException("Maximum allowed deferments (" + maxSem + ") reached under institutional policy");
            }
        }
        StudentDefermentRequest entity = new StudentDefermentRequest(
            student.getId(), requestType,
            req.academicPeriodId(), req.expectedReturnPeriod(), req.reason().trim());
        entity.assignInstitutionId(inst);
        deferments.save(entity);
        trySubmitApprovalEngine(inst, student.getId(), "STUDENT_DEFERMENT", entity.getId(),
            "Student " + requestType.toLowerCase() + " request for " + student.getStudentNumber());
        audit.record(currentActorId(), "SUBMIT_DEFERMENT", "DEFERMENT_REQUEST", entity.getId().toString(), entity.getRequestType());
        return toDefermentResponse(entity, inst);
    }

    @Transactional
    public StudentWorkflowDtos.DefermentResponse decideDeferment(
            UUID id, StudentWorkflowDtos.DefermentDecisionRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        StudentDefermentRequest entity = deferments.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Deferment request not found"));
        UUID actor = currentActorId();
        String status = req.status().trim().toUpperCase();
        requireApprovalDecision(inst, "STUDENT_DEFERMENT", entity.getId(), status);
        entity.decide(status, req.decisionNotes(), actor);
        if ("APPROVED".equals(status)) {
            Student student = students.findByIdAndInstitutionId(entity.getStudentId(), inst)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));
            StudentStatus previousStatus = student.getStatus();
            if ("DEFERMENT".equals(entity.getRequestType())) {
                if (courseRegistrations != null) {
                    for (AcademicPeriod p : periods.findAllByInstitutionIdAndActiveTrue(inst)) {
                        boolean hasActive = courseRegistrations.findByInstitutionIdAndStudentIdAndAcademicPeriodId(
                                inst, student.getId(), p.getId()).stream()
                            .anyMatch(r -> r.getStatus() != com.server.TIMS.registration.domain.RegistrationStatus.DROPPED);
                        if (hasActive) {
                            throw new IllegalArgumentException("Drop active course registrations before approving deferment");
                        }
                    }
                }
                student.changeStatus(StudentStatus.ON_HOLD);
            } else if ("RETURN_TO_STUDY".equals(entity.getRequestType())) {
                student.changeStatus(StudentStatus.ACTIVE);
            }
            students.save(student);
            if (studentStatusHistory != null && previousStatus != student.getStatus() && actor != null) {
                var hist = new com.server.TIMS.student.domain.StudentStatusHistory(
                    student.getId(), previousStatus, student.getStatus(),
                    entity.getRequestType() + ": " + entity.getReason(), null, actor);
                hist.assignInstitutionId(inst);
                studentStatusHistory.save(hist);
            }
        }
        deferments.save(entity);
        audit.record(actor, "DECIDE_DEFERMENT", "DEFERMENT_REQUEST", id.toString(), status);
        return toDefermentResponse(entity, inst);
    }

    // ---- 2.2 Disciplinary Cases ----
    @Transactional(readOnly = true)
    public List<StudentWorkflowDtos.DisciplinaryResponse> listDisciplinaryCases() {
        UUID inst = TenantContext.requireInstitutionId();
        return disciplinaryCases.findByInstitutionIdOrderByCreatedAtDesc(inst).stream()
            .map(r -> toDisciplinaryResponse(r, inst)).toList();
    }

    @Transactional
    public StudentWorkflowDtos.DisciplinaryResponse createDisciplinaryCase(
            StudentWorkflowDtos.DisciplinaryCreateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        students.findByIdAndInstitutionId(req.studentId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        String ref = "DSC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        UUID actor = currentActorId();
        StudentDisciplinaryCase entity = new StudentDisciplinaryCase(
            ref, req.studentId(), req.category().trim(), req.incidentDate(),
            req.summary().trim(), req.hearingDate(), actor);
        entity.assignInstitutionId(inst);
        disciplinaryCases.save(entity);
        audit.record(actor, "CREATE_DISCIPLINARY_CASE", "DISCIPLINARY_CASE", entity.getId().toString(), ref);
        return toDisciplinaryResponse(entity, inst);
    }

    @Transactional
    public StudentWorkflowDtos.DisciplinaryResponse updateDisciplinaryCase(
            UUID id, StudentWorkflowDtos.DisciplinaryUpdateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        StudentDisciplinaryCase entity = disciplinaryCases.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Disciplinary case not found"));
        entity.updateOutcome(req.status().trim().toUpperCase(), req.hearingDate(), req.outcome());
        disciplinaryCases.save(entity);
        audit.record(currentActorId(), "UPDATE_DISCIPLINARY_CASE", "DISCIPLINARY_CASE", id.toString(), entity.getStatus());
        return toDisciplinaryResponse(entity, inst);
    }

    // ---- 2.3 Student Complaints ----
    @Transactional(readOnly = true)
    public List<StudentWorkflowDtos.ComplaintResponse> listComplaints() {
        UUID inst = TenantContext.requireInstitutionId();
        return complaints.findByInstitutionIdOrderByCreatedAtDesc(inst).stream()
            .map(r -> toComplaintResponse(r, inst)).toList();
    }

    @Transactional
    public StudentWorkflowDtos.ComplaintResponse createComplaint(
            StudentWorkflowDtos.ComplaintCreateRequest req, boolean selfOnly) {
        UUID inst = TenantContext.requireInstitutionId();
        Student student = resolveStudent(inst, req.studentId(), selfOnly);
        String ref = "CMP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        StudentComplaint entity = new StudentComplaint(
            ref, student.getId(), req.category().trim(), req.subject().trim(), req.description().trim());
        entity.assignInstitutionId(inst);
        complaints.save(entity);
        audit.record(currentActorId(), "SUBMIT_COMPLAINT", "STUDENT_COMPLAINT", entity.getId().toString(), ref);
        return toComplaintResponse(entity, inst);
    }

    @Transactional
    public StudentWorkflowDtos.ComplaintResponse resolveComplaint(
            UUID id, StudentWorkflowDtos.ComplaintResolveRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        StudentComplaint entity = complaints.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Complaint not found"));
        entity.resolve(req.status().trim().toUpperCase(), req.assignedUnit(), req.resolutionNotes());
        complaints.save(entity);
        audit.record(currentActorId(), "RESOLVE_COMPLAINT", "STUDENT_COMPLAINT", id.toString(), entity.getStatus());
        return toComplaintResponse(entity, inst);
    }

    // ---- 5.1 Examination Papers & Moderation ----
    @Transactional(readOnly = true)
    public List<StudentWorkflowDtos.ExamPaperResponse> listExamPapers() {
        UUID inst = TenantContext.requireInstitutionId();
        return examPapers.findByInstitutionIdOrderByCreatedAtDesc(inst).stream()
            .map(r -> toExamPaperResponse(r, inst)).toList();
    }

    @Transactional
    public StudentWorkflowDtos.ExamPaperResponse createExamPaper(StudentWorkflowDtos.ExamPaperCreateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        periods.findByIdAndInstitutionId(req.academicPeriodId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        courseUnits.findByIdAndInstitutionId(req.courseUnitId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Course unit not found"));
        UUID actor = currentActorId();
        ExaminationPaper entity = new ExaminationPaper(
            req.academicPeriodId(), req.courseUnitId(), req.title().trim(),
            req.versionNumber(), req.moderationNotes(), actor);
        entity.assignInstitutionId(inst);
        examPapers.save(entity);
        audit.record(actor, "SUBMIT_EXAM_PAPER", "EXAM_PAPER", entity.getId().toString(), entity.getTitle());
        return toExamPaperResponse(entity, inst);
    }

    @Transactional
    public StudentWorkflowDtos.ExamPaperResponse moderateExamPaper(
            UUID id, StudentWorkflowDtos.ExamPaperModerateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        ExaminationPaper entity = examPapers.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Examination paper not found"));
        UUID actor = currentActorId();
        entity.moderate(req.status().trim().toUpperCase(), req.moderationNotes(), actor);
        examPapers.save(entity);
        audit.record(actor, "MODERATE_EXAM_PAPER", "EXAM_PAPER", id.toString(), entity.getStatus());
        return toExamPaperResponse(entity, inst);
    }

    // ---- 5.2 Examination Timetables ----
    @Transactional(readOnly = true)
    public List<StudentWorkflowDtos.ExamTimetableResponse> listExamTimetables() {
        UUID inst = TenantContext.requireInstitutionId();
        return examTimetables.findByInstitutionIdOrderByExamDateAsc(inst).stream()
            .map(r -> toExamTimetableResponse(r, inst)).toList();
    }

    @Transactional
    public StudentWorkflowDtos.ExamTimetableResponse createExamTimetable(
            StudentWorkflowDtos.ExamTimetableCreateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        periods.findByIdAndInstitutionId(req.academicPeriodId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        courseUnits.findByIdAndInstitutionId(req.courseUnitId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Course unit not found"));
        ExaminationTimetable entity = new ExaminationTimetable(
            req.academicPeriodId(), req.courseUnitId(), req.examDate(),
            req.startTime().trim(), req.endTime().trim(), req.venue().trim(), req.invigilatorName());
        entity.assignInstitutionId(inst);
        examTimetables.save(entity);
        audit.record(currentActorId(), "SCHEDULE_EXAM_TIMETABLE", "EXAM_TIMETABLE", entity.getId().toString(), req.venue());
        return toExamTimetableResponse(entity, inst);
    }

    // ---- Student Self-Service Summary ----
    @Transactional(readOnly = true)
    public StudentWorkflowDtos.MyStudentWorkflowsSummary mySummary() {
        UUID inst = TenantContext.requireInstitutionId();
        Student s = requireCurrentStudent(inst);
        return new StudentWorkflowDtos.MyStudentWorkflowsSummary(
            programmeChanges.findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(inst, s.getId()).stream().map(r -> toProgrammeChangeResponse(r, inst)).toList(),
            courseAddDrops.findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(inst, s.getId()).stream().map(r -> toCourseAddDropResponse(r, inst)).toList(),
            creditTransfers.findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(inst, s.getId()).stream().map(r -> toCreditTransferResponse(r, inst)).toList(),
            retakes.findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(inst, s.getId()).stream().map(r -> toRetakeResponse(r, inst)).toList(),
            specialExams.findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(inst, s.getId()).stream().map(r -> toSpecialExamResponse(r, inst)).toList(),
            resultsAppeals.findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(inst, s.getId()).stream().map(r -> toResultsAppealResponse(r, inst)).toList(),
            deferments.findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(inst, s.getId()).stream().map(r -> toDefermentResponse(r, inst)).toList(),
            complaints.findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(inst, s.getId()).stream().map(r -> toComplaintResponse(r, inst)).toList(),
            probationRecords == null ? List.of() : probationRecords.findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(inst, s.getId()).stream().map(r -> toProbationResponse(r, inst)).toList(),
            profileChangeRequests == null ? List.of() : profileChangeRequests.findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(inst, s.getId()).stream().map(r -> toProfileChangeResponse(r, inst)).toList()
        );
    }

    // ---- 1.7 Academic Probation & Discontinuation ----
    @Transactional(readOnly = true)
    public List<StudentWorkflowDtos.ProbationResponse> listProbationRecords() {
        UUID inst = TenantContext.requireInstitutionId();
        if (probationRecords == null) return List.of();
        return probationRecords.findByInstitutionIdOrderByCreatedAtDesc(inst).stream()
            .filter(r -> isStudentInScope(inst, r.getStudentId()))
            .map(r -> toProbationResponse(r, inst)).toList();
    }

    @Transactional
    public StudentWorkflowDtos.ProbationResponse createProbationRecord(
            StudentWorkflowDtos.ProbationCreateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        Student student = students.findByIdAndInstitutionId(req.studentId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        periods.findByIdAndInstitutionId(req.academicPeriodId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        AcademicProbationRecord entity = new AcademicProbationRecord(
            student.getId(), req.academicPeriodId(), req.gpa(),
            req.standing().trim().toUpperCase(), req.improvementPlan(), req.notes());
        entity.assignInstitutionId(inst);
        probationRecords.save(entity);
        audit.record(currentActorId(), "RECORD_PROBATION", "ACADEMIC_PROBATION", entity.getId().toString(), entity.getStanding());
        return toProbationResponse(entity, inst);
    }

    @Transactional
    public StudentWorkflowDtos.ProbationResponse updateProbationRecord(
            UUID id, StudentWorkflowDtos.ProbationUpdateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        AcademicProbationRecord entity = probationRecords.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Probation record not found"));
        entity.updateStanding(
            req.standing() == null ? null : req.standing().trim().toUpperCase(),
            req.status() == null ? null : req.status().trim().toUpperCase(),
            req.improvementPlan(), req.notes());
        if ("DISCONTINUED".equals(entity.getStatus())) {
            students.findByIdAndInstitutionId(entity.getStudentId(), inst).ifPresent(s -> {
                s.changeStatus(StudentStatus.WITHDRAWN);
                students.save(s);
            });
        }
        probationRecords.save(entity);
        audit.record(currentActorId(), "UPDATE_PROBATION", "ACADEMIC_PROBATION", id.toString(), entity.getStatus());
        return toProbationResponse(entity, inst);
    }

    // ---- 2.1 Student Profile Update Requests ----
    @Transactional(readOnly = true)
    public List<StudentWorkflowDtos.ProfileChangeResponse> listProfileChanges() {
        UUID inst = TenantContext.requireInstitutionId();
        if (profileChangeRequests == null) return List.of();
        return profileChangeRequests.findByInstitutionIdOrderByCreatedAtDesc(inst).stream()
            .map(r -> toProfileChangeResponse(r, inst)).toList();
    }

    @Transactional
    public StudentWorkflowDtos.ProfileChangeResponse createProfileChange(
            StudentWorkflowDtos.ProfileChangeCreateRequest req, boolean selfOnly) {
        UUID inst = TenantContext.requireInstitutionId();
        if (selfOnly && !currentRule(inst).isAllowSelfProfileUpdate()) {
            throw new IllegalArgumentException("Self-service profile update requests are currently disabled by institutional policy");
        }
        String fieldName = req.fieldName().trim().toUpperCase();
        if (selfOnly && "EMAIL".equals(fieldName)) {
            throw new IllegalArgumentException("Institutional email changes must be processed directly by Identity Administration");
        }
        Student student = resolveStudent(inst, req.studentId(), selfOnly);
        StudentProfileChangeRequest entity = new StudentProfileChangeRequest(
            student.getId(), fieldName,
            req.currentValue(), req.requestedValue().trim(), req.reason().trim(), req.supportingReference());
        entity.assignInstitutionId(inst);
        profileChangeRequests.save(entity);
        trySubmitApprovalEngine(inst, student.getId(), "PROFILE_CHANGE", entity.getId(),
            "Profile change request for " + student.getStudentNumber());
        audit.record(currentActorId(), "SUBMIT_PROFILE_CHANGE", "PROFILE_CHANGE_REQUEST",
            entity.getId().toString(), entity.getFieldName());
        return toProfileChangeResponse(entity, inst);
    }

    @Transactional
    public StudentWorkflowDtos.ProfileChangeResponse decideProfileChange(
            UUID id, StudentWorkflowDtos.ProfileChangeDecisionRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        StudentProfileChangeRequest entity = profileChangeRequests.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Profile change request not found"));
        UUID actor = currentActorId();
        String status = req.status().trim().toUpperCase();
        requireApprovalDecision(inst, "PROFILE_CHANGE", entity.getId(), status);
        entity.decide(status, req.decisionNotes(), actor);
        if ("APPROVED".equals(status)) {
            students.findByIdAndInstitutionId(entity.getStudentId(), inst).ifPresent(s -> {
                s.applyProfileChange(entity.getFieldName(), entity.getRequestedValue());
                students.save(s);
            });
        }
        profileChangeRequests.save(entity);
        audit.record(actor, "DECIDE_PROFILE_CHANGE", "PROFILE_CHANGE_REQUEST", id.toString(), status);
        return toProfileChangeResponse(entity, inst);
    }

    private StudentWorkflowDtos.ProbationResponse toProbationResponse(AcademicProbationRecord r, UUID inst) {
        return new StudentWorkflowDtos.ProbationResponse(
            r.getId(), r.getStudentId(), studentLabel(inst, r.getStudentId()),
            r.getAcademicPeriodId(), periodLabel(inst, r.getAcademicPeriodId()),
            r.getGpa(), r.getStanding(), r.getImprovementPlan(), r.getStatus(), r.getNotes(), r.getCreatedAt());
    }

    private StudentWorkflowDtos.ProfileChangeResponse toProfileChangeResponse(StudentProfileChangeRequest r, UUID inst) {
        return new StudentWorkflowDtos.ProfileChangeResponse(
            r.getId(), r.getStudentId(), studentLabel(inst, r.getStudentId()),
            r.getFieldName(), r.getCurrentValue(), r.getRequestedValue(),
            r.getReason(), r.getSupportingReference(), r.getStatus(), r.getDecisionNotes(), r.getCreatedAt());
    }

    // ---- Automated End-of-Semester Probation Evaluation ----
    @Transactional
    public StudentWorkflowDtos.ProbationEvaluationSummary evaluatePeriodProbation(UUID academicPeriodId) {
        UUID inst = TenantContext.requireInstitutionId();
        periods.findByIdAndInstitutionId(academicPeriodId, inst)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        var rule = currentRule(inst);
        java.math.BigDecimal minGpa = rule.getMinProbationGpa();
        int maxConsecutive = rule.getMaxConsecutiveProbations();

        List<Student> activeStudents = students.findAllByInstitutionId(inst).stream()
            .filter(s -> s.getStatus() == StudentStatus.ACTIVE)
            .toList();
        int evaluated = 0;
        int flagged = 0;
        int discontinued = 0;

        for (Student s : activeStudents) {
            if (entityManager == null) continue;
            List<com.server.TIMS.examinations.domain.CourseResult> periodResults = entityManager.createQuery(
                "SELECT r FROM CourseResult r JOIN CourseOffering o ON o.id = r.offeringId "
                    + "WHERE r.institutionId = :inst AND r.studentId = :sid "
                    + "AND o.academicPeriodId = :pid AND r.status = :pub",
                com.server.TIMS.examinations.domain.CourseResult.class)
                .setParameter("inst", inst)
                .setParameter("sid", s.getId())
                .setParameter("pid", academicPeriodId)
                .setParameter("pub", com.server.TIMS.examinations.domain.ResultStatus.PUBLISHED)
                .getResultList();
            if (periodResults.isEmpty()) continue;
            evaluated++;

            java.math.BigDecimal sumPoints = periodResults.stream()
                .map(com.server.TIMS.examinations.domain.CourseResult::getGradePoints)
                .filter(java.util.Objects::nonNull)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
            java.math.BigDecimal gpa = sumPoints.divide(
                new java.math.BigDecimal(periodResults.size()), 2, java.math.RoundingMode.HALF_UP);

            if (gpa.compareTo(minGpa) < 0 && probationRecords != null) {
                if (probationRecords.existsByInstitutionIdAndStudentIdAndAcademicPeriodId(inst, s.getId(), academicPeriodId)) {
                    continue;
                }
                long priorProbations = probationRecords.findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(inst, s.getId())
                    .stream().filter(p -> "ACTIVE".equals(p.getStatus())).count();
                String standing = priorProbations + 1 >= maxConsecutive
                    ? "DISCONTINUATION_RECOMMENDED" : "PROBATION";
                AcademicProbationRecord rec = new AcademicProbationRecord(
                    s.getId(), academicPeriodId, gpa, standing,
                    "Automated evaluation: GPA " + gpa + " below minimum " + minGpa, null);
                rec.assignInstitutionId(inst);
                probationRecords.save(rec);
                flagged++;
                if ("DISCONTINUATION_RECOMMENDED".equals(standing)) discontinued++;
            }
        }
        audit.record(currentActorId(), "EVALUATE_PROBATION", "ACADEMIC_PERIOD", academicPeriodId.toString(),
            "Evaluated " + evaluated + " students, flagged " + flagged);
        return new StudentWorkflowDtos.ProbationEvaluationSummary(academicPeriodId, evaluated, flagged, discontinued);
    }

    // ---- Degree Audit / Curriculum Progress ----
    @Transactional(readOnly = true)
    public StudentWorkflowDtos.DegreeAuditResponse degreeAudit(UUID studentId, boolean selfOnly) {
        UUID inst = TenantContext.requireInstitutionId();
        Student s = resolveStudent(inst, studentId, selfOnly);
        Programme prog = programmes.findByIdAndInstitutionId(s.getProgrammeId(), inst).orElse(null);
        var currentCurriculum = currentPublishedCurriculum(inst, s.getProgrammeId());
        UUID curriculumId = currentCurriculum == null ? null : currentCurriculum.getId();
        int requiredCredits = prog != null && prog.getTotalCredits() > 0 ? prog.getTotalCredits() : 0;
        String progLabel = prog != null ? prog.getCode() + " · " + prog.getName() : s.getProgrammeId().toString();

        List<StudentWorkflowDtos.DegreeAuditCourse> auditCourses = new java.util.ArrayList<>();
        int earnedCredits = 0;
        java.math.BigDecimal sumPoints = java.math.BigDecimal.ZERO;
        int gradedCount = 0;

        if (entityManager != null) {
            List<Object[]> rows = entityManager.createQuery(
                "SELECT c.code, c.title, c.creditUnits, r.grade, r.gradePoints, r.passStatus "
                    + "FROM CourseResult r "
                    + "JOIN CourseOffering o ON o.id = r.offeringId "
                    + "JOIN CourseUnit c ON c.id = o.courseUnitId "
                    + "WHERE r.institutionId = :inst AND r.studentId = :sid AND r.status = :pub",
                Object[].class)
                .setParameter("inst", inst)
                .setParameter("sid", s.getId())
                .setParameter("pub", com.server.TIMS.examinations.domain.ResultStatus.PUBLISHED)
                .getResultList();
            for (Object[] row : rows) {
                String code = (String) row[0];
                String title = (String) row[1];
                int credits = row[2] != null ? ((Number) row[2]).intValue() : 3;
                String grade = (String) row[3];
                java.math.BigDecimal pts = (java.math.BigDecimal) row[4];
                boolean passed = Boolean.TRUE.equals(row[5]);
                auditCourses.add(new StudentWorkflowDtos.DegreeAuditCourse(code, title, credits, grade, pts, passed));
                if (passed) earnedCredits += credits;
                if (pts != null) {
                    sumPoints = sumPoints.add(pts);
                    gradedCount++;
                }
            }
        }
        if (creditExemptions != null) {
            for (StudentCreditExemption exemption : creditExemptions.findAllByInstitutionIdAndStudentId(inst, s.getId())) {
                if (!s.getProgrammeId().equals(exemption.getProgrammeId())) continue;
                if (currentCurriculum != null && entityManager != null) {
                    boolean inCurriculum = !entityManager.createQuery(
                        "SELECT item FROM CurriculumItem item WHERE item.institutionId = :inst "
                            + "AND item.curriculumId = :curriculumId AND item.courseUnitId = :courseId",
                        com.server.TIMS.academic.domain.CurriculumItem.class)
                        .setParameter("inst", inst).setParameter("curriculumId", currentCurriculum.getId())
                        .setParameter("courseId", exemption.getCourseUnitId()).setMaxResults(1).getResultList().isEmpty();
                    if (!inCurriculum) continue;
                }
                CourseUnit exemptedUnit = courseUnits.findByIdAndInstitutionId(exemption.getCourseUnitId(), inst).orElse(null);
                if (exemptedUnit == null) continue;
                if (auditCourses.stream().anyMatch(course -> course.passed()
                    && course.courseCode().equalsIgnoreCase(exemptedUnit.getCode()))) continue;
                auditCourses.add(new StudentWorkflowDtos.DegreeAuditCourse(exemptedUnit.getCode(),
                    exemptedUnit.getTitle() + " (credit transfer)", exemption.getCreditsAwarded(),
                    "EXEMPT", null, true));
                earnedCredits += exemption.getCreditsAwarded();
            }
        }
        int remaining = Math.max(0, requiredCredits - earnedCredits);
        java.math.BigDecimal cgpa = gradedCount == 0 ? java.math.BigDecimal.ZERO
            : sumPoints.divide(new java.math.BigDecimal(gradedCount), 2, java.math.RoundingMode.HALF_UP);
        boolean requiredCoursesComplete = false;
        if (currentCurriculum != null && entityManager != null && prog != null && requiredCredits > 0) {
            Set<String> passedCourseCodes = auditCourses.stream()
                .filter(StudentWorkflowDtos.DegreeAuditCourse::passed)
                .map(StudentWorkflowDtos.DegreeAuditCourse::courseCode)
                .map(code -> code.toUpperCase(java.util.Locale.ROOT))
                .collect(Collectors.toSet());
            List<com.server.TIMS.academic.domain.CurriculumItem> requiredItems = entityManager.createQuery(
                "SELECT item FROM CurriculumItem item WHERE item.institutionId = :inst "
                    + "AND item.curriculumId = :curriculumId "
                    + "AND item.requirementType = :required",
                com.server.TIMS.academic.domain.CurriculumItem.class)
                .setParameter("inst", inst)
                .setParameter("curriculumId", currentCurriculum.getId())
                .setParameter("required", com.server.TIMS.academic.domain.CurriculumRequirementType.REQUIRED)
                .getResultList();
            requiredCoursesComplete = requiredItems.stream().allMatch(item ->
                courseUnits.findByIdAndInstitutionId(item.getCourseUnitId(), inst)
                    .map(course -> passedCourseCodes.contains(course.getCode().toUpperCase(java.util.Locale.ROOT)))
                    .orElse(false));
        }
        return new StudentWorkflowDtos.DegreeAuditResponse(
            s.getId(), studentLabel(inst, s.getId()), progLabel, curriculumId,
            requiredCredits, earnedCredits, remaining, cgpa,
            requiredCoursesComplete && remaining == 0, auditCourses);
    }

    private com.server.TIMS.academic.domain.CurriculumVersion currentPublishedCurriculum(UUID inst, UUID programmeId) {
        if (entityManager == null) return null;
        return entityManager.createQuery(
            "SELECT curriculum FROM CurriculumVersion curriculum WHERE curriculum.institutionId = :inst "
                + "AND curriculum.programmeId = :programmeId "
                + "AND curriculum.status = :published ORDER BY curriculum.lockedAt DESC",
            com.server.TIMS.academic.domain.CurriculumVersion.class)
            .setParameter("inst", inst).setParameter("programmeId", programmeId)
            .setParameter("published", com.server.TIMS.academic.domain.CurriculumStatus.PUBLISHED)
            .setMaxResults(1).getResultList().stream().findFirst().orElse(null);
    }

    // ---- Mappers ----
    private StudentWorkflowDtos.ProgrammeChangeResponse toProgrammeChangeResponse(ProgrammeChangeRequest r, UUID inst) {
        return new StudentWorkflowDtos.ProgrammeChangeResponse(
            r.getId(), r.getStudentId(), studentLabel(inst, r.getStudentId()),
            r.getFromProgrammeId(), programmeLabel(inst, r.getFromProgrammeId()),
            r.getToProgrammeId(), programmeLabel(inst, r.getToProgrammeId()),
            r.getReason(), r.getAcademicEligibilityNotes(), r.getCreditTransferNotes(),
            r.getStatus(), r.getDecisionNotes(), r.getReviewedAt(), r.getCreatedAt());
    }

    private StudentWorkflowDtos.CourseAddDropResponse toCourseAddDropResponse(CourseAddDropRequest r, UUID inst) {
        return new StudentWorkflowDtos.CourseAddDropResponse(
            r.getId(), r.getStudentId(), studentLabel(inst, r.getStudentId()),
            r.getAcademicPeriodId(), periodLabel(inst, r.getAcademicPeriodId()),
            r.getCourseUnitId(), courseLabel(inst, r.getCourseUnitId()),
            r.getActionType(), r.getReason(), r.isPrerequisiteChecked(), r.isCreditLimitChecked(),
            r.getStatus(), r.getDecisionNotes(), r.getReviewedAt(), r.getCreatedAt());
    }

    private StudentWorkflowDtos.CreditTransferResponse toCreditTransferResponse(CreditTransferRequest r, UUID inst) {
        return new StudentWorkflowDtos.CreditTransferResponse(
            r.getId(), r.getStudentId(), studentLabel(inst, r.getStudentId()),
            r.getPreviousInstitution(), r.getPreviousProgramme(),
            r.getPreviousCourseCode(), r.getPreviousCourseTitle(), r.getPreviousGrade(),
            r.getCreditsRequested(), r.getTargetCourseUnitId(), courseLabel(inst, r.getTargetCourseUnitId()),
            r.getExemptionReference(), r.getStatus(), r.getDecisionNotes(), r.getCreatedAt());
    }

    private StudentWorkflowDtos.RetakeResponse toRetakeResponse(RetakeRegistration r, UUID inst) {
        return new StudentWorkflowDtos.RetakeResponse(
            r.getId(), r.getStudentId(), studentLabel(inst, r.getStudentId()),
            r.getAcademicPeriodId(), periodLabel(inst, r.getAcademicPeriodId()),
            r.getCourseUnitId(), courseLabel(inst, r.getCourseUnitId()),
            r.getExamType(), r.getAttemptNumber(), r.getFeeAmount(),
            r.getStatus(), r.getNotes(), r.getCreatedAt());
    }

    private StudentWorkflowDtos.SpecialExamResponse toSpecialExamResponse(SpecialExaminationRequest r, UUID inst) {
        return new StudentWorkflowDtos.SpecialExamResponse(
            r.getId(), r.getStudentId(), studentLabel(inst, r.getStudentId()),
            r.getAcademicPeriodId(), periodLabel(inst, r.getAcademicPeriodId()),
            r.getCourseUnitId(), courseLabel(inst, r.getCourseUnitId()),
            r.getReason(), r.getSupportingReference(), r.getScheduledDate(), r.getVenue(),
            r.getStatus(), r.getDecisionNotes(), r.getCreatedAt());
    }

    private StudentWorkflowDtos.ResultsAppealResponse toResultsAppealResponse(ResultsAppeal r, UUID inst) {
        return new StudentWorkflowDtos.ResultsAppealResponse(
            r.getId(), r.getAppealReference(), r.getStudentId(), studentLabel(inst, r.getStudentId()),
            r.getAcademicPeriodId(), periodLabel(inst, r.getAcademicPeriodId()),
            r.getCourseUnitId(), courseLabel(inst, r.getCourseUnitId()),
            r.getOriginalGrade(), r.getAmendedGrade(), r.getReason(),
            r.getStatus(), r.getDecisionNotes(), r.getCreatedAt());
    }

    private StudentWorkflowDtos.DefermentResponse toDefermentResponse(StudentDefermentRequest r, UUID inst) {
        return new StudentWorkflowDtos.DefermentResponse(
            r.getId(), r.getStudentId(), studentLabel(inst, r.getStudentId()),
            r.getRequestType(), r.getAcademicPeriodId(), periodLabel(inst, r.getAcademicPeriodId()),
            r.getExpectedReturnPeriod(), r.getReason(), r.getStatus(),
            r.getDecisionNotes(), r.getCreatedAt());
    }

    private StudentWorkflowDtos.DisciplinaryResponse toDisciplinaryResponse(StudentDisciplinaryCase r, UUID inst) {
        return new StudentWorkflowDtos.DisciplinaryResponse(
            r.getId(), r.getCaseReference(), r.getStudentId(), studentLabel(inst, r.getStudentId()),
            r.getCategory(), r.getIncidentDate(), r.getSummary(),
            r.getHearingDate(), r.getOutcome(), r.getStatus(), r.getCreatedAt());
    }

    private StudentWorkflowDtos.ComplaintResponse toComplaintResponse(StudentComplaint r, UUID inst) {
        return new StudentWorkflowDtos.ComplaintResponse(
            r.getId(), r.getTicketReference(), r.getStudentId(), studentLabel(inst, r.getStudentId()),
            r.getCategory(), r.getSubject(), r.getDescription(),
            r.getAssignedUnit(), r.getResolutionNotes(), r.getStatus(),
            r.getResolvedAt(), r.getCreatedAt());
    }

    private StudentWorkflowDtos.ExamPaperResponse toExamPaperResponse(ExaminationPaper r, UUID inst) {
        return new StudentWorkflowDtos.ExamPaperResponse(
            r.getId(), r.getAcademicPeriodId(), periodLabel(inst, r.getAcademicPeriodId()),
            r.getCourseUnitId(), courseLabel(inst, r.getCourseUnitId()),
            r.getTitle(), r.getVersionNumber(), r.getModerationNotes(), r.getStatus(), r.getCreatedAt());
    }

    private StudentWorkflowDtos.ExamTimetableResponse toExamTimetableResponse(ExaminationTimetable r, UUID inst) {
        return new StudentWorkflowDtos.ExamTimetableResponse(
            r.getId(), r.getAcademicPeriodId(), periodLabel(inst, r.getAcademicPeriodId()),
            r.getCourseUnitId(), courseLabel(inst, r.getCourseUnitId()),
            r.getExamDate(), r.getStartTime(), r.getEndTime(), r.getVenue(),
            r.getInvigilatorName(), r.getStatus(), r.getCreatedAt());
    }

    // ---- Check5: Results Remarking (distinct from Results Appeals) ----
    @Transactional(readOnly = true)
    public List<StudentWorkflowDtos.ResultsRemarkResponse> listResultsRemarks() {
        UUID inst = TenantContext.requireInstitutionId();
        if (resultsRemarks == null) return List.of();
        return resultsRemarks.findByInstitutionIdOrderByCreatedAtDesc(inst).stream()
            .filter(r -> isStudentInScope(inst, r.getStudentId()))
            .map(r -> toResultsRemarkResponse(r, inst)).toList();
    }

    @Transactional
    public StudentWorkflowDtos.ResultsRemarkResponse createResultsRemark(
            StudentWorkflowDtos.ResultsRemarkCreateRequest req, boolean selfOnly) {
        UUID inst = TenantContext.requireInstitutionId();
        requireCheck5Repo(resultsRemarks, "Results remark");
        Student student = resolveStudent(inst, req.studentId(), selfOnly);
        periods.findByIdAndInstitutionId(req.academicPeriodId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        courseUnits.findByIdAndInstitutionId(req.courseUnitId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Course unit not found"));
        if (entityManager != null) {
            Long count = entityManager.createQuery(
                "SELECT COUNT(r) FROM CourseResult r WHERE r.id = :id AND r.institutionId = :inst",
                Long.class)
                .setParameter("id", req.originalResultId())
                .setParameter("inst", inst)
                .getSingleResult();
            if (count == null || count == 0) {
                throw new IllegalArgumentException("Original result not found");
            }
        }
        ResultsRemarkRequest entity = new ResultsRemarkRequest(
            student.getId(), req.academicPeriodId(), req.courseUnitId(),
            req.originalResultId(), req.reason().trim(), req.feeAmount());
        entity.assignInstitutionId(inst);
        resultsRemarks.save(entity);
        trySubmitApprovalEngine(inst, student.getId(), "RESULTS_REMARK", entity.getId(),
            "Results remarking request for " + student.getStudentNumber());
        audit.record(currentActorId(), "SUBMIT_RESULTS_REMARK", "RESULTS_REMARK_REQUEST",
            entity.getId().toString(), student.getStudentNumber());
        return toResultsRemarkResponse(entity, inst);
    }

    @Transactional
    public StudentWorkflowDtos.ResultsRemarkResponse decideResultsRemark(
            UUID id, StudentWorkflowDtos.ResultsRemarkDecisionRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        requireCheck5Repo(resultsRemarks, "Results remark");
        ResultsRemarkRequest entity = resultsRemarks.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Results remark request not found"));
        UUID actor = currentActorId();
        String status = req.status().trim().toUpperCase();
        requireApprovalDecision(inst, "RESULTS_REMARK", entity.getId(), status);
        entity.decide(status, req.decisionNote(), actor);
        resultsRemarks.save(entity);
        audit.record(actor, "DECIDE_RESULTS_REMARK", "RESULTS_REMARK_REQUEST", id.toString(), status);
        return toResultsRemarkResponse(entity, inst);
    }

    // ---- Check5: Academic Improvement Plans ----
    @Transactional(readOnly = true)
    public List<StudentWorkflowDtos.ImprovementPlanResponse> listImprovementPlans() {
        UUID inst = TenantContext.requireInstitutionId();
        if (improvementPlans == null) return List.of();
        return improvementPlans.findByInstitutionIdOrderByCreatedAtDesc(inst).stream()
            .filter(r -> isStudentInScope(inst, r.getStudentId()))
            .map(r -> toImprovementPlanResponse(r, inst)).toList();
    }

    @Transactional
    public StudentWorkflowDtos.ImprovementPlanResponse createImprovementPlan(
            StudentWorkflowDtos.ImprovementPlanCreateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        requireCheck5Repo(improvementPlans, "Improvement plan");
        Student student = students.findByIdAndInstitutionId(req.studentId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        periods.findByIdAndInstitutionId(req.academicPeriodId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        if (req.probationRecordId() != null && probationRecords != null) {
            probationRecords.findByIdAndInstitutionId(req.probationRecordId(), inst)
                .orElseThrow(() -> new IllegalArgumentException("Probation record not found"));
        }
        AcademicImprovementPlan entity = new AcademicImprovementPlan(
            student.getId(), req.probationRecordId(), req.academicPeriodId(),
            req.planDetails().trim(), req.targets(), req.mentorId(), req.reviewDate());
        entity.assignInstitutionId(inst);
        improvementPlans.save(entity);
        audit.record(currentActorId(), "CREATE_IMPROVEMENT_PLAN", "ACADEMIC_IMPROVEMENT_PLAN",
            entity.getId().toString(), student.getStudentNumber());
        return toImprovementPlanResponse(entity, inst);
    }

    @Transactional
    public StudentWorkflowDtos.ImprovementPlanResponse updateImprovementPlan(
            UUID id, StudentWorkflowDtos.ImprovementPlanUpdateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        requireCheck5Repo(improvementPlans, "Improvement plan");
        AcademicImprovementPlan entity = improvementPlans.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Improvement plan not found"));
        entity.updatePlan(
            req.status() == null ? null : req.status().trim().toUpperCase(),
            req.planDetails(), req.targets(), req.reviewDate());
        improvementPlans.save(entity);
        audit.record(currentActorId(), "UPDATE_IMPROVEMENT_PLAN", "ACADEMIC_IMPROVEMENT_PLAN", id.toString(), entity.getStatus());
        return toImprovementPlanResponse(entity, inst);
    }

    // ---- Check5: Discontinuation Records ----
    @Transactional(readOnly = true)
    public List<StudentWorkflowDtos.DiscontinuationResponse> listDiscontinuations() {
        UUID inst = TenantContext.requireInstitutionId();
        if (discontinuations == null) return List.of();
        return discontinuations.findByInstitutionIdOrderByCreatedAtDesc(inst).stream()
            .filter(r -> isStudentInScope(inst, r.getStudentId()))
            .map(r -> toDiscontinuationResponse(r, inst)).toList();
    }

    @Transactional
    public StudentWorkflowDtos.DiscontinuationResponse createDiscontinuation(
            StudentWorkflowDtos.DiscontinuationCreateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        requireCheck5Repo(discontinuations, "Discontinuation");
        Student student = students.findByIdAndInstitutionId(req.studentId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        periods.findByIdAndInstitutionId(req.academicPeriodId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        DiscontinuationRecord entity = new DiscontinuationRecord(
            student.getId(), req.academicPeriodId(), req.gpa(), req.reason().trim(), currentActorId());
        entity.assignInstitutionId(inst);
        discontinuations.save(entity);
        audit.record(currentActorId(), "RECOMMEND_DISCONTINUATION", "DISCONTINUATION_RECORD",
            entity.getId().toString(), student.getStudentNumber());
        return toDiscontinuationResponse(entity, inst);
    }

    @Transactional
    public StudentWorkflowDtos.DiscontinuationResponse decideDiscontinuation(
            UUID id, StudentWorkflowDtos.DiscontinuationDecisionRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        requireCheck5Repo(discontinuations, "Discontinuation");
        DiscontinuationRecord entity = discontinuations.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Discontinuation record not found"));
        UUID actor = currentActorId();
        String status = req.status().trim().toUpperCase();
        entity.decide(status, req.appealStatus() == null ? null : req.appealStatus().trim().toUpperCase(), actor);
        if ("APPROVED".equals(status)) {
            students.findByIdAndInstitutionId(entity.getStudentId(), inst).ifPresent(s -> {
                StudentStatus previousStatus = s.getStatus();
                s.changeStatus(StudentStatus.WITHDRAWN);
                students.save(s);
                if (studentStatusHistory != null && previousStatus != s.getStatus() && actor != null) {
                    var hist = new com.server.TIMS.student.domain.StudentStatusHistory(
                        s.getId(), previousStatus, s.getStatus(),
                        "Discontinuation approved: " + entity.getReason(), null, actor);
                    hist.assignInstitutionId(inst);
                    studentStatusHistory.save(hist);
                }
            });
        }
        discontinuations.save(entity);
        audit.record(actor, "DECIDE_DISCONTINUATION", "DISCONTINUATION_RECORD", id.toString(), status);
        return toDiscontinuationResponse(entity, inst);
    }

    // ---- Check5: Supplementary Examinations ----
    @Transactional(readOnly = true)
    public List<StudentWorkflowDtos.SupplementaryExamResponse> listSupplementaryExams() {
        UUID inst = TenantContext.requireInstitutionId();
        if (supplementaryExams == null) return List.of();
        return supplementaryExams.findByInstitutionIdOrderByCreatedAtDesc(inst).stream()
            .filter(r -> isStudentInScope(inst, r.getStudentId()))
            .map(r -> toSupplementaryExamResponse(r, inst)).toList();
    }

    @Transactional
    public StudentWorkflowDtos.SupplementaryExamResponse createSupplementaryExam(
            StudentWorkflowDtos.SupplementaryExamCreateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        requireCheck5Repo(supplementaryExams, "Supplementary examination");
        Student student = students.findByIdAndInstitutionId(req.studentId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        periods.findByIdAndInstitutionId(req.academicPeriodId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        courseUnits.findByIdAndInstitutionId(req.courseUnitId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Course unit not found"));
        SupplementaryExamination entity = new SupplementaryExamination(
            student.getId(), req.academicPeriodId(), req.courseUnitId(),
            req.examinationSessionId(), req.reason() == null ? null : req.reason().trim(), req.scheduledDate());
        entity.assignInstitutionId(inst);
        supplementaryExams.save(entity);
        audit.record(currentActorId(), "SCHEDULE_SUPPLEMENTARY_EXAM", "SUPPLEMENTARY_EXAMINATION",
            entity.getId().toString(), student.getStudentNumber());
        return toSupplementaryExamResponse(entity, inst);
    }

    @Transactional
    public StudentWorkflowDtos.SupplementaryExamResponse updateSupplementaryExam(
            UUID id, StudentWorkflowDtos.SupplementaryExamUpdateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        requireCheck5Repo(supplementaryExams, "Supplementary examination");
        SupplementaryExamination entity = supplementaryExams.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Supplementary examination not found"));
        entity.reschedule(
            req.status() == null ? null : req.status().trim().toUpperCase(),
            req.scheduledDate());
        supplementaryExams.save(entity);
        audit.record(currentActorId(), "UPDATE_SUPPLEMENTARY_EXAM", "SUPPLEMENTARY_EXAMINATION", id.toString(), entity.getStatus());
        return toSupplementaryExamResponse(entity, inst);
    }

    // ---- Check5: Disciplinary Evidence ----
    @Transactional(readOnly = true)
    public List<StudentWorkflowDtos.DisciplinaryEvidenceResponse> listDisciplinaryEvidence(UUID disciplinaryCaseId) {
        UUID inst = TenantContext.requireInstitutionId();
        if (disciplinaryEvidence == null) return List.of();
        return disciplinaryEvidence.findByInstitutionIdAndDisciplinaryCaseIdOrderByCreatedAtDesc(inst, disciplinaryCaseId).stream()
            .map(this::toDisciplinaryEvidenceResponse).toList();
    }

    @Transactional
    public StudentWorkflowDtos.DisciplinaryEvidenceResponse createDisciplinaryEvidence(
            UUID disciplinaryCaseId, StudentWorkflowDtos.DisciplinaryEvidenceCreateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        requireCheck5Repo(disciplinaryEvidence, "Disciplinary evidence");
        disciplinaryCases.findByIdAndInstitutionId(disciplinaryCaseId, inst)
            .orElseThrow(() -> new IllegalArgumentException("Disciplinary case not found"));
        UUID actor = currentActorId();
        DisciplinaryEvidence entity = new DisciplinaryEvidence(
            disciplinaryCaseId, req.evidenceType(), req.description().trim(), req.documentReference(), actor);
        entity.assignInstitutionId(inst);
        disciplinaryEvidence.save(entity);
        audit.record(actor, "ADD_DISCIPLINARY_EVIDENCE", "DISCIPLINARY_EVIDENCE", entity.getId().toString(), disciplinaryCaseId.toString());
        return toDisciplinaryEvidenceResponse(entity);
    }

    // ---- Check5: Disciplinary Hearings ----
    @Transactional(readOnly = true)
    public List<StudentWorkflowDtos.DisciplinaryHearingResponse> listDisciplinaryHearings(UUID disciplinaryCaseId) {
        UUID inst = TenantContext.requireInstitutionId();
        if (disciplinaryHearings == null) return List.of();
        return disciplinaryHearings.findByInstitutionIdAndDisciplinaryCaseIdOrderByScheduledAtDesc(inst, disciplinaryCaseId).stream()
            .map(this::toDisciplinaryHearingResponse).toList();
    }

    @Transactional
    public StudentWorkflowDtos.DisciplinaryHearingResponse createDisciplinaryHearing(
            UUID disciplinaryCaseId, StudentWorkflowDtos.DisciplinaryHearingCreateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        requireCheck5Repo(disciplinaryHearings, "Disciplinary hearing");
        disciplinaryCases.findByIdAndInstitutionId(disciplinaryCaseId, inst)
            .orElseThrow(() -> new IllegalArgumentException("Disciplinary case not found"));
        DisciplinaryHearing entity = new DisciplinaryHearing(
            disciplinaryCaseId, req.scheduledAt(), req.venue(), req.committeeMembers());
        entity.assignInstitutionId(inst);
        disciplinaryHearings.save(entity);
        audit.record(currentActorId(), "SCHEDULE_DISCIPLINARY_HEARING", "DISCIPLINARY_HEARING",
            entity.getId().toString(), disciplinaryCaseId.toString());
        return toDisciplinaryHearingResponse(entity);
    }

    @Transactional
    public StudentWorkflowDtos.DisciplinaryHearingResponse updateDisciplinaryHearing(
            UUID id, StudentWorkflowDtos.DisciplinaryHearingUpdateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        requireCheck5Repo(disciplinaryHearings, "Disciplinary hearing");
        DisciplinaryHearing entity = disciplinaryHearings.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Disciplinary hearing not found"));
        entity.updateHearing(
            req.status() == null ? null : req.status().trim().toUpperCase(),
            req.outcome());
        disciplinaryHearings.save(entity);
        audit.record(currentActorId(), "UPDATE_DISCIPLINARY_HEARING", "DISCIPLINARY_HEARING", id.toString(), entity.getStatus());
        return toDisciplinaryHearingResponse(entity);
    }

    // ---- Check5: Disciplinary Decisions ----
    @Transactional(readOnly = true)
    public List<StudentWorkflowDtos.DisciplinaryDecisionResponse> listDisciplinaryDecisions(UUID disciplinaryCaseId) {
        UUID inst = TenantContext.requireInstitutionId();
        if (disciplinaryDecisions == null) return List.of();
        return disciplinaryDecisions.findByInstitutionIdAndDisciplinaryCaseIdOrderByCreatedAtDesc(inst, disciplinaryCaseId).stream()
            .map(this::toDisciplinaryDecisionResponse).toList();
    }

    @Transactional
    public StudentWorkflowDtos.DisciplinaryDecisionResponse createDisciplinaryDecision(
            UUID disciplinaryCaseId, StudentWorkflowDtos.DisciplinaryDecisionCreateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        requireCheck5Repo(disciplinaryDecisions, "Disciplinary decision");
        disciplinaryCases.findByIdAndInstitutionId(disciplinaryCaseId, inst)
            .orElseThrow(() -> new IllegalArgumentException("Disciplinary case not found"));
        if (req.hearingId() != null && disciplinaryHearings != null) {
            disciplinaryHearings.findByIdAndInstitutionId(req.hearingId(), inst)
                .orElseThrow(() -> new IllegalArgumentException("Disciplinary hearing not found"));
        }
        UUID actor = currentActorId();
        DisciplinaryDecision entity = new DisciplinaryDecision(
            disciplinaryCaseId, req.hearingId(), req.decision().trim(), req.sanction(), actor, req.appealDeadline());
        entity.assignInstitutionId(inst);
        disciplinaryDecisions.save(entity);
        audit.record(actor, "RECORD_DISCIPLINARY_DECISION", "DISCIPLINARY_DECISION",
            entity.getId().toString(), disciplinaryCaseId.toString());
        return toDisciplinaryDecisionResponse(entity);
    }

    // ---- Check5: Complaint Assignments ----
    @Transactional(readOnly = true)
    public List<StudentWorkflowDtos.ComplaintAssignmentResponse> listComplaintAssignments(UUID complaintId) {
        UUID inst = TenantContext.requireInstitutionId();
        if (complaintAssignments == null) return List.of();
        return complaintAssignments.findByInstitutionIdAndComplaintIdOrderByCreatedAtDesc(inst, complaintId).stream()
            .map(this::toComplaintAssignmentResponse).toList();
    }

    @Transactional
    public StudentWorkflowDtos.ComplaintAssignmentResponse createComplaintAssignment(
            UUID complaintId, StudentWorkflowDtos.ComplaintAssignmentCreateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        requireCheck5Repo(complaintAssignments, "Complaint assignment");
        complaints.findByIdAndInstitutionId(complaintId, inst)
            .orElseThrow(() -> new IllegalArgumentException("Complaint not found"));
        ComplaintAssignment entity = new ComplaintAssignment(
            complaintId, req.assignedToUserId(), req.assignedDepartment(),
            req.priority() == null ? null : req.priority().trim().toUpperCase(), req.dueAt());
        entity.assignInstitutionId(inst);
        complaintAssignments.save(entity);
        audit.record(currentActorId(), "ASSIGN_COMPLAINT", "COMPLAINT_ASSIGNMENT",
            entity.getId().toString(), complaintId.toString());
        return toComplaintAssignmentResponse(entity);
    }

    @Transactional
    public StudentWorkflowDtos.ComplaintAssignmentResponse updateComplaintAssignment(
            UUID id, StudentWorkflowDtos.ComplaintAssignmentUpdateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        requireCheck5Repo(complaintAssignments, "Complaint assignment");
        ComplaintAssignment entity = complaintAssignments.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Complaint assignment not found"));
        entity.updateStatus(req.status().trim().toUpperCase());
        complaintAssignments.save(entity);
        audit.record(currentActorId(), "UPDATE_COMPLAINT_ASSIGNMENT", "COMPLAINT_ASSIGNMENT", id.toString(), entity.getStatus());
        return toComplaintAssignmentResponse(entity);
    }

    // ---- Check5: Complaint Resolutions ----
    @Transactional(readOnly = true)
    public List<StudentWorkflowDtos.ComplaintResolutionResponse> listComplaintResolutions(UUID complaintId) {
        UUID inst = TenantContext.requireInstitutionId();
        if (complaintResolutions == null) return List.of();
        return complaintResolutions.findByInstitutionIdAndComplaintIdOrderByCreatedAtDesc(inst, complaintId).stream()
            .map(this::toComplaintResolutionResponse).toList();
    }

    @Transactional
    public StudentWorkflowDtos.ComplaintResolutionResponse createComplaintResolution(
            UUID complaintId, StudentWorkflowDtos.ComplaintResolutionCreateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        requireCheck5Repo(complaintResolutions, "Complaint resolution");
        complaints.findByIdAndInstitutionId(complaintId, inst)
            .orElseThrow(() -> new IllegalArgumentException("Complaint not found"));
        UUID actor = currentActorId();
        ComplaintResolution entity = new ComplaintResolution(
            complaintId, req.resolutionSummary().trim(), actor, req.studentFeedback());
        entity.assignInstitutionId(inst);
        complaintResolutions.save(entity);
        audit.record(actor, "RESOLVE_COMPLAINT_RESOLUTION", "COMPLAINT_RESOLUTION",
            entity.getId().toString(), complaintId.toString());
        return toComplaintResolutionResponse(entity);
    }

    // ---- Check5: Student Return Requests ----
    @Transactional(readOnly = true)
    public List<StudentWorkflowDtos.StudentReturnResponse> listStudentReturns() {
        UUID inst = TenantContext.requireInstitutionId();
        if (studentReturns == null) return List.of();
        return studentReturns.findByInstitutionIdOrderByCreatedAtDesc(inst).stream()
            .filter(r -> isStudentInScope(inst, r.getStudentId()))
            .map(r -> toStudentReturnResponse(r, inst)).toList();
    }

    @Transactional
    public StudentWorkflowDtos.StudentReturnResponse createStudentReturn(
            StudentWorkflowDtos.StudentReturnCreateRequest req, boolean selfOnly) {
        UUID inst = TenantContext.requireInstitutionId();
        requireCheck5Repo(studentReturns, "Student return");
        Student student = resolveStudent(inst, req.studentId(), selfOnly);
        periods.findByIdAndInstitutionId(req.expectedReturnPeriodId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Expected return academic period not found"));
        if (req.defermentRequestId() != null) {
            deferments.findByIdAndInstitutionId(req.defermentRequestId(), inst)
                .orElseThrow(() -> new IllegalArgumentException("Deferment request not found"));
        }
        StudentReturnRequest entity = new StudentReturnRequest(
            student.getId(), req.defermentRequestId(), req.expectedReturnPeriodId(), req.reason().trim());
        entity.assignInstitutionId(inst);
        studentReturns.save(entity);
        trySubmitApprovalEngine(inst, student.getId(), "STUDENT_RETURN", entity.getId(),
            "Student return request for " + student.getStudentNumber());
        audit.record(currentActorId(), "SUBMIT_STUDENT_RETURN", "STUDENT_RETURN_REQUEST",
            entity.getId().toString(), student.getStudentNumber());
        return toStudentReturnResponse(entity, inst);
    }

    @Transactional
    public StudentWorkflowDtos.StudentReturnResponse decideStudentReturn(
            UUID id, StudentWorkflowDtos.StudentReturnDecisionRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        requireCheck5Repo(studentReturns, "Student return");
        StudentReturnRequest entity = studentReturns.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Student return request not found"));
        UUID actor = currentActorId();
        String status = req.status().trim().toUpperCase();
        requireApprovalDecision(inst, "STUDENT_RETURN", entity.getId(), status);
        entity.decide(status, actor);
        if ("APPROVED".equals(status)) {
            students.findByIdAndInstitutionId(entity.getStudentId(), inst).ifPresent(s -> {
                StudentStatus previousStatus = s.getStatus();
                s.changeStatus(StudentStatus.ACTIVE);
                students.save(s);
                if (studentStatusHistory != null && previousStatus != s.getStatus() && actor != null) {
                    var hist = new com.server.TIMS.student.domain.StudentStatusHistory(
                        s.getId(), previousStatus, s.getStatus(),
                        "Student return approved: " + entity.getReason(), null, actor);
                    hist.assignInstitutionId(inst);
                    studentStatusHistory.save(hist);
                }
            });
        }
        studentReturns.save(entity);
        audit.record(actor, "DECIDE_STUDENT_RETURN", "STUDENT_RETURN_REQUEST", id.toString(), status);
        return toStudentReturnResponse(entity, inst);
    }

    // ---- Check5 Mappers ----
    private StudentWorkflowDtos.ResultsRemarkResponse toResultsRemarkResponse(ResultsRemarkRequest r, UUID inst) {
        return new StudentWorkflowDtos.ResultsRemarkResponse(
            r.getId(), r.getStudentId(), studentLabel(inst, r.getStudentId()),
            r.getAcademicPeriodId(), r.getAcademicPeriodId() == null ? null : periodLabel(inst, r.getAcademicPeriodId()),
            r.getCourseUnitId(), r.getCourseUnitId() == null ? null : courseLabel(inst, r.getCourseUnitId()),
            r.getOriginalResultId(), r.getReason(), r.getFeeAmount(),
            r.getStatus(), r.getDecisionNote(), r.getDecidedBy(), r.getDecidedAt(), r.getCreatedAt());
    }

    private StudentWorkflowDtos.ImprovementPlanResponse toImprovementPlanResponse(AcademicImprovementPlan r, UUID inst) {
        return new StudentWorkflowDtos.ImprovementPlanResponse(
            r.getId(), r.getStudentId(), studentLabel(inst, r.getStudentId()),
            r.getProbationRecordId(), r.getAcademicPeriodId(), periodLabel(inst, r.getAcademicPeriodId()),
            r.getPlanDetails(), r.getTargets(), r.getMentorId(), r.getStatus(), r.getReviewDate(), r.getCreatedAt());
    }

    private StudentWorkflowDtos.DiscontinuationResponse toDiscontinuationResponse(DiscontinuationRecord r, UUID inst) {
        return new StudentWorkflowDtos.DiscontinuationResponse(
            r.getId(), r.getStudentId(), studentLabel(inst, r.getStudentId()),
            r.getAcademicPeriodId(), r.getAcademicPeriodId() == null ? null : periodLabel(inst, r.getAcademicPeriodId()),
            r.getGpa(), r.getReason(), r.getRecommendedBy(), r.getStatus(),
            r.getAppealStatus(), r.getDecidedBy(), r.getCreatedAt());
    }

    private StudentWorkflowDtos.SupplementaryExamResponse toSupplementaryExamResponse(SupplementaryExamination r, UUID inst) {
        return new StudentWorkflowDtos.SupplementaryExamResponse(
            r.getId(), r.getStudentId(), studentLabel(inst, r.getStudentId()),
            r.getAcademicPeriodId(), periodLabel(inst, r.getAcademicPeriodId()),
            r.getCourseUnitId(), courseLabel(inst, r.getCourseUnitId()),
            r.getExaminationSessionId(), r.getReason(), r.getStatus(), r.getScheduledDate(), r.getCreatedAt());
    }

    private StudentWorkflowDtos.DisciplinaryEvidenceResponse toDisciplinaryEvidenceResponse(DisciplinaryEvidence r) {
        return new StudentWorkflowDtos.DisciplinaryEvidenceResponse(
            r.getId(), r.getDisciplinaryCaseId(), r.getEvidenceType(), r.getDescription(),
            r.getDocumentReference(), r.getUploadedBy(), r.getCreatedAt());
    }

    private StudentWorkflowDtos.DisciplinaryHearingResponse toDisciplinaryHearingResponse(DisciplinaryHearing r) {
        return new StudentWorkflowDtos.DisciplinaryHearingResponse(
            r.getId(), r.getDisciplinaryCaseId(), r.getScheduledAt(), r.getVenue(),
            r.getCommitteeMembers(), r.getOutcome(), r.getStatus(), r.getCreatedAt());
    }

    private StudentWorkflowDtos.DisciplinaryDecisionResponse toDisciplinaryDecisionResponse(DisciplinaryDecision r) {
        return new StudentWorkflowDtos.DisciplinaryDecisionResponse(
            r.getId(), r.getDisciplinaryCaseId(), r.getHearingId(), r.getDecision(), r.getSanction(),
            r.getDecidedBy(), r.getDecidedAt(), r.getAppealDeadline(), r.getCreatedAt());
    }

    private StudentWorkflowDtos.ComplaintAssignmentResponse toComplaintAssignmentResponse(ComplaintAssignment r) {
        return new StudentWorkflowDtos.ComplaintAssignmentResponse(
            r.getId(), r.getComplaintId(), r.getAssignedToUserId(), r.getAssignedDepartment(),
            r.getPriority(), r.getDueAt(), r.getStatus(), r.getCreatedAt());
    }

    private StudentWorkflowDtos.ComplaintResolutionResponse toComplaintResolutionResponse(ComplaintResolution r) {
        return new StudentWorkflowDtos.ComplaintResolutionResponse(
            r.getId(), r.getComplaintId(), r.getResolutionSummary(), r.getResolvedBy(),
            r.getStudentFeedback(), r.getStatus(), r.getResolvedAt(), r.getCreatedAt());
    }

    private StudentWorkflowDtos.StudentReturnResponse toStudentReturnResponse(StudentReturnRequest r, UUID inst) {
        return new StudentWorkflowDtos.StudentReturnResponse(
            r.getId(), r.getStudentId(), studentLabel(inst, r.getStudentId()),
            r.getDefermentRequestId(), r.getExpectedReturnPeriodId(),
            r.getExpectedReturnPeriodId() == null ? null : periodLabel(inst, r.getExpectedReturnPeriodId()),
            r.getReason(), r.getStatus(), r.getDecidedBy(), r.getCreatedAt());
    }
}
