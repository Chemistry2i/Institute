package com.server.TIMS.student.application;

import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.common.application.SearchDatabaseSupport;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.graduation.application.GraduationService;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.institution.domain.Campus;
import com.server.TIMS.institution.repository.CampusRepository;
import com.server.TIMS.registration.domain.RegistrationStatus;
import com.server.TIMS.registration.repository.CourseRegistrationRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.api.StudentDtos;
import com.server.TIMS.student.domain.StudentDocumentStatus;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentLifecycleRequest;
import com.server.TIMS.student.domain.StudentLifecycleStatus;
import com.server.TIMS.student.domain.StudentLifecycleType;
import com.server.TIMS.student.domain.StudentStatus;
import com.server.TIMS.student.domain.StudentStatusHistory;
import com.server.TIMS.student.repository.StudentDocumentRepository;
import com.server.TIMS.student.repository.StudentLifecycleRequestRepository;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.student.repository.StudentStatusHistoryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class StudentService {
    private final StudentRepository students;
    private final ProgrammeRepository programmes;
    private final AcademicPeriodRepository periods;
    private final CourseRegistrationRepository registrations;
    private final StudentLifecycleRequestRepository lifecycleRequests;
    private final StudentStatusHistoryRepository statusHistory;
    private final AuditService auditService;
    private final UserAccountRepository userAccounts;
    private final GraduationService graduationService;
    private final CampusRepository campuses;
    private final StudentDocumentRepository studentDocuments;
    private com.server.TIMS.studentworkflows.application.StudentWorkflowService studentWorkflowService;

    public StudentService(StudentRepository students, ProgrammeRepository programmes,
                          AcademicPeriodRepository periods, CourseRegistrationRepository registrations,
                          StudentLifecycleRequestRepository lifecycleRequests,
                          StudentStatusHistoryRepository statusHistory, AuditService auditService,
                          UserAccountRepository userAccounts, GraduationService graduationService,
                          CampusRepository campuses, StudentDocumentRepository studentDocuments) {
        this.students = students;
        this.programmes = programmes;
        this.periods = periods;
        this.registrations = registrations;
        this.lifecycleRequests = lifecycleRequests;
        this.statusHistory = statusHistory;
        this.auditService = auditService;
        this.userAccounts = userAccounts;
        this.graduationService = graduationService;
        this.campuses = campuses;
        this.studentDocuments = studentDocuments;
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

    @Transactional
    public StudentDtos.Response create(StudentDtos.CreateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (students.existsByInstitutionIdAndStudentNumberIgnoreCase(institutionId, request.studentNumber().trim())) {
            throw new IllegalArgumentException("Student number is already in use");
        }
        if (students.existsByInstitutionIdAndEmailIgnoreCase(institutionId, request.email().trim())) {
            throw new IllegalArgumentException("Student email is already in use");
        }
        if (programmes.findByIdAndInstitutionId(request.programmeId(), institutionId).isEmpty()) {
            throw new IllegalArgumentException("Programme not found");
        }
        assertProgrammeInScope(request.programmeId());
        UUID actorId = actorId();
        Student student = new Student(request.studentNumber().trim(), request.firstName().trim(),
            request.lastName().trim(), request.email().trim().toLowerCase(), request.programmeId(), request.admissionYear());
        student.assignInstitutionId(institutionId);
        students.save(student);
        recordStatus(student, null, StudentStatus.ACTIVE, "Student record created", null, actorId, institutionId);
        auditService.record(actorId, "CREATE", "STUDENT", student.getId().toString(), "Student record created");
        return toResponse(student);
    }

    private com.server.TIMS.governance.application.OrganisationalScopeService scopeService;
    private SearchDatabaseSupport searchDatabaseSupport;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setScopeService(com.server.TIMS.governance.application.OrganisationalScopeService scopeService) {
        this.scopeService = scopeService;
    }

    @org.springframework.beans.factory.annotation.Autowired
    public void setSearchDatabaseSupport(SearchDatabaseSupport searchDatabaseSupport) {
        this.searchDatabaseSupport = searchDatabaseSupport;
    }

    @Transactional(readOnly = true)
    public Page<StudentDtos.Response> search(String query, StudentStatus status, UUID programmeId,
                                             UUID campusId, Integer admissionYear, Pageable pageable) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String normalizedQuery = query == null || query.isBlank() ? null : query.trim();
        var scopedProgrammes = scopeService == null
            ? java.util.Optional.<Set<UUID>>empty()
            : scopeService.scopedProgrammeIdsIfRestricted();
        boolean fullTextQuery = searchDatabaseSupport != null && searchDatabaseSupport.supportsFullText(normalizedQuery);
        boolean supportedSort = pageable.getSort().isUnsorted()
            || pageable.getSort().stream().allMatch(order ->
                java.util.Set.of("studentNumber", "firstName", "lastName", "email",
                    "programmeId", "admissionYear", "status").contains(order.getProperty()));
        if (!supportedSort) {
            throw new IllegalArgumentException("Unsupported student sort field");
        }
        boolean fullTextSort = pageable.getSort().isUnsorted()
            || pageable.getSort().stream().allMatch(order ->
                order.getProperty().equals("studentNumber") && order.isAscending());
        if (fullTextQuery && fullTextSort) {
            boolean restricted = scopedProgrammes.isPresent();
            List<UUID> allowedProgrammes = restricted
                ? List.copyOf(scopedProgrammes.get())
                : List.of(new UUID(0, 0));
            if (restricted && allowedProgrammes.isEmpty()) return Page.empty(pageable);
            List<String> allowedProgrammeIds = allowedProgrammes.stream().map(UUID::toString).toList();
            Page<Student> result = students.searchFilteredFullText(
                institutionId.toString(), normalizedQuery, status == null ? null : status.name(),
                programmeId == null ? null : programmeId.toString(),
                campusId == null ? null : campusId.toString(), admissionYear, restricted,
                allowedProgrammeIds, PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()));
            return result.map(this::toResponse);
        }
        if (scopeService != null) {
            if (scopedProgrammes.isPresent()) {
                Set<UUID> allowedProgrammes = scopedProgrammes.get();
                if (allowedProgrammes.isEmpty()) {
                    return Page.empty(pageable);
                }
                return students.searchFilteredScoped(
                        institutionId, allowedProgrammes, normalizedQuery, status, programmeId, campusId, admissionYear, pageable)
                    .map(this::toResponse);
            }
        }
        Page<Student> result = students.searchFiltered(
            institutionId, normalizedQuery, status, programmeId, campusId, admissionYear, pageable);
        return result.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public com.server.TIMS.common.api.CursorPageResponse<StudentDtos.Response> searchCursor(
            String query, StudentStatus status, UUID programmeId, UUID campusId, Integer admissionYear,
            String cursor, int size) {
        if (size < 1 || size > 100) throw new IllegalArgumentException("Cursor page size must be between 1 and 100");
        String normalizedQuery = query == null || query.isBlank() ? null : query.trim();
        StudentCursor position = decodeCursor(cursor);
        UUID institutionId = TenantContext.requireInstitutionId();
        List<Student> result;
        boolean fullTextQuery = searchDatabaseSupport != null && searchDatabaseSupport.supportsFullText(normalizedQuery);
        if (scopeService != null) {
            var scopedProgrammes = scopeService.scopedProgrammeIdsIfRestricted();
            if (scopedProgrammes.isPresent()) {
                Set<UUID> allowedProgrammes = scopedProgrammes.get();
                if (allowedProgrammes.isEmpty()) return new com.server.TIMS.common.api.CursorPageResponse<>(List.of(), null, false);
                if (fullTextQuery) {
                    result = students.searchFilteredCursorFullText(
                        institutionId.toString(), normalizedQuery, status == null ? null : status.name(),
                        programmeId == null ? null : programmeId.toString(),
                        campusId == null ? null : campusId.toString(), admissionYear, true,
                        allowedProgrammes.stream().map(UUID::toString).toList(),
                        position == null ? null : position.studentNumber(),
                        position == null ? null : position.id().toString(), PageRequest.of(0, size + 1));
                } else {
                    result = students.searchFilteredScopedCursor(institutionId, allowedProgrammes, normalizedQuery,
                        status, programmeId, campusId, admissionYear, position == null ? null : position.studentNumber(),
                        position == null ? null : position.id(), PageRequest.of(0, size + 1));
                }
            } else {
                if (fullTextQuery) {
                    result = students.searchFilteredCursorFullText(
                        institutionId.toString(), normalizedQuery, status == null ? null : status.name(),
                        programmeId == null ? null : programmeId.toString(),
                        campusId == null ? null : campusId.toString(), admissionYear, false,
                        List.of(new UUID(0, 0).toString()), position == null ? null : position.studentNumber(),
                        position == null ? null : position.id().toString(), PageRequest.of(0, size + 1));
                } else {
                    result = students.searchFilteredCursor(institutionId, normalizedQuery, status, programmeId, campusId,
                        admissionYear, position == null ? null : position.studentNumber(),
                        position == null ? null : position.id(), PageRequest.of(0, size + 1));
                }
            }
        } else {
            if (fullTextQuery) {
                result = students.searchFilteredCursorFullText(
                    institutionId.toString(), normalizedQuery, status == null ? null : status.name(),
                    programmeId == null ? null : programmeId.toString(),
                    campusId == null ? null : campusId.toString(), admissionYear, false,
                    List.of(new UUID(0, 0).toString()), position == null ? null : position.studentNumber(),
                    position == null ? null : position.id().toString(), PageRequest.of(0, size + 1));
            } else {
                result = students.searchFilteredCursor(institutionId, normalizedQuery, status, programmeId, campusId,
                    admissionYear, position == null ? null : position.studentNumber(),
                    position == null ? null : position.id(), PageRequest.of(0, size + 1));
            }
        }
        boolean hasNext = result.size() > size;
        List<Student> content = hasNext ? result.subList(0, size) : result;
        String nextCursor = hasNext ? encodeCursor(content.get(content.size() - 1)) : null;
        return new com.server.TIMS.common.api.CursorPageResponse<>(
            content.stream().map(this::toResponse).toList(), nextCursor, hasNext);
    }

    private String encodeCursor(Student student) {
        String value = student.getStudentNumber() + "\n" + student.getId();
        return java.util.Base64.getUrlEncoder().withoutPadding()
            .encodeToString(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private StudentCursor decodeCursor(String cursor) {
        if (cursor == null || cursor.isBlank()) return null;
        try {
            String[] parts = new String(java.util.Base64.getUrlDecoder().decode(cursor),
                java.nio.charset.StandardCharsets.UTF_8).split("\n", 2);
            if (parts.length != 2 || parts[0].isBlank()) throw new IllegalArgumentException();
            return new StudentCursor(parts[0], UUID.fromString(parts[1]));
        } catch (RuntimeException error) {
            throw new IllegalArgumentException("The student cursor is invalid.", error);
        }
    }

    private record StudentCursor(String studentNumber, UUID id) {}

    @Transactional(readOnly = true)
    public StudentDtos.OverviewResponse overview() {
        UUID institutionId = TenantContext.requireInstitutionId();
        var scopedProgrammes = restrictedProgrammeIds();
        if (scopedProgrammes.isPresent()) {
            Set<UUID> programmeIds = scopedProgrammes.get();
            if (programmeIds.isEmpty()) return new StudentDtos.OverviewResponse(0, List.of(), 0, 0, 0);
            List<StudentDtos.StatusCount> scopedStatusCounts =
                students.countStatusesByInstitutionIdAndProgrammeIdIn(institutionId, programmeIds).stream()
                    .map(count -> new StudentDtos.StatusCount(count.getStatus(), count.getTotal()))
                    .toList();
            return new StudentDtos.OverviewResponse(
                scopedStatusCounts.stream().mapToLong(StudentDtos.StatusCount::total).sum(),
                scopedStatusCounts,
                students.countUnlinkedByInstitutionIdAndProgrammeIdIn(institutionId, programmeIds),
                studentDocuments.countByInstitutionIdAndStatusAndProgrammeIdIn(
                    institutionId, StudentDocumentStatus.RECEIVED, programmeIds),
                lifecycleRequests.countByInstitutionIdAndProgrammeIdInAndStatus(
                    institutionId, programmeIds, StudentLifecycleStatus.PENDING));
        }
        List<StudentDtos.StatusCount> statusCounts = students.countStatusesByInstitutionId(institutionId).stream()
            .map(count -> new StudentDtos.StatusCount(count.getStatus(), count.getTotal()))
            .toList();
        long totalStudents = statusCounts.stream().mapToLong(StudentDtos.StatusCount::total).sum();
        long unlinkedAccounts = students.countByInstitutionIdAndAccountIdIsNull(institutionId);
        long pendingDocumentReviews = studentDocuments.countByInstitutionIdAndStatus(
            institutionId, StudentDocumentStatus.RECEIVED);
        long pendingLifecycleRequests = lifecycleRequests.countByInstitutionIdAndStatus(
            institutionId, StudentLifecycleStatus.PENDING);
        return new StudentDtos.OverviewResponse(totalStudents, statusCounts, unlinkedAccounts,
            pendingDocumentReviews, pendingLifecycleRequests);
    }

    @Transactional
    public StudentDtos.Response assignCampus(UUID id, UUID campusId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Campus campus = campuses.findByIdAndInstitutionId(campusId, institutionId)
            .filter(Campus::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Select an active campus in this institution"));
        Student student = students.findByIdAndInstitutionIdForUpdate(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        assertStudentInScope(student);
        if (!campusId.equals(student.getCampusId())) {
            student.assignCampus(campusId);
            auditService.record(actorId(), "STUDENT_CAMPUS_ASSIGNED", "STUDENT", student.getId().toString(),
                "Campus assigned: " + campus.getCode());
        }
        return toResponse(student);
    }

    @Transactional
    public StudentDtos.Response changeStatus(UUID id, StudentStatus status, String reason) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        Student student = students.findByIdAndInstitutionIdForUpdate(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        assertStudentInScope(student);
        if (status != StudentStatus.ACTIVE && status != StudentStatus.ON_HOLD) {
            throw new IllegalArgumentException("Graduation, withdrawal, completion, deferment, and transfer must use the lifecycle approval workflow");
        }

        if (student.getStatus() != StudentStatus.ACTIVE && student.getStatus() != StudentStatus.ON_HOLD) {
            throw new IllegalArgumentException("This student's status can only be changed through an approved lifecycle request");
        }
        if (student.getStatus() == StudentStatus.ON_HOLD && status == StudentStatus.ACTIVE) {
            throw new IllegalArgumentException("Reinstatement from a hold requires an approved lifecycle request");
        }
        StudentStatus previousStatus = student.getStatus();
        if (previousStatus != status) {
            student.changeStatus(status);
            recordStatus(student, previousStatus, status, reason.trim(), null, actorId, institutionId);
            auditService.record(actorId, "STATUS_CHANGE", "STUDENT", id.toString(),
                "Student status changed from " + previousStatus + " to " + status);
        }
        return toResponse(student);
    }

    @Transactional(readOnly = true)
    public List<StudentDtos.AccountCandidateResponse> accountCandidates(UUID studentId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = students.findByIdAndInstitutionId(studentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        assertStudentInScope(student);
        if (student.getAccountId() != null) return List.of();
        return userAccounts.findByEmailIgnoreCaseAndInstitutionId(student.getEmail(), institutionId)
            .filter(account -> account.isActive() && account.isEmailVerified())
            .filter(account -> !students.existsByInstitutionIdAndAccountId(institutionId, account.getId()))
            .map(account -> List.of(new StudentDtos.AccountCandidateResponse(account.getId(), account.getEmail(),
                account.getFirstName(), account.getLastName())))
            .orElseGet(List::of);
    }

    @Transactional
    public StudentDtos.AccountLinkResponse linkAccount(UUID studentId, StudentDtos.AccountLinkRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        Student student = students.findByIdAndInstitutionIdForUpdate(studentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        assertStudentInScope(student);
        UserAccount account = userAccounts.findByIdAndInstitutionId(request.accountId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Account not found in this institution"));
        if (student.getAccountId() != null) {
            throw new IllegalArgumentException("Student already has a linked account");
        }
        if (!account.isActive() || !account.isEmailVerified()) {
            throw new IllegalArgumentException("Only active accounts with verified email can be linked");
        }
        if (!student.getEmail().equalsIgnoreCase(account.getEmail())) {
            throw new IllegalArgumentException("Student and account email addresses must match");
        }
        if (students.existsByInstitutionIdAndAccountId(institutionId, account.getId())) {
            throw new IllegalArgumentException("Account is already linked to a student");
        }
        student.linkAccount(account.getId());
        auditService.record(actorId, "LINK_ACCOUNT", "STUDENT", studentId.toString(),
            "Verified account " + account.getId() + " linked. Reason: " + request.reason().trim());
        return new StudentDtos.AccountLinkResponse(studentId, account.getId(), account.getEmail(), "LINKED");
    }

    @Transactional
    public StudentDtos.AccountLinkResponse unlinkAccount(UUID studentId, StudentDtos.AccountUnlinkRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        Student student = students.findByIdAndInstitutionIdForUpdate(studentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        assertStudentInScope(student);
        UUID accountId = student.getAccountId();
        if (accountId == null) throw new IllegalArgumentException("Student has no linked account");
        student.unlinkAccount();
        auditService.record(actorId, "UNLINK_ACCOUNT", "STUDENT", studentId.toString(),
            "Account " + accountId + " unlinked. Reason: " + request.reason().trim());
        return new StudentDtos.AccountLinkResponse(studentId, accountId, student.getEmail(), "UNLINKED");
    }

    @Transactional(readOnly = true)
    public StudentDtos.ProfileResponse profile(UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = students.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        assertStudentInScope(student);
        return toProfileResponse(student);
    }

    @Transactional(readOnly = true)
    public StudentDtos.ProfileResponse ownProfile() {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        Student student = students.findByInstitutionIdAndAccountId(institutionId, actorId)
            .orElseThrow(() -> new AccessDeniedException("Authenticated account is not linked to a student record"));
        return toProfileResponse(student);
    }

    @Transactional
    public StudentDtos.ProfileResponse updateProfile(UUID id, StudentDtos.ProfileRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        Student student = students.findByIdAndInstitutionIdForUpdate(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        assertStudentInScope(student);
        return updateProfile(student, request, actorId);
    }

    @Transactional
    public StudentDtos.ProfileResponse updateOwnProfile(StudentDtos.ProfileRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        Student student = students.findByInstitutionIdAndAccountIdForUpdate(institutionId, actorId)
            .orElseThrow(() -> new AccessDeniedException("Authenticated account is not linked to a student record"));
        return updateProfile(student, request, actorId);
    }

    private StudentDtos.ProfileResponse updateProfile(
        Student student, StudentDtos.ProfileRequest request, UUID actorId) {
        Map<String, Object> before = AuditService.snapshot(
            "phone", student.getPhone(),
            "dateOfBirth", student.getDateOfBirth(),
            "gender", student.getGender(),
            "address", student.getAddress(),
            "nextOfKinName", student.getNextOfKinName(),
            "nextOfKinRelationship", student.getNextOfKinRelationship(),
            "nextOfKinPhone", student.getNextOfKinPhone(),
            "nextOfKinEmail", student.getNextOfKinEmail());
        student.updateProfile(clean(request.phone()), request.dateOfBirth(), clean(request.gender()),
            clean(request.address()), clean(request.nextOfKinName()), clean(request.nextOfKinRelationship()),
            clean(request.nextOfKinPhone()), clean(request.nextOfKinEmail()));
        Map<String, Object> after = AuditService.snapshot(
            "phone", student.getPhone(),
            "dateOfBirth", student.getDateOfBirth(),
            "gender", student.getGender(),
            "address", student.getAddress(),
            "nextOfKinName", student.getNextOfKinName(),
            "nextOfKinRelationship", student.getNextOfKinRelationship(),
            "nextOfKinPhone", student.getNextOfKinPhone(),
            "nextOfKinEmail", student.getNextOfKinEmail());
        auditService.recordChanges(actorId, "UPDATE_PROFILE", "STUDENT", student.getId().toString(),
            "Student contact profile updated", before, after);
        return toProfileResponse(student);
    }

    @Transactional(readOnly = true)
    public List<StudentDtos.StatusHistoryResponse> statusHistory(UUID studentId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = students.findByIdAndInstitutionId(studentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        assertStudentInScope(student);
        return statusHistory.findAllByInstitutionIdAndStudentIdOrderByChangedAtDesc(institutionId, studentId)
            .stream()
            .map(row -> new StudentDtos.StatusHistoryResponse(row.getId(), row.getPreviousStatus(),
                row.getNewStatus(), row.getReason(), row.getLifecycleRequestId(), row.getActorUserId(),
                row.getChangedAt()))
            .toList();
    }

    @Transactional
    public StudentDtos.LifecycleResponse createLifecycleRequest(StudentDtos.LifecycleCreateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        String idempotencyKey = request.idempotencyKey().trim();
        Student student = students.findByStudentNumberIgnoreCaseAndInstitutionId(request.studentNumber().trim(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        assertStudentInScope(student);
        if (request.targetProgrammeId() != null) assertProgrammeInScope(request.targetProgrammeId());
        StudentLifecycleRequest existing = lifecycleRequests
            .findByInstitutionIdAndIdempotencyKey(institutionId, idempotencyKey).orElse(null);
        if (existing != null) {
            validateIdempotentRequest(existing, student, request);
            return lifecycleResponse(existing, institutionId);
        }
        student = students.findByIdAndInstitutionIdForUpdate(student.getId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        existing = lifecycleRequests.findByInstitutionIdAndIdempotencyKey(institutionId, idempotencyKey).orElse(null);
        if (existing != null) {
            validateIdempotentRequest(existing, student, request);
            return lifecycleResponse(existing, institutionId);
        }
        if (lifecycleRequests.existsByInstitutionIdAndStudentIdAndStatus(
            institutionId, student.getId(), StudentLifecycleStatus.PENDING)) {
            throw new IllegalArgumentException("Student already has a pending lifecycle request");
        }
        validateLifecycleRequest(student, request.type(), request.targetProgrammeId(), request.effectiveOn(), institutionId);
        StudentLifecycleRequest row = new StudentLifecycleRequest(student.getId(), request.type(),
            request.targetProgrammeId(), request.effectiveOn(), request.reason().trim(), idempotencyKey, actorId);
        row.assignInstitutionId(institutionId);
        lifecycleRequests.save(row);
        auditService.record(actorId, "REQUEST", "STUDENT_LIFECYCLE", row.getId().toString(),
            "Student lifecycle request submitted: " + request.type());
        return lifecycleResponse(row, institutionId);
    }

    @Transactional(readOnly = true)
    public List<StudentDtos.LifecycleResponse> lifecycleRequests(StudentLifecycleStatus status) {
        UUID institutionId = TenantContext.requireInstitutionId();
        var scopedProgrammes = restrictedProgrammeIds();
        List<StudentLifecycleRequest> rows;
        if (scopedProgrammes.isPresent()) {
            if (scopedProgrammes.get().isEmpty()) return List.of();
            rows = lifecycleRequests.findAllByInstitutionIdAndProgrammeIdInAndStatus(
                institutionId, scopedProgrammes.get(), status);
        } else {
            rows = status == null
                ? lifecycleRequests.findAllByInstitutionIdOrderByRequestedAtDesc(institutionId)
                : lifecycleRequests.findAllByInstitutionIdAndStatusOrderByRequestedAtDesc(institutionId, status);
        }
        Set<UUID> studentIds = rows.stream().map(StudentLifecycleRequest::getStudentId)
            .collect(java.util.stream.Collectors.toSet());
        var studentsById = studentIds.isEmpty() ? java.util.Map.<UUID, Student>of()
            : students.findAllByInstitutionIdAndIdIn(institutionId, studentIds).stream()
                .collect(java.util.stream.Collectors.toMap(Student::getId, student -> student));
        return rows.stream().map(row -> {
            Student student = studentsById.get(row.getStudentId());
            if (student == null) throw new IllegalStateException("Lifecycle request references a missing student");
            return lifecycleResponse(row, student);
        }).toList();
    }

    @Transactional
    public StudentDtos.LifecycleResponse decideLifecycleRequest(UUID id, boolean approved, String decisionNote) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        StudentLifecycleRequest initial = lifecycleRequests.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Lifecycle request not found"));
        Student student = students.findByIdAndInstitutionIdForUpdate(initial.getStudentId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        assertStudentInScope(student);
        StudentLifecycleRequest row = lifecycleRequests.findByIdAndInstitutionIdForUpdate(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Lifecycle request not found"));
        if (row.getStatus() != StudentLifecycleStatus.PENDING) {
            throw new IllegalArgumentException("Lifecycle request has already been reviewed");
        }
        if (row.getRequestedBy().equals(actorId)) {
            throw new IllegalArgumentException("A lifecycle request cannot be approved or rejected by its requester");
        }
        if (!approved && (decisionNote == null || decisionNote.isBlank())) {
            throw new IllegalArgumentException("A reason is required when rejecting a lifecycle request");
        }
        StudentStatus previousStatus = student.getStatus();
        if (approved) {
            if (row.getTargetProgrammeId() != null) assertProgrammeInScope(row.getTargetProgrammeId());
            validateLifecycleRequest(student, row.getRequestType(), row.getTargetProgrammeId(),
                row.getEffectiveOn(), institutionId);
            if (row.getRequestType() == StudentLifecycleType.COMPLETION) {
                if (studentWorkflowService == null) {
                    throw new IllegalStateException("Degree audit is unavailable; student completion cannot be approved");
                }
                var degreeAudit = studentWorkflowService.degreeAudit(student.getId(), false);
                if (!degreeAudit.graduationEligible()) {
                    throw new IllegalArgumentException(
                        "Student completion requires the published curriculum and programme credit requirements to be met");
                }
            }
            applyLifecycleRequest(student, row);
            recordStatus(student, previousStatus, student.getStatus(),
                row.getReason(), row.getId(), actorId, institutionId);
        }
        row.decide(approved, actorId, clean(decisionNote));
        if (approved && row.getRequestType() == StudentLifecycleType.GRADUATION) {
            graduationService.completeApprovedGraduation(student.getId(), row.getId(), actorId);
        }
        auditService.record(actorId, approved ? "APPROVE" : "REJECT", "STUDENT_LIFECYCLE", id.toString(),
            "Student lifecycle request " + (approved ? "approved" : "rejected"));
        queueStudentEmailSafely(institutionId, student,
            (approved ? "Approved: " : "Declined: ") + row.getRequestType().name().replace('_', ' ')
                + " — " + student.getStudentNumber(),
            "Hello " + student.getFirstName() + ",\n\n"
                + "Your " + row.getRequestType().name().toLowerCase().replace('_', ' ')
                + " request (" + student.getStudentNumber() + ") has been "
                + (approved ? "approved" : "rejected") + "."
                + (approved ? " Your current student status is now " + student.getStatus().name().replace('_', ' ') + "." : "")
                + (decisionNote != null && !decisionNote.isBlank() ? "\n\nDecision note: " + decisionNote.trim() : ""));
        return lifecycleResponse(row, institutionId);
    }

    private void validateLifecycleRequest(Student student, StudentLifecycleType type, UUID targetProgrammeId,
                                          LocalDate effectiveOn, UUID institutionId) {
        if (effectiveOn.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Future-effective lifecycle requests are not supported; submit the request when it takes effect");
        }
        if (type == StudentLifecycleType.PROGRAMME_TRANSFER) {
            if (targetProgrammeId == null) {
                throw new IllegalArgumentException("A target programme is required for a programme transfer");
            }
            if (student.getProgrammeId().equals(targetProgrammeId)) {
                throw new IllegalArgumentException("Target programme must differ from the student's current programme");
            }
            programmes.findByIdAndInstitutionId(targetProgrammeId, institutionId)
                .filter(programme -> programme.isActive())
                .orElseThrow(() -> new IllegalArgumentException("Active target programme not found"));
        } else if (targetProgrammeId != null) {
            throw new IllegalArgumentException("A target programme is only allowed for a programme transfer");
        }
        StudentStatus current = student.getStatus();
        boolean allowed = switch (type) {
            case DEFERMENT, LEAVE_OF_ABSENCE, PROGRAMME_TRANSFER, COMPLETION -> current == StudentStatus.ACTIVE;
            case WITHDRAWAL -> current == StudentStatus.ACTIVE || current == StudentStatus.ON_HOLD;
            case REINSTATEMENT -> current == StudentStatus.ON_HOLD || current == StudentStatus.WITHDRAWN;
            case GRADUATION -> current == StudentStatus.GRADUATING;
        };
        if (!allowed) {
            throw new IllegalArgumentException("Lifecycle request is not valid for the student's current status");
        }
        if (requiresNoActiveRegistration(type)) {
            for (var period : periods.findAllByInstitutionIdAndActiveTrue(institutionId)) {
                boolean hasRegistration = registrations.findByInstitutionIdAndStudentIdAndAcademicPeriodId(
                    institutionId, student.getId(), period.getId()).stream()
                    .anyMatch(registration -> registration.getStatus() != RegistrationStatus.DROPPED);
                if (hasRegistration) {
                    throw new IllegalArgumentException("Student has active course registrations; resolve them before this lifecycle action");
                }
            }
        }
    }

    private boolean requiresNoActiveRegistration(StudentLifecycleType type) {
        return type != StudentLifecycleType.REINSTATEMENT;
    }

    private void applyLifecycleRequest(Student student, StudentLifecycleRequest request) {
        switch (request.getRequestType()) {
            case DEFERMENT, LEAVE_OF_ABSENCE -> student.changeStatus(StudentStatus.ON_HOLD);
            case PROGRAMME_TRANSFER -> student.changeProgramme(request.getTargetProgrammeId());
            case WITHDRAWAL -> student.changeStatus(StudentStatus.WITHDRAWN);
            case REINSTATEMENT -> student.changeStatus(StudentStatus.ACTIVE);
            case COMPLETION -> student.changeStatus(StudentStatus.GRADUATING);
            case GRADUATION -> student.changeStatus(StudentStatus.GRADUATED);
        }
    }

    private boolean same(UUID left, UUID right) {
        return left == null ? right == null : left.equals(right);
    }

    private void validateIdempotentRequest(StudentLifecycleRequest existing, Student student,
                                            StudentDtos.LifecycleCreateRequest request) {
        if (!existing.getStudentId().equals(student.getId()) || existing.getRequestType() != request.type()
            || !same(existing.getTargetProgrammeId(), request.targetProgrammeId())
            || !existing.getEffectiveOn().equals(request.effectiveOn())
            || !existing.getReason().equals(request.reason().trim())) {
            throw new IllegalArgumentException("Idempotency key was already used with different lifecycle request details");
        }
    }

    private void recordStatus(Student student, StudentStatus previousStatus, StudentStatus newStatus,
                              String reason, UUID lifecycleRequestId, UUID actorId, UUID institutionId) {
        StudentStatusHistory row = new StudentStatusHistory(student.getId(), previousStatus, newStatus,
            reason, lifecycleRequestId, actorId);
        row.assignInstitutionId(institutionId);
        statusHistory.save(row);
    }

    private StudentDtos.LifecycleResponse lifecycleResponse(StudentLifecycleRequest row, UUID institutionId) {
        Student student = students.findByIdAndInstitutionId(row.getStudentId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Lifecycle request references a missing student"));
        return lifecycleResponse(row, student);
    }

    private StudentDtos.LifecycleResponse lifecycleResponse(StudentLifecycleRequest row, Student student) {
        return new StudentDtos.LifecycleResponse(row.getId(), student.getId(), student.getStudentNumber(),
            student.getFirstName() + " " + student.getLastName(), row.getRequestType(), row.getTargetProgrammeId(),
            row.getEffectiveOn(), row.getReason(), row.getStatus(), row.getRequestedAt(), row.getRequestedBy(),
            row.getReviewedAt(), row.getReviewedBy(), row.getDecisionNote());
    }

    private java.util.Optional<Set<UUID>> restrictedProgrammeIds() {
        return scopeService == null
            ? java.util.Optional.empty()
            : scopeService.scopedProgrammeIdsIfRestricted();
    }

    private void assertProgrammeInScope(UUID programmeId) {
        if (scopeService != null) scopeService.assertCanAccessProgramme(programmeId);
    }

    private void assertStudentInScope(Student student) {
        assertProgrammeInScope(student.getProgrammeId());
    }

    private StudentDtos.ProfileResponse toProfileResponse(Student student) {
        return new StudentDtos.ProfileResponse(student.getId(), student.getStudentNumber(), student.getFirstName(),
            student.getLastName(), student.getEmail(), student.getPhone(), student.getDateOfBirth(), student.getGender(),
            student.getAddress(), student.getNextOfKinName(), student.getNextOfKinRelationship(),
            student.getNextOfKinPhone(), student.getNextOfKinEmail());
    }

    private StudentDtos.Response toResponse(Student student) {
        return new StudentDtos.Response(student.getId(), student.getStudentNumber(), student.getFirstName(),
            student.getLastName(), student.getEmail(), student.getProgrammeId(), student.getCampusId(), student.getAdmissionYear(),
            student.getStatus(), student.getAccountId() != null);
    }

    private void queueStudentEmailSafely(UUID institutionId, Student student, String subject, String body) {
        if (notifications == null || student == null || student.getEmail() == null || student.getEmail().isBlank()) return;
        try {
            notifications.queueSystemEmail(institutionId, student.getAccountId(), student.getEmail(), subject, body);
        } catch (RuntimeException ignored) {
            // Email queueing must not block governed student lifecycle transitions.
        }
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private UUID actorId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TenantUserDetails user) {
            return user.getUserId();
        }
        throw new IllegalStateException("Authenticated student-services actor is required");
    }
}
