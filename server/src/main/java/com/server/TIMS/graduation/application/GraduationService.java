package com.server.TIMS.graduation.application;

import com.server.TIMS.academic.domain.Programme;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.finance.domain.LedgerEntry;
import com.server.TIMS.finance.domain.LedgerEntryType;
import com.server.TIMS.finance.repository.LedgerEntryRepository;
import com.server.TIMS.graduation.api.GraduationDtos;
import com.server.TIMS.graduation.domain.AlumniEngagement;
import com.server.TIMS.graduation.domain.AlumniEngagementType;
import com.server.TIMS.graduation.domain.AlumniProfile;
import com.server.TIMS.graduation.domain.GraduationCandidate;
import com.server.TIMS.graduation.domain.GraduationCeremony;
import com.server.TIMS.graduation.domain.GraduationCeremonyStatus;
import com.server.TIMS.graduation.domain.GraduationClearanceStatus;
import com.server.TIMS.graduation.domain.GraduationDepartmentClearance;
import com.server.TIMS.graduation.repository.AlumniEngagementRepository;
import com.server.TIMS.graduation.repository.AlumniProfileRepository;
import com.server.TIMS.graduation.repository.GraduationCandidateRepository;
import com.server.TIMS.graduation.repository.GraduationCeremonyRepository;
import com.server.TIMS.graduation.repository.GraduationDepartmentClearanceRepository;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.library.domain.LibraryLoan;
import com.server.TIMS.library.repository.LibraryLoanRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentLifecycleRequest;
import com.server.TIMS.student.domain.StudentLifecycleStatus;
import com.server.TIMS.student.domain.StudentLifecycleType;
import com.server.TIMS.student.domain.StudentStatus;
import com.server.TIMS.student.repository.StudentLifecycleRequestRepository;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.student.application.PersonIdentityLinkService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class GraduationService {
    private final GraduationCandidateRepository candidates;
    private final GraduationCeremonyRepository ceremonies;
    private final GraduationDepartmentClearanceRepository departmentClearances;
    private final AlumniProfileRepository alumniProfiles;
    private final AlumniEngagementRepository engagements;
    private final StudentRepository students;
    private final StudentLifecycleRequestRepository lifecycleRequests;
    private final ProgrammeRepository programmes;
    private final LedgerEntryRepository ledgerEntries;
    private final LibraryLoanRepository libraryLoans;
    private final UserAccountRepository accounts;
    private final AuditService audit;
    private PersonIdentityLinkService personIdentityLinks;
    private com.server.TIMS.studentworkflows.application.StudentWorkflowService studentWorkflowService;

    public GraduationService(GraduationCandidateRepository candidates,
                             GraduationCeremonyRepository ceremonies,
                             GraduationDepartmentClearanceRepository departmentClearances,
                             AlumniProfileRepository alumniProfiles,
                             AlumniEngagementRepository engagements,
                             StudentRepository students,
                             StudentLifecycleRequestRepository lifecycleRequests,
                             ProgrammeRepository programmes,
                             LedgerEntryRepository ledgerEntries, LibraryLoanRepository libraryLoans,
                             UserAccountRepository accounts, AuditService audit) {
        this.candidates = candidates;
        this.ceremonies = ceremonies;
        this.departmentClearances = departmentClearances;
        this.alumniProfiles = alumniProfiles;
        this.engagements = engagements;
        this.students = students;
        this.lifecycleRequests = lifecycleRequests;
        this.programmes = programmes;
        this.ledgerEntries = ledgerEntries;
        this.libraryLoans = libraryLoans;
        this.accounts = accounts;
        this.audit = audit;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setPersonIdentityLinks(PersonIdentityLinkService personIdentityLinks) {
        this.personIdentityLinks = personIdentityLinks;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setStudentWorkflowService(
            com.server.TIMS.studentworkflows.application.StudentWorkflowService studentWorkflowService) {
        this.studentWorkflowService = studentWorkflowService;
    }

    private com.server.TIMS.notifications.application.NotificationService notifications;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setNotificationService(
            com.server.TIMS.notifications.application.NotificationService notifications) {
        this.notifications = notifications;
    }

    private com.server.TIMS.enterprise.repository.AlumniProfileRepository enterpriseAlumniProfiles;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setEnterpriseAlumniProfileRepository(
            com.server.TIMS.enterprise.repository.AlumniProfileRepository enterpriseAlumniProfiles) {
        this.enterpriseAlumniProfiles = enterpriseAlumniProfiles;
    }

    @Transactional(readOnly = true)
    public GraduationDtos.OverviewResponse overview() {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<GraduationDtos.CandidateResponse> rows = candidatesWithClearances(institutionId);
        long upcoming = ceremonies.findAllByInstitutionIdOrderByCeremonyDateDesc(institutionId).stream()
            .filter(row -> !row.getCeremonyDate().isBefore(LocalDate.now()))
            .filter(row -> row.getStatus() == GraduationCeremonyStatus.PLANNING
                || row.getStatus() == GraduationCeremonyStatus.CONFIRMED)
            .count();
        return new GraduationDtos.OverviewResponse(rows.size(),
            rows.stream().filter(GraduationDtos.CandidateResponse::readyToGraduate).count(),
            rows.stream().filter(row -> !row.financeCleared()).count(),
            rows.stream().filter(row -> !row.libraryCleared()).count(),
            upcoming, alumniProfiles.countByInstitutionId(institutionId));
    }

    @Transactional(readOnly = true)
    public List<GraduationDtos.CandidateResponse> candidates() {
        return candidatesWithClearances(TenantContext.requireInstitutionId());
    }

    @Transactional
    public GraduationDtos.CandidateResponse createCandidate(GraduationDtos.CandidateCreateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        Student student = students.findByIdAndInstitutionId(request.studentId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        if (student.getStatus() != StudentStatus.GRADUATING) {
            throw new IllegalArgumentException("Only students approved for completion can be added as graduation candidates");
        }
        if (candidates.findByInstitutionIdAndStudentId(institutionId, student.getId()).isPresent()) {
            throw new IllegalArgumentException("Student already has a graduation candidate record");
        }
        GraduationCandidate candidate = new GraduationCandidate(candidateReference(), student.getId(),
            request.cohortYear(), actorId);
        candidate.assignInstitutionId(institutionId);
        candidates.save(candidate);
        audit.record(actorId, "CREATE", "GRADUATION_CANDIDATE", candidate.getId().toString(),
            "Graduation candidate record created");
        queueStudentEmailSafely(institutionId, student,
            "Graduation candidate list — Cohort " + request.cohortYear(),
            "Hello " + student.getFirstName() + ",\n\n"
                + "You have been added to the graduation candidate list for cohort " + request.cohortYear()
                + " (reference " + candidate.getCandidateReference() + ", student number " + student.getStudentNumber() + ").\n\n"
                + "Please ensure your academic, finance, library, accommodation, and laboratory clearances are completed ahead of the ceremony.");
        return candidateResponse(candidate, institutionId);
    }

    @Transactional
    public GraduationDtos.CandidateResponse updateAcademicClearance(UUID candidateId,
        GraduationDtos.AcademicClearanceRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        GraduationCandidate candidate = candidates.findByIdAndInstitutionIdForUpdate(candidateId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Graduation candidate not found"));
        String note = clean(request.note());
        if (request.status() == GraduationClearanceStatus.BLOCKED && note.isBlank()) {
            throw new IllegalArgumentException("A reason is required when academic clearance is blocked");
        }
        candidate.updateAcademicClearance(request.status(), note);
        audit.record(actorId, "ACADEMIC_CLEARANCE_" + request.status().name(),
            "GRADUATION_CANDIDATE", candidateId.toString(), "Academic clearance updated");
        students.findByIdAndInstitutionId(candidate.getStudentId(), institutionId)
            .ifPresent(student -> queueStudentEmailSafely(institutionId, student,
                request.status() == GraduationClearanceStatus.BLOCKED
                    ? "Action required: academic clearance blocked — " + student.getStudentNumber()
                    : "Graduation academic clearance update — " + student.getStudentNumber(),
                "Hello " + student.getFirstName() + ",\n\n"
                    + "Your academic graduation clearance status has been updated to " + request.status().name() + "."
                    + (!note.isBlank() ? "\n\nNote: " + note : "")));
        return candidateResponse(candidate, institutionId);
    }

    @Transactional(readOnly = true)
    public List<GraduationDtos.DepartmentClearanceResponse> departmentClearances(UUID candidateId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        GraduationCandidate candidate = candidates.findByIdAndInstitutionId(candidateId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Graduation candidate not found"));
        return clearanceSnapshot(candidate, institutionId);
    }

    @Transactional
    public List<GraduationDtos.DepartmentClearanceResponse> updateDepartmentClearance(
        UUID candidateId, GraduationDtos.DepartmentClearanceRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        GraduationCandidate candidate = candidates.findByIdAndInstitutionIdForUpdate(candidateId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Graduation candidate not found"));
        String department = clean(request.departmentCode()).toUpperCase(Locale.ROOT);
        if (!List.of("ACCOMMODATION", "LAB_ASSETS").contains(department)) {
            throw new IllegalArgumentException("Only Accommodation and Lab/Assets clearances are manually maintained here");
        }
        String note = clean(request.note());
        if (request.status() == GraduationClearanceStatus.BLOCKED && note.isBlank()) {
            throw new IllegalArgumentException("A reason is required when department clearance is blocked");
        }
        GraduationDepartmentClearance clearance = departmentClearances
            .findByInstitutionIdAndCandidateIdAndDepartmentCode(institutionId, candidateId, department)
            .orElseGet(() -> {
                GraduationDepartmentClearance created = new GraduationDepartmentClearance(candidateId, department);
                created.assignInstitutionId(institutionId);
                return created;
            });
        clearance.decide(request.status(), note.isBlank() ? null : note, actorId);
        departmentClearances.save(clearance);
        audit.record(actorId, "DEPARTMENT_CLEARANCE_" + request.status().name(),
            "GRADUATION_CANDIDATE", candidateId.toString(), department + " clearance updated");
        students.findByIdAndInstitutionId(candidate.getStudentId(), institutionId)
            .ifPresent(student -> queueStudentEmailSafely(institutionId, student,
                request.status() == GraduationClearanceStatus.BLOCKED
                    ? "Action required: " + department.replace('_', ' ') + " clearance blocked"
                    : "Graduation clearance update: " + department.replace('_', ' '),
                "Hello " + student.getFirstName() + ",\n\n"
                    + "Your " + department.toLowerCase(Locale.ROOT).replace('_', ' ')
                    + " graduation clearance status is now " + request.status().name() + "."
                    + (!note.isBlank() ? "\n\nNote: " + note : "")));
        return clearanceSnapshot(candidate, institutionId);
    }

    @Transactional
    public GraduationDtos.CandidateResponse assignCeremony(UUID candidateId,
        GraduationDtos.CandidateCeremonyRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        GraduationCandidate candidate = candidates.findByIdAndInstitutionIdForUpdate(candidateId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Graduation candidate not found"));
        String seatNumber = clean(request.seatNumber()).toUpperCase(Locale.ROOT);
        if (request.ceremonyId() == null && !seatNumber.isBlank()) {
            throw new IllegalArgumentException("A seat number requires a ceremony assignment");
        }
        if (request.ceremonyId() != null) {
            GraduationCeremony ceremony = ceremonies.findByIdAndInstitutionId(request.ceremonyId(), institutionId)
                .orElseThrow(() -> new IllegalArgumentException("Graduation ceremony not found"));
            if (ceremony.getStatus() == GraduationCeremonyStatus.CANCELLED
                || ceremony.getStatus() == GraduationCeremonyStatus.COMPLETED) {
                throw new IllegalArgumentException("Candidates cannot be assigned to a completed or cancelled ceremony");
            }
            if (!seatNumber.isBlank() && candidates
                .existsByInstitutionIdAndCeremonyIdAndSeatNumberAndIdNot(
                    institutionId, ceremony.getId(), seatNumber, candidateId)) {
                throw new IllegalArgumentException("That ceremony seat is already assigned");
            }
        }
        candidate.assignCeremony(request.ceremonyId(), seatNumber.isBlank() ? null : seatNumber);
        audit.record(actorId, request.ceremonyId() == null ? "UNASSIGN_CEREMONY" : "ASSIGN_CEREMONY",
            "GRADUATION_CANDIDATE", candidateId.toString(), "Candidate ceremony assignment updated");
        if (request.ceremonyId() != null) {
            ceremonies.findByIdAndInstitutionId(request.ceremonyId(), institutionId).ifPresent(ceremony ->
                students.findByIdAndInstitutionId(candidate.getStudentId(), institutionId).ifPresent(student ->
                    queueStudentEmailSafely(institutionId, student,
                        "Graduation ceremony assignment — " + ceremony.getName(),
                        "Hello " + student.getFirstName() + ",\n\n"
                            + "You have been assigned to " + ceremony.getName() + ".\n\n"
                            + "Date: " + ceremony.getCeremonyDate() + "\n"
                            + "Venue: " + ceremony.getVenue()
                            + (!seatNumber.isBlank() ? "\nSeat: " + seatNumber : ""))));
        }
        return candidateResponse(candidate, institutionId);
    }

    @Transactional
    public GraduationDtos.CandidateResponse requestGraduation(UUID candidateId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        GraduationCandidate candidate = candidates.findByIdAndInstitutionId(candidateId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Graduation candidate not found"));
        Student student = students.findByIdAndInstitutionIdForUpdate(candidate.getStudentId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Candidate student record is missing"));
        candidate = candidates.findByIdAndInstitutionIdForUpdate(candidateId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Graduation candidate not found"));
        if (student.getStatus() != StudentStatus.GRADUATING) {
            throw new IllegalArgumentException("Only students with an approved completion status can request graduation");
        }
        GraduationCeremony ceremony = candidate.getCeremonyId() == null ? null
            : ceremonies.findByIdAndInstitutionIdForUpdate(candidate.getCeremonyId(), institutionId)
                .orElseThrow(() -> new IllegalStateException("Candidate ceremony record is missing"));
        validateGraduationReadiness(candidate, ceremony, institutionId);
        if (lifecycleRequests.existsByInstitutionIdAndStudentIdAndStatus(
            institutionId, student.getId(), StudentLifecycleStatus.PENDING)) {
            throw new IllegalArgumentException("Student already has a pending lifecycle request");
        }

        String idempotencyKey = "graduation-" + UUID.randomUUID();
        StudentLifecycleRequest request = new StudentLifecycleRequest(student.getId(),
            StudentLifecycleType.GRADUATION, null, LocalDate.now(),
            "Graduation requested after academic, finance, library, and ceremony clearance",
            idempotencyKey, actorId);
        request.assignInstitutionId(institutionId);
        lifecycleRequests.save(request);
        audit.record(actorId, "REQUEST", "STUDENT_LIFECYCLE", request.getId().toString(),
            "Graduation approval requested after clearance");
        return candidateResponse(candidate, institutionId);
    }

    @Transactional
    public void completeApprovedGraduation(UUID studentId, UUID lifecycleRequestId, UUID actorId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        StudentLifecycleRequest lifecycleRequest = lifecycleRequests.findByIdAndInstitutionId(
                lifecycleRequestId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Graduation lifecycle request not found"));
        if (lifecycleRequest.getRequestType() != StudentLifecycleType.GRADUATION
            || lifecycleRequest.getStatus() != StudentLifecycleStatus.APPROVED
            || !studentId.equals(lifecycleRequest.getStudentId())) {
            throw new IllegalArgumentException("An approved graduation lifecycle request is required");
        }
        GraduationCandidate candidate = candidates.findByInstitutionIdAndStudentIdForUpdate(
                institutionId, studentId)
            .orElseThrow(() -> new IllegalArgumentException("A graduation candidate is required for approval"));
        Student student = students.findByIdAndInstitutionId(studentId, institutionId)
            .orElseThrow(() -> new IllegalStateException("Candidate student record is missing"));
        if (student.getStatus() != StudentStatus.GRADUATED) {
            throw new IllegalStateException("Student lifecycle approval did not graduate the student");
        }
        GraduationCeremony ceremony = candidate.getCeremonyId() == null ? null
            : ceremonies.findByIdAndInstitutionIdForUpdate(candidate.getCeremonyId(), institutionId)
                .orElseThrow(() -> new IllegalStateException("Candidate ceremony record is missing"));
        validateGraduationReadiness(candidate, ceremony, institutionId);
        if (alumniProfiles.findByInstitutionIdAndStudentId(institutionId, studentId).isPresent()) {
            throw new IllegalArgumentException("An alumni profile already exists for this student");
        }
        candidate.graduate();
        AlumniProfile alumni = new AlumniProfile(student.getId(), candidate.getId(),
            ceremony != null ? ceremony.getCeremonyDate() : LocalDate.now(),
            student.getEmail(), student.getPhone());
        alumni.assignInstitutionId(institutionId);
        alumniProfiles.save(alumni);
        syncEnterpriseAlumniProfile(institutionId, student, ceremony, alumni);
        if (personIdentityLinks != null && student.getPersonId() != null) {
            personIdentityLinks.link(institutionId, student.getPersonId(),
                null, student.getId(), null, alumni.getId());
        }
        audit.record(actorId, "GRADUATE", "GRADUATION_CANDIDATE", candidate.getId().toString(),
            "Lifecycle request " + lifecycleRequestId + " approved; alumni profile created");
        queueStudentEmailSafely(institutionId, student,
            "Congratulations, graduate! Welcome to the Alumni Network — " + student.getStudentNumber(),
            "Dear " + student.getFirstName() + ",\n\n"
                + "Congratulations on your graduation! Your official graduation record has been finalized"
                + (ceremony != null ? " for " + ceremony.getName() + " (" + ceremony.getCeremonyDate() + ")" : "")
                + ".\n\n"
                + "Student Number: " + student.getStudentNumber() + "\n"
                + "Candidate Reference: " + candidate.getCandidateReference() + "\n"
                + "Alumni Status: Active\n\n"
                + "Your alumni profile has been automatically created and linked to your institutional identity. Sign in to the portal to keep your contact details, career outcomes, and mentorship preferences up to date.");
    }

    @Transactional(readOnly = true)
    public List<GraduationDtos.CeremonyResponse> ceremonies() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Map<UUID, Long> candidateCounts = candidates.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId)
            .stream().filter(row -> row.getCeremonyId() != null)
            .collect(Collectors.groupingBy(GraduationCandidate::getCeremonyId, Collectors.counting()));
        return ceremonies.findAllByInstitutionIdOrderByCeremonyDateDesc(institutionId).stream()
            .map(row -> ceremonyResponse(row, candidateCounts.getOrDefault(row.getId(), 0L))).toList();
    }

    @Transactional
    public GraduationDtos.CeremonyResponse createCeremony(GraduationDtos.CeremonyRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        if (request.ceremonyDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("A planned graduation ceremony cannot be scheduled in the past");
        }
        GraduationCeremony ceremony = new GraduationCeremony(cleanRequired(request.name()),
            request.ceremonyDate(), cleanRequired(request.venue()), clean(request.notes()), actorId);
        ceremony.assignInstitutionId(institutionId);
        ceremonies.save(ceremony);
        audit.record(actorId, "CREATE", "GRADUATION_CEREMONY", ceremony.getId().toString(),
            "Graduation ceremony created");
        return ceremonyResponse(ceremony, 0);
    }

    @Transactional
    public GraduationDtos.CeremonyResponse updateCeremony(UUID ceremonyId,
        GraduationDtos.CeremonyUpdateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        GraduationCeremony ceremony = ceremonies.findByIdAndInstitutionIdForUpdate(ceremonyId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Graduation ceremony not found"));
        if (request.status() == GraduationCeremonyStatus.COMPLETED
            && request.ceremonyDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("A future ceremony cannot be marked completed");
        }
        ceremony.update(cleanRequired(request.name()), request.ceremonyDate(), cleanRequired(request.venue()),
            clean(request.notes()), request.status());
        audit.record(actorId, "UPDATE_" + request.status().name(), "GRADUATION_CEREMONY",
            ceremonyId.toString(), "Graduation ceremony updated");
        long candidateCount = candidates.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .filter(row -> ceremonyId.equals(row.getCeremonyId())).count();
        return ceremonyResponse(ceremony, candidateCount);
    }

    @Transactional(readOnly = true)
    public List<GraduationDtos.AlumniResponse> alumni() {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<AlumniProfile> rows = alumniProfiles.findAllByInstitutionIdOrderByGraduatedOnDesc(institutionId);
        if (rows.isEmpty()) return List.of();
        Map<UUID, Student> studentById = students.findAllByInstitutionIdAndIdIn(institutionId,
                rows.stream().map(AlumniProfile::getStudentId).toList())
            .stream().collect(Collectors.toMap(Student::getId, row -> row));
        Map<UUID, Programme> programmeById = programmes.findAllByInstitutionIdAndIdIn(institutionId,
                studentById.values().stream().map(Student::getProgrammeId).distinct().toList())
            .stream().collect(Collectors.toMap(Programme::getId, row -> row));
        return rows.stream().map(row -> alumniResponse(row,
            requiredMapValue(studentById, row.getStudentId(), "Alumni student is missing"),
            requiredMapValue(programmeById,
                requiredMapValue(studentById, row.getStudentId(), "Alumni student is missing").getProgrammeId(),
                "Alumni programme is missing"))).toList();
    }

    @Transactional(readOnly = true)
    public GraduationDtos.AlumniResponse myAlumniProfile() {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID accountId = actorId();
        Student student = students.findByInstitutionIdAndAccountId(institutionId, accountId)
            .orElseThrow(() -> new IllegalArgumentException("The signed-in account is not linked to an alumni student"));
        AlumniProfile alumni = alumniProfiles.findByInstitutionIdAndStudentId(institutionId, student.getId())
            .orElseThrow(() -> new IllegalArgumentException("Alumni profile not found"));
        return alumniResponse(alumni, student, programme(student.getProgrammeId(), institutionId));
    }

    @Transactional
    public GraduationDtos.AlumniResponse updateMyAlumniProfile(GraduationDtos.AlumniUpdateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = students.findByInstitutionIdAndAccountId(institutionId, actorId())
            .orElseThrow(() -> new IllegalArgumentException("The signed-in account is not linked to an alumni student"));
        AlumniProfile alumni = alumniProfiles.findByInstitutionIdAndStudentId(institutionId, student.getId())
            .orElseThrow(() -> new IllegalArgumentException("Alumni profile not found"));
        return updateAlumni(alumni.getId(), request);
    }

    @Transactional
    public GraduationDtos.AlumniResponse createAlumni(GraduationDtos.AlumniCreateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        Student student = students.findByIdAndInstitutionId(request.studentId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        if (student.getStatus() != StudentStatus.GRADUATED) {
            throw new IllegalArgumentException("Only students with graduated status can receive an alumni profile");
        }
        if (request.graduatedOn().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Graduation date cannot be in the future");
        }
        if (alumniProfiles.findByInstitutionIdAndStudentId(institutionId, student.getId()).isPresent()) {
            throw new IllegalArgumentException("An alumni profile already exists for this student");
        }
        AlumniProfile alumni = new AlumniProfile(student.getId(), null, request.graduatedOn(),
            cleanRequired(request.preferredEmail()), clean(request.preferredPhone()));
        alumni.assignInstitutionId(institutionId);
        alumniProfiles.save(alumni);
        audit.record(actorId, "CREATE", "ALUMNI_PROFILE", alumni.getId().toString(),
            "Historical alumni profile created");
        return alumniResponse(alumni, student, programme(student.getProgrammeId(), institutionId));
    }

    @Transactional
    public GraduationDtos.AlumniResponse updateAlumni(UUID alumniId,
        GraduationDtos.AlumniUpdateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        AlumniProfile alumni = alumniProfiles.findByIdAndInstitutionIdForUpdate(alumniId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Alumni profile not found"));
        alumni.update(cleanRequired(request.preferredEmail()), clean(request.preferredPhone()),
            request.contactConsent(), clean(request.currentEmployer()), clean(request.occupation()),
            clean(request.city()), clean(request.linkedinUrl()), clean(request.engagementNotes()));
        audit.record(actorId, "UPDATE", "ALUMNI_PROFILE", alumniId.toString(),
            "Alumni contact and engagement profile updated");
        Student student = students.findByIdAndInstitutionId(alumni.getStudentId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Alumni student is missing"));
        return alumniResponse(alumni, student, programme(student.getProgrammeId(), institutionId));
    }

    @Transactional(readOnly = true)
    public List<GraduationDtos.EngagementResponse> engagements(UUID alumniId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (alumniProfiles.findByIdAndInstitutionId(alumniId, institutionId).isEmpty()) {
            throw new IllegalArgumentException("Alumni profile not found");
        }
        return engagements.findAllByInstitutionIdAndAlumniIdOrderByOccurredOnDesc(institutionId, alumniId)
            .stream().map(row -> engagementResponse(row, institutionId)).toList();
    }

    @Transactional
    public GraduationDtos.EngagementResponse createEngagement(UUID alumniId,
        GraduationDtos.EngagementRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        if (alumniProfiles.findByIdAndInstitutionId(alumniId, institutionId).isEmpty()) {
            throw new IllegalArgumentException("Alumni profile not found");
        }
        if (request.occurredOn().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("An engagement record cannot be dated in the future");
        }
        AlumniEngagement engagement = new AlumniEngagement(alumniId, request.type(),
            cleanRequired(request.title()), cleanRequired(request.description()), request.occurredOn(), actorId);
        engagement.assignInstitutionId(institutionId);
        engagements.save(engagement);
        audit.record(actorId, "CREATE", "ALUMNI_ENGAGEMENT", engagement.getId().toString(),
            "Alumni engagement record created");
        return engagementResponse(engagement, institutionId);
    }

    private List<GraduationDtos.CandidateResponse> candidatesWithClearances(UUID institutionId) {
        List<GraduationCandidate> rows = candidates.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId);
        if (rows.isEmpty()) return List.of();
        List<UUID> studentIds = rows.stream().map(GraduationCandidate::getStudentId).distinct().toList();
        Map<UUID, Student> studentById = students.findAllByInstitutionIdAndIdIn(institutionId, studentIds)
            .stream().collect(Collectors.toMap(Student::getId, row -> row));
        Map<UUID, Programme> programmeById = programmes.findAllByInstitutionIdAndIdIn(institutionId,
                studentById.values().stream().map(Student::getProgrammeId).distinct().toList())
            .stream().collect(Collectors.toMap(Programme::getId, row -> row));
        Map<UUID, GraduationCeremony> ceremonyById = ceremonies
            .findAllByInstitutionIdOrderByCeremonyDateDesc(institutionId).stream()
            .collect(Collectors.toMap(GraduationCeremony::getId, row -> row));
        Map<UUID, Map<String, BigDecimal>> balancesByStudent = new HashMap<>();
        List<LedgerEntry> ledgerRows = ledgerEntries.findAllByInstitutionIdAndStudentIdIn(institutionId, studentIds);
        for (LedgerEntry entry : ledgerRows) {
            BigDecimal signedAmount = entry.getEntryType() == LedgerEntryType.DEBIT
                ? entry.getAmount() : entry.getAmount().negate();
            balancesByStudent.computeIfAbsent(entry.getStudentId(), ignored -> new TreeMap<>())
                .merge(entry.getCurrency(), signedAmount, BigDecimal::add);
        }
        Map<UUID, Integer> loansByStudent = new HashMap<>();
        for (LibraryLoan loan : libraryLoans.findAllByInstitutionIdAndStudentIdInAndReturnedAtIsNull(
            institutionId, studentIds)) {
            loansByStudent.merge(loan.getStudentId(), 1, Integer::sum);
        }
        return rows.stream().map(row -> candidateResponse(row, studentById, programmeById, ceremonyById,
                balancesByStudent, loansByStudent))
            .filter(row -> !StudentStatus.GRADUATED.name().equals(row.studentStatus())).toList();
    }

    private GraduationDtos.CandidateResponse candidateResponse(GraduationCandidate candidate, UUID institutionId) {
        Student student = students.findByIdAndInstitutionId(candidate.getStudentId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Graduation candidate student is missing"));
        Programme programme = programme(student.getProgrammeId(), institutionId);
        GraduationCeremony ceremony = candidate.getCeremonyId() == null ? null
            : ceremonies.findByIdAndInstitutionId(candidate.getCeremonyId(), institutionId)
                .orElseThrow(() -> new IllegalStateException("Candidate ceremony is missing"));
        Map<String, BigDecimal> balances = new TreeMap<>();
        for (LedgerEntry entry : ledgerEntries.findAllByInstitutionIdAndStudentIdOrderByPostedAtAsc(
            institutionId, student.getId())) {
            BigDecimal signedAmount = entry.getEntryType() == LedgerEntryType.DEBIT
                ? entry.getAmount() : entry.getAmount().negate();
            balances.merge(entry.getCurrency(), signedAmount, BigDecimal::add);
        }
        int outstandingLoans = libraryLoans
            .findAllByInstitutionIdAndStudentIdAndReturnedAtIsNull(institutionId, student.getId()).size();
        return candidateResponse(candidate, Map.of(student.getId(), student),
            Map.of(programme.getId(), programme), ceremony == null ? Map.of() : Map.of(ceremony.getId(), ceremony),
            Map.of(student.getId(), balances), Map.of(student.getId(), outstandingLoans));
    }

    private GraduationDtos.CandidateResponse candidateResponse(GraduationCandidate candidate,
        Map<UUID, Student> studentById, Map<UUID, Programme> programmeById,
        Map<UUID, GraduationCeremony> ceremonyById, Map<UUID, Map<String, BigDecimal>> balancesByStudent,
        Map<UUID, Integer> loansByStudent) {
        Student student = requiredMapValue(studentById, candidate.getStudentId(),
            "Graduation candidate student is missing");
        Programme programme = requiredMapValue(programmeById, student.getProgrammeId(),
            "Graduation candidate programme is missing");
        GraduationCeremony ceremony = candidate.getCeremonyId() == null ? null
            : requiredMapValue(ceremonyById, candidate.getCeremonyId(), "Candidate ceremony is missing");
        Map<String, BigDecimal> balances = balancesByStudent.getOrDefault(student.getId(), Map.of());
        List<GraduationDtos.CurrencyBalance> currencyBalances = balances.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .map(entry -> new GraduationDtos.CurrencyBalance(entry.getKey(), entry.getValue())).toList();
        boolean financeCleared = balances.values().stream().noneMatch(balance -> balance.compareTo(BigDecimal.ZERO) > 0);
        int outstandingLoans = loansByStudent.getOrDefault(student.getId(), 0);
        boolean libraryCleared = outstandingLoans == 0;
        var supportClearances = departmentClearances
            .findAllByInstitutionIdAndCandidateId(candidate.getInstitutionId(), candidate.getId()).stream()
            .filter(row -> List.of("ACCOMMODATION", "LAB_ASSETS").contains(row.getDepartmentCode()))
            .toList();
        boolean supportDepartmentsCleared = supportClearances.size() == 2
            && supportClearances.stream().allMatch(row -> row.getStatus() == GraduationClearanceStatus.CLEARED);
        StudentLifecycleStatus graduationRequestStatus = lifecycleRequests
            .findTopByInstitutionIdAndStudentIdAndRequestTypeOrderByRequestedAtDesc(
                candidate.getInstitutionId(), student.getId(), StudentLifecycleType.GRADUATION)
            .map(StudentLifecycleRequest::getStatus).orElse(null);
        boolean ready = student.getStatus() == StudentStatus.GRADUATING
            && candidate.getAcademicClearance() == GraduationClearanceStatus.CLEARED
            && financeCleared && libraryCleared && supportDepartmentsCleared
            && ceremony != null && ceremony.getStatus() == GraduationCeremonyStatus.COMPLETED
            && graduationRequestStatus != StudentLifecycleStatus.PENDING;
        return new GraduationDtos.CandidateResponse(candidate.getId(), candidate.getCandidateReference(),
            student.getId(), student.getStudentNumber(), student.getFirstName() + " " + student.getLastName(),
            student.getEmail(), programme.getId(), programme.getName(), student.getStatus().name(),
            candidate.getCohortYear(), candidate.getAcademicClearance(), candidate.getAcademicClearanceNote(),
            candidate.getCeremonyId(), ceremony == null ? null : ceremony.getName(),
            ceremony == null ? null : ceremony.getCeremonyDate(),
            ceremony == null ? null : ceremony.getStatus(), candidate.getSeatNumber(), financeCleared,
            currencyBalances, outstandingLoans, libraryCleared, ready, graduationRequestStatus,
            candidate.getGraduatedAt(),
            candidate.getCreatedAt(), candidate.getUpdatedAt());
    }

    private void validateGraduationReadiness(GraduationCandidate candidate, GraduationCeremony ceremony,
                                              UUID institutionId) {
        if (candidate.getGraduatedAt() != null) {
            throw new IllegalArgumentException("Candidate has already graduated");
        }
        if (studentWorkflowService != null) {
            var degreeAudit = studentWorkflowService.degreeAudit(candidate.getStudentId(), false);
            if (!degreeAudit.graduationEligible()) {
                throw new IllegalArgumentException(
                    "Curriculum completion requirements are not met (missing core courses or required credits)");
            }
        }
        if (ceremony == null || ceremony.getStatus() != GraduationCeremonyStatus.COMPLETED) {
            throw new IllegalArgumentException("The assigned graduation ceremony must be completed first");
        }
        if (candidate.getAcademicClearance() != GraduationClearanceStatus.CLEARED) {
            throw new IllegalArgumentException("Academic clearance must be completed before graduation");
        }
        GraduationDtos.CandidateResponse clearance = candidateResponse(candidate, institutionId);
        if (!clearance.financeCleared()) {
            throw new IllegalArgumentException("Outstanding finance balances must be resolved before graduation");
        }
        if (!clearance.libraryCleared()) {
            throw new IllegalArgumentException("Outstanding library loans must be returned before graduation");
        }
        if (departmentClearances.findAllByInstitutionIdAndCandidateId(institutionId, candidate.getId()).stream()
            .filter(row -> List.of("ACCOMMODATION", "LAB_ASSETS").contains(row.getDepartmentCode()))
            .count() != 2 || departmentClearances.findAllByInstitutionIdAndCandidateId(
                institutionId, candidate.getId()).stream()
                .filter(row -> List.of("ACCOMMODATION", "LAB_ASSETS").contains(row.getDepartmentCode()))
                .anyMatch(row -> row.getStatus() != GraduationClearanceStatus.CLEARED)) {
            throw new IllegalArgumentException("Accommodation and Lab/Assets clearances must be completed before graduation");
        }
    }

    private List<GraduationDtos.DepartmentClearanceResponse> clearanceSnapshot(
        GraduationCandidate candidate, UUID institutionId) {
        GraduationDtos.CandidateResponse response = candidateResponse(candidate, institutionId);
        Map<String, GraduationDepartmentClearance> stored = departmentClearances
            .findAllByInstitutionIdAndCandidateId(institutionId, candidate.getId()).stream()
            .collect(Collectors.toMap(GraduationDepartmentClearance::getDepartmentCode, row -> row));
        GraduationDepartmentClearance accommodation = stored.get("ACCOMMODATION");
        GraduationDepartmentClearance labAssets = stored.get("LAB_ASSETS");
        return List.of(
            new GraduationDtos.DepartmentClearanceResponse("ACADEMIC_REGISTRY",
                candidate.getAcademicClearance(), candidate.getAcademicClearanceNote(), null, null),
            new GraduationDtos.DepartmentClearanceResponse("FINANCE",
                response.financeCleared() ? GraduationClearanceStatus.CLEARED : GraduationClearanceStatus.BLOCKED,
                response.financeCleared() ? null : "Outstanding student account balance", null, null),
            new GraduationDtos.DepartmentClearanceResponse("LIBRARY",
                response.libraryCleared() ? GraduationClearanceStatus.CLEARED : GraduationClearanceStatus.BLOCKED,
                response.libraryCleared() ? null : response.outstandingLibraryLoans() + " unreturned loan(s)", null, null),
            departmentClearanceResponse("ACCOMMODATION", accommodation),
            departmentClearanceResponse("LAB_ASSETS", labAssets)
        );
    }

    private GraduationDtos.DepartmentClearanceResponse departmentClearanceResponse(
        String department, GraduationDepartmentClearance clearance) {
        return new GraduationDtos.DepartmentClearanceResponse(department,
            clearance == null ? GraduationClearanceStatus.PENDING : clearance.getStatus(),
            clearance == null ? null : clearance.getNote(),
            clearance == null ? null : clearance.getReviewedBy(),
            clearance == null ? null : clearance.getReviewedAt());
    }

    private GraduationDtos.CeremonyResponse ceremonyResponse(GraduationCeremony ceremony, long candidateCount) {
        return new GraduationDtos.CeremonyResponse(ceremony.getId(), ceremony.getName(),
            ceremony.getCeremonyDate(), ceremony.getVenue(), ceremony.getNotes(), ceremony.getStatus(),
            candidateCount, ceremony.getCreatedAt(), ceremony.getUpdatedAt());
    }

    private GraduationDtos.AlumniResponse alumniResponse(AlumniProfile alumni, Student student,
                                                           Programme programme) {
        return new GraduationDtos.AlumniResponse(alumni.getId(), student.getId(), student.getStudentNumber(),
            student.getFirstName() + " " + student.getLastName(), programme.getName(), alumni.getCandidateId(),
            alumni.getGraduatedOn(), alumni.getPreferredEmail(), alumni.getPreferredPhone(),
            alumni.isContactConsent(), alumni.getCurrentEmployer(), alumni.getOccupation(), alumni.getCity(),
            alumni.getLinkedinUrl(), alumni.getEngagementNotes(), alumni.getCreatedAt(), alumni.getUpdatedAt());
    }

    private GraduationDtos.EngagementResponse engagementResponse(AlumniEngagement engagement,
                                                                   UUID institutionId) {
        UserAccount account = accounts.findByIdAndInstitutionId(engagement.getCreatedBy(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Engagement creator account is missing"));
        return new GraduationDtos.EngagementResponse(engagement.getId(), engagement.getAlumniId(),
            engagement.getEngagementType(), engagement.getTitle(), engagement.getDescription(),
            engagement.getOccurredOn(), account.getFirstName() + " " + account.getLastName(),
            engagement.getCreatedAt());
    }

    private Programme programme(UUID programmeId, UUID institutionId) {
        return programmes.findByIdAndInstitutionId(programmeId, institutionId)
            .orElseThrow(() -> new IllegalStateException("Student programme is missing"));
    }

    private <T> T requiredMapValue(Map<UUID, T> rows, UUID id, String message) {
        T value = rows.get(id);
        if (value == null) throw new IllegalStateException(message);
        return value;
    }

    private String candidateReference() {
        return "GRAD-" + LocalDate.now().getYear() + "-"
            + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }

    private void syncEnterpriseAlumniProfile(UUID institutionId, Student student,
                                             GraduationCeremony ceremony, AlumniProfile graduationAlumni) {
        if (enterpriseAlumniProfiles == null) return;
        try {
            if (enterpriseAlumniProfiles.findByInstitutionIdAndStudentId(institutionId, student.getId()).isPresent()) {
                return;
            }
            String programmeName = programmes.findByIdAndInstitutionId(student.getProgrammeId(), institutionId)
                .map(Programme::getName)
                .orElse("Programme");
            int graduationYear = ceremony != null && ceremony.getCeremonyDate() != null
                ? ceremony.getCeremonyDate().getYear()
                : graduationAlumni.getGraduatedOn().getYear();
            var enterpriseProfile = new com.server.TIMS.enterprise.domain.AlumniProfile(
                student.getId(), graduationYear, programmeName, null,
                null, null, student.getEmail(), student.getPhone(), false);
            enterpriseProfile.assignInstitutionId(institutionId);
            enterpriseAlumniProfiles.save(enterpriseProfile);
        } catch (RuntimeException ignored) {
            // Keep graduation transaction resilient if optional enterprise module is unavailable.
        }
    }

    private void queueStudentEmailSafely(UUID institutionId, Student student, String subject, String body) {
        if (notifications == null || student == null || student.getEmail() == null || student.getEmail().isBlank()) return;
        try {
            notifications.queueSystemEmail(institutionId, student.getAccountId(), student.getEmail(), subject, body);
        } catch (RuntimeException ignored) {
            // Email queueing must not block governed graduation transitions.
        }
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private String cleanRequired(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Required graduation field is missing");
        }
        return value.trim();
    }

    private UUID actorId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TenantUserDetails user) {
            return user.getUserId();
        }
        throw new IllegalStateException("Authenticated account is required");
    }
}
