package com.server.TIMS.identity.application;

import com.server.TIMS.academic.domain.AcademicPeriod;
import com.server.TIMS.academic.domain.AcademicUnit;
import com.server.TIMS.academic.domain.CourseUnit;
import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.AcademicUnitRepository;
import com.server.TIMS.academic.repository.CourseUnitRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.api.StaffDtos;
import com.server.TIMS.identity.api.StaffLeadershipDtos;
import com.server.TIMS.identity.domain.ContractStatus;
import com.server.TIMS.identity.domain.LeaveRequestStatus;
import com.server.TIMS.identity.domain.QualificationStatus;
import com.server.TIMS.identity.domain.StaffContract;
import com.server.TIMS.identity.domain.StaffEmploymentStatus;
import com.server.TIMS.identity.domain.StaffLeaveBalance;
import com.server.TIMS.identity.domain.StaffLeaveRequest;
import com.server.TIMS.identity.domain.StaffProfile;
import com.server.TIMS.identity.domain.StaffQualification;
import com.server.TIMS.identity.domain.StaffRoleHistory;
import com.server.TIMS.identity.domain.StaffWorkloadAssignment;
import com.server.TIMS.identity.repository.StaffContractRepository;
import com.server.TIMS.identity.repository.StaffLeaveBalanceRepository;
import com.server.TIMS.identity.repository.StaffLeaveRequestRepository;
import com.server.TIMS.identity.repository.StaffProfileRepository;
import com.server.TIMS.identity.repository.StaffQualificationRepository;
import com.server.TIMS.identity.repository.StaffRoleHistoryRepository;
import com.server.TIMS.identity.repository.StaffWorkloadAssignmentRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.teaching.domain.CourseOffering;
import com.server.TIMS.teaching.repository.CourseOfferingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class StaffHrService {
    private final StaffService staff;
    private final StaffProfileRepository profiles;
    private final StaffContractRepository contracts;
    private final StaffQualificationRepository qualifications;
    private final StaffLeaveBalanceRepository leaveBalances;
    private final StaffLeaveRequestRepository leaveRequests;
    private final StaffWorkloadAssignmentRepository workloads;
    private final StaffRoleHistoryRepository roleHistory;
    private final StaffLeadershipService leadership;
    private final AcademicUnitRepository academicUnits;
    private final CourseUnitRepository courses;
    private final AcademicPeriodRepository periods;
    private final CourseOfferingRepository offerings;
    private final AccountSecurityService accountSecurity;
    private final AuditService audit;

    public StaffHrService(StaffService staff, StaffProfileRepository profiles,
                          StaffContractRepository contracts, StaffQualificationRepository qualifications,
                          StaffLeaveBalanceRepository leaveBalances, StaffLeaveRequestRepository leaveRequests,
                          StaffWorkloadAssignmentRepository workloads, StaffRoleHistoryRepository roleHistory,
                          StaffLeadershipService leadership,
                          AcademicUnitRepository academicUnits, CourseUnitRepository courses,
                          AcademicPeriodRepository periods, CourseOfferingRepository offerings,
                          AccountSecurityService accountSecurity, AuditService audit) {
        this.staff = staff;
        this.profiles = profiles;
        this.contracts = contracts;
        this.qualifications = qualifications;
        this.leaveBalances = leaveBalances;
        this.leaveRequests = leaveRequests;
        this.workloads = workloads;
        this.roleHistory = roleHistory;
        this.leadership = leadership;
        this.academicUnits = academicUnits;
        this.courses = courses;
        this.periods = periods;
        this.offerings = offerings;
        this.accountSecurity = accountSecurity;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public StaffDtos.DetailResponse detail(UUID accountId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        StaffDtos.Response profile = staff.profile(accountId);
        return new StaffDtos.DetailResponse(profile,
            contracts.findAllByInstitutionIdAndAccountIdOrderByStartsOnDesc(institutionId, accountId)
                .stream().map(this::contractResponse).toList(),
            qualifications.findAllByInstitutionIdAndAccountIdOrderByCreatedAtDesc(institutionId, accountId)
                .stream().map(this::qualificationResponse).toList(),
            leaveBalances.findAllByInstitutionIdAndAccountIdOrderByLeaveYearDesc(institutionId, accountId)
                .stream().map(row -> leaveBalanceResponse(row, institutionId)).toList(),
            leaveRequests.findAllByInstitutionIdAndAccountIdOrderByRequestedAtDesc(institutionId, accountId)
                .stream().map(this::leaveRequestResponse).toList(),
            workloads.findAllByInstitutionIdAndAccountIdOrderByStartsOnDesc(institutionId, accountId)
                .stream().map(row -> workloadResponse(row, institutionId)).toList(),
            offerings.findAllByInstitutionIdAndAssignedStaffId(institutionId, accountId)
                .stream().map(row -> courseAssignmentResponse(row, institutionId)).toList(),
            staff.statusHistory(accountId),
            roleHistory.findAllByInstitutionIdAndAccountIdOrderByChangedAtDesc(institutionId, accountId)
                .stream().map(this::roleHistoryResponse).toList(),
            leadership.list(accountId),
            workloadSummary(institutionId, accountId));
    }

    @Transactional
    public StaffLeadershipDtos.Response appoint(UUID accountId, StaffLeadershipDtos.CreateRequest request) {
        return leadership.appoint(accountId, request);
    }

    @Transactional
    public StaffLeadershipDtos.Response endAppointment(UUID accountId, UUID appointmentId,
                                                        StaffLeadershipDtos.EndRequest request) {
        return leadership.end(accountId, appointmentId, request);
    }

    @Transactional(readOnly = true)
    public List<StaffLeadershipDtos.CampusOption> leadershipCampuses() {
        return leadership.campuses();
    }

    @Transactional
    public StaffDtos.ContractResponse addContract(UUID accountId, StaffDtos.ContractRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        requireStaff(accountId, institutionId);
        if (request.endsOn() != null && request.endsOn().isBefore(request.startsOn())) {
            throw new IllegalArgumentException("Contract end date cannot be before its start date");
        }
        StaffContract contract = new StaffContract(accountId, request.contractType().trim().toUpperCase(),
            request.reference().trim(), request.startsOn(), request.endsOn(), clean(request.notes()), actorId);
        contract.assignInstitutionId(institutionId);
        contracts.save(contract);
        audit.record(actorId, "CREATE_CONTRACT", "STAFF_CONTRACT", contract.getId().toString(),
            "Employment contract added for staff account " + accountId);
        return contractResponse(contract);
    }

    @Transactional
    public StaffDtos.ContractResponse closeContract(UUID contractId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        StaffContract contract = contracts.findByIdAndInstitutionId(contractId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff contract not found"));
        if (contract.getStatus() != ContractStatus.ACTIVE) {
            throw new IllegalArgumentException("Only active contracts can be closed");
        }
        contract.close();
        audit.record(actorId, "CLOSE_CONTRACT", "STAFF_CONTRACT", contractId.toString(),
            "Employment contract closed");
        return contractResponse(contract);
    }

    @Transactional
    public StaffDtos.QualificationResponse addQualification(UUID accountId, StaffDtos.QualificationRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        requireStaff(accountId, institutionId);
        validateQualificationDates(request);
        StaffQualification qualification = new StaffQualification(accountId, request.credential().trim(),
            request.awardingBody().trim(), clean(request.credentialReference()), request.awardedOn(),
            request.expiresOn(), actorId);
        qualification.assignInstitutionId(institutionId);
        qualifications.save(qualification);
        audit.record(actorId, "ADD_CREDENTIAL", "STAFF_QUALIFICATION", qualification.getId().toString(),
            "Qualification added for verification");
        return qualificationResponse(qualification);
    }

    @Transactional
    public StaffDtos.QualificationResponse updateQualification(
        UUID accountId, UUID qualificationId, StaffDtos.QualificationRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        requireStaff(accountId, institutionId);
        validateQualificationDates(request);
        StaffQualification qualification = qualifications.findByIdAndInstitutionIdForUpdate(qualificationId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff qualification not found"));
        if (!qualification.getAccountId().equals(accountId)) {
            throw new IllegalArgumentException("Staff qualification does not belong to this staff account");
        }
        qualification.updateDetails(request.credential().trim(), request.awardingBody().trim(),
            clean(request.credentialReference()), request.awardedOn(), request.expiresOn());
        audit.record(actorId, "UPDATE_CREDENTIAL", "STAFF_QUALIFICATION", qualificationId.toString(),
            "Pending qualification details updated");
        return qualificationResponse(qualification);
    }

    @Transactional
    public StaffDtos.QualificationResponse decideQualification(
        UUID qualificationId, StaffDtos.QualificationDecisionRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        StaffQualification qualification = qualifications.findByIdAndInstitutionIdForUpdate(qualificationId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff qualification not found"));
        if (qualification.getVerificationStatus() != QualificationStatus.PENDING) {
            throw new IllegalArgumentException("Only pending credentials can be reviewed");
        }

        if (request.status() == QualificationStatus.REJECTED
            && (request.note() == null || request.note().isBlank())) {
            throw new IllegalArgumentException("A reason is required when rejecting a credential");
        }
        qualification.verify(request.status(), clean(request.note()), actorId);
        audit.record(actorId, request.status().name() + "_CREDENTIAL", "STAFF_QUALIFICATION",
            qualificationId.toString(), clean(request.note()) == null ? "Credential verification decision recorded" : request.note().trim());
        return qualificationResponse(qualification);
    }

    private void validateQualificationDates(StaffDtos.QualificationRequest request) {
        if (request.awardedOn() != null && request.expiresOn() != null
            && request.expiresOn().isBefore(request.awardedOn())) {
            throw new IllegalArgumentException("Credential expiry cannot be before its award date");
        }
    }

    @Transactional
    public StaffDtos.LeaveBalanceResponse setLeaveBalance(UUID accountId, StaffDtos.LeaveBalanceRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        profiles.findByAccountIdAndInstitutionIdForUpdate(accountId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff profile not found"));
        var existingBalance = leaveBalances.findByInstitutionIdAndAccountIdAndLeaveYearForUpdate(
            institutionId, accountId, request.leaveYear());
        StaffLeaveBalance balance = existingBalance.orElseGet(() -> {
                StaffLeaveBalance created = new StaffLeaveBalance(accountId, request.leaveYear(),
                    request.annualAllowanceDays(), request.carryOverDays(), actorId);
                created.assignInstitutionId(institutionId);
                return created;
            });
        if (existingBalance.isPresent()) {
            balance.update(request.annualAllowanceDays(), request.carryOverDays(), actorId);
        }
        BigDecimal used = approvedLeaveDays(accountId, request.leaveYear(), institutionId);
        BigDecimal total = request.annualAllowanceDays().add(request.carryOverDays());
        if (used.compareTo(total) > 0) {
            throw new IllegalArgumentException("Leave allowance cannot be lower than days already approved");
        }
        leaveBalances.save(balance);
        audit.record(actorId, "UPDATE_LEAVE_BALANCE", "STAFF_LEAVE_BALANCE", accountId.toString(),
            "Leave balance updated for " + request.leaveYear());
        return leaveBalanceResponse(balance, institutionId);
    }

    @Transactional
    public StaffDtos.LeaveRequestResponse createLeaveRequest(
        UUID accountId, StaffDtos.LeaveRequestCreate request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        StaffProfile profile = profiles.findByAccountIdAndInstitutionIdForUpdate(accountId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff profile not found"));
        if (profile.getEmploymentStatus() == StaffEmploymentStatus.TERMINATED) {
            throw new IllegalArgumentException("Leave cannot be requested for terminated staff");
        }
        validateLeaveDates(request.startsOn(), request.endsOn(), request.requestedDays());
        List<StaffLeaveRequest> existing = leaveRequests
            .findAllByInstitutionIdAndAccountIdOrderByRequestedAtDesc(institutionId, accountId);
        boolean overlaps = existing.stream().anyMatch(row ->
            (row.getStatus() == LeaveRequestStatus.PENDING || row.getStatus() == LeaveRequestStatus.APPROVED)
                && !row.getEndsOn().isBefore(request.startsOn()) && !row.getStartsOn().isAfter(request.endsOn()));
        if (overlaps) throw new IllegalArgumentException("Leave request overlaps an existing pending or approved request");
        StaffLeaveRequest leaveRequest = new StaffLeaveRequest(accountId, request.leaveType().trim().toUpperCase(),
            request.startsOn(), request.endsOn(), request.requestedDays(), request.reason().trim(), actorId);
        leaveRequest.assignInstitutionId(institutionId);
        leaveRequests.save(leaveRequest);
        audit.record(actorId, "CREATE_LEAVE_REQUEST", "STAFF_LEAVE_REQUEST", leaveRequest.getId().toString(),
            "Leave request submitted for " + accountId);
        if (approvalEngine != null) {
            approvalEngine.submitIfConfigured("STAFF_LEAVE", "STAFF_LEAVE_REQUEST",
                leaveRequest.getId().toString(), profile.getPrimaryAcademicUnitId(),
                "Leave request (" + leaveRequest.getLeaveType() + ")",
                leaveRequest.getReason());
        }
        return leaveRequestResponse(leaveRequest);
    }

    private com.server.TIMS.governance.application.ApprovalEngineService approvalEngine;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setApprovalEngine(com.server.TIMS.governance.application.ApprovalEngineService approvalEngine) {
        this.approvalEngine = approvalEngine;
    }

    @Transactional
    public StaffDtos.LeaveRequestResponse decideLeaveRequest(
        UUID requestId, StaffDtos.LeaveDecisionRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        StaffLeaveRequest leaveRequest = leaveRequests.findByIdAndInstitutionIdForUpdate(requestId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff leave request not found"));
        StaffProfile profile = profiles.findByAccountIdAndInstitutionIdForUpdate(
                leaveRequest.getAccountId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff profile not found"));
        if (leaveRequest.getStatus() != LeaveRequestStatus.PENDING) {
            throw new IllegalArgumentException("Only pending leave requests can be decided");
        }
        if (request.status() == LeaveRequestStatus.PENDING) {
            throw new IllegalArgumentException("Leave decision must be approved or rejected");
        }
        if (leaveRequest.getRequestedBy().equals(actorId)) {
            throw new IllegalArgumentException("A leave request cannot be approved by its requester");
        }
        if (approvalEngine != null) {
            var progress = approvalEngine.advanceConfiguredWorkflow(
                "STAFF_LEAVE", "STAFF_LEAVE_REQUEST", requestId,
                request.status() == LeaveRequestStatus.APPROVED ? "APPROVE" : "REJECT",
                request.decisionNote().trim());
            if (progress.isPresent()) {
                if ("PENDING".equals(progress.get().status())) {
                    return leaveRequestResponse(leaveRequest);
                }
                if (!request.status().name().equals(progress.get().status())) {
                    throw new IllegalArgumentException("Decision does not match the completed approval workflow");
                }
            } else {
                requireDecisionAuthority("staff:write");
            }
        } else {
            requireDecisionAuthority("staff:write");
        }
        if (request.status() == LeaveRequestStatus.APPROVED) {
            if (profile.getEmploymentStatus() == StaffEmploymentStatus.TERMINATED) {
                throw new IllegalArgumentException("Leave cannot be approved for terminated staff");
            }
            int leaveYear = leaveRequest.getStartsOn().getYear();
            StaffLeaveBalance balance = leaveBalances.findByInstitutionIdAndAccountIdAndLeaveYearForUpdate(
                    institutionId, leaveRequest.getAccountId(), leaveYear)
                .orElseThrow(() -> new IllegalArgumentException("Configure a leave balance before approving this request"));
            BigDecimal available = balance.getAnnualAllowanceDays().add(balance.getCarryOverDays())
                .subtract(approvedLeaveDays(leaveRequest.getAccountId(), leaveYear, institutionId));
            if (leaveRequest.getRequestedDays().compareTo(available) > 0) {
                throw new IllegalArgumentException("Leave request exceeds the available balance");
            }
        }
        leaveRequest.decide(request.status(), request.decisionNote().trim(), actorId);
        audit.record(actorId, request.status().name() + "_LEAVE", "STAFF_LEAVE_REQUEST",
            requestId.toString(), request.decisionNote().trim());
        return leaveRequestResponse(leaveRequest);
    }

    private void requireDecisionAuthority(String authority) {
        if (!hasAuthority(authority)) {
            throw new org.springframework.security.access.AccessDeniedException(
                "The configured approval workflow is unavailable and a module approver authority is required");
        }
    }

    private boolean hasAuthority(String authority) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
            .anyMatch(granted -> authority.equals(granted.getAuthority()));
    }

    @Transactional(readOnly = true)
    public List<StaffDtos.LeaveRequestResponse> pendingLeaveRequests() {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<StaffLeaveRequest> pending = leaveRequests.findAllByInstitutionIdAndStatusOrderByRequestedAtAsc(
            institutionId, LeaveRequestStatus.PENDING);
        if (hasAuthority("staff:write")) {
            return pending.stream().map(this::leaveRequestResponse).toList();
        }
        if (approvalEngine == null || !hasAuthority("approval:act")) {
            return List.of();
        }
        UUID actorId = actorId();
        Set<String> assignedRequestIds = approvalEngine.listInstances("PENDING").stream()
            .filter(instance -> "STAFF_LEAVE_REQUEST".equalsIgnoreCase(instance.entityType()))
            .filter(instance -> !actorId.equals(instance.requestedBy()))
            .map(com.server.TIMS.governance.api.GovernanceDtos.ApprovalInstanceResponse::entityId)
            .collect(java.util.stream.Collectors.toSet());
        return pending.stream()
            .filter(request -> assignedRequestIds.contains(request.getId().toString()))
            .map(this::leaveRequestResponse)
            .toList();
    }

    @Transactional
    public StaffDtos.WorkloadResponse addWorkload(UUID accountId, StaffDtos.WorkloadRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        requireStaff(accountId, institutionId);
        if ((request.academicUnitId() == null) == (request.courseUnitId() == null)) {
            throw new IllegalArgumentException("Select exactly one academic unit or course");
        }
        if (request.endsOn() != null && request.endsOn().isBefore(request.startsOn())) {
            throw new IllegalArgumentException("Workload end date cannot be before its start date");
        }
        if (request.academicUnitId() != null) {
            requireAcademicUnit(request.academicUnitId(), institutionId);
        } else {
            requireCourse(request.courseUnitId(), institutionId);
        }
        if (request.academicPeriodId() != null) {
            periods.findByIdAndInstitutionId(request.academicPeriodId(), institutionId)
                .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        }
        StaffWorkloadAssignment assignment = new StaffWorkloadAssignment(accountId,
            request.assignmentTitle().trim(), request.academicUnitId(), request.courseUnitId(),
            request.academicPeriodId(), request.workloadHours(), request.startsOn(), request.endsOn(), actorId);
        assignment.assignInstitutionId(institutionId);
        workloads.save(assignment);
        audit.record(actorId, "ASSIGN_WORKLOAD", "STAFF_WORKLOAD", assignment.getId().toString(),
            "Staff assigned to " + (request.academicUnitId() == null ? "course " + request.courseUnitId()
                : "academic unit " + request.academicUnitId()));
        return workloadResponse(assignment, institutionId);
    }

    @Transactional
    public StaffDtos.WorkloadResponse endWorkload(UUID assignmentId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        StaffWorkloadAssignment assignment = workloads.findByIdAndInstitutionId(assignmentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff workload assignment not found"));
        if (!assignment.isActive()) throw new IllegalArgumentException("Workload assignment is already inactive");
        assignment.close();
        audit.record(actorId, "END_WORKLOAD", "STAFF_WORKLOAD", assignmentId.toString(),
            "Staff workload assignment ended");
        return workloadResponse(assignment, institutionId);
    }

    @Transactional
    public void resendInvitation(UUID accountId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        requireStaff(accountId, institutionId);
        accountSecurity.resendStaffInvitation(accountId, actorId());
    }

    private StaffDtos.ContractResponse contractResponse(StaffContract row) {
        ContractStatus status = row.getStatus() == ContractStatus.ACTIVE && row.getEndsOn() != null
            && row.getEndsOn().isBefore(LocalDate.now()) ? ContractStatus.EXPIRED : row.getStatus();
        return new StaffDtos.ContractResponse(row.getId(), row.getContractType(), row.getReference(),
            row.getStartsOn(), row.getEndsOn(), status, row.getNotes(), row.getCreatedBy(), row.getCreatedAt());
    }

    private StaffDtos.QualificationResponse qualificationResponse(StaffQualification row) {
        return new StaffDtos.QualificationResponse(row.getId(), row.getCredential(), row.getAwardingBody(),
            row.getCredentialReference(), row.getAwardedOn(), row.getExpiresOn(), row.getVerificationStatus(),
            row.getVerificationNote(), row.getVerifiedBy(), row.getVerifiedAt(), row.getCreatedBy(), row.getCreatedAt());
    }

    private StaffDtos.LeaveBalanceResponse leaveBalanceResponse(StaffLeaveBalance row, UUID institutionId) {
        BigDecimal used = approvedLeaveDays(row.getAccountId(), row.getLeaveYear(), institutionId);
        BigDecimal available = row.getAnnualAllowanceDays().add(row.getCarryOverDays()).subtract(used);
        return new StaffDtos.LeaveBalanceResponse(row.getId(), row.getLeaveYear(), row.getAnnualAllowanceDays(),
            row.getCarryOverDays(), used, available, row.getUpdatedBy(), row.getUpdatedAt());
    }

    private StaffDtos.LeaveRequestResponse leaveRequestResponse(StaffLeaveRequest row) {
        StaffDtos.Response profile = staff.profile(row.getAccountId());
        return new StaffDtos.LeaveRequestResponse(row.getId(), row.getAccountId(), profile.employeeNumber(),
            profile.firstName(), profile.lastName(), row.getLeaveType(), row.getStartsOn(), row.getEndsOn(),
            row.getRequestedDays(), row.getReason(), row.getStatus(), row.getDecisionNote(),
            row.getRequestedBy(), row.getDecidedBy(), row.getRequestedAt(), row.getDecidedAt());
    }

    private StaffDtos.WorkloadResponse workloadResponse(StaffWorkloadAssignment row, UUID institutionId) {
        AcademicUnit unit = row.getAcademicUnitId() == null ? null
            : academicUnits.findByIdAndInstitutionId(row.getAcademicUnitId(), institutionId).orElse(null);
        CourseUnit course = row.getCourseUnitId() == null ? null
            : courses.findByIdAndInstitutionId(row.getCourseUnitId(), institutionId).orElse(null);
        return new StaffDtos.WorkloadResponse(row.getId(), row.getAssignmentTitle(), row.getAcademicUnitId(),
            unit == null ? null : unit.getName(), row.getCourseUnitId(), course == null ? null : course.getCode(),
            course == null ? null : course.getTitle(), row.getAcademicPeriodId(), row.getWorkloadHours(),
            row.getStartsOn(), row.getEndsOn(), row.isActive(), row.getAssignedBy(), row.getCreatedAt());
    }

    private StaffDtos.CourseAssignmentResponse courseAssignmentResponse(CourseOffering row, UUID institutionId) {
        CourseUnit course = courses.findByIdAndInstitutionId(row.getCourseUnitId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Course offering references a missing course"));
        return new StaffDtos.CourseAssignmentResponse(row.getId(), course.getId(), course.getCode(),
            course.getTitle(), row.getAcademicPeriodId(), row.getProgrammeId(), row.getCohort(), row.isActive());
    }

    private StaffDtos.RoleHistoryResponse roleHistoryResponse(StaffRoleHistory row) {
        return new StaffDtos.RoleHistoryResponse(row.getId(), splitRoles(row.getPreviousRoles()),
            splitRoles(row.getNewRoles()), row.getReason(), row.getActorUserId(), row.getChangedAt());
    }

    private List<String> splitRoles(String roles) {
        return roles == null || roles.isBlank() ? List.of() : List.of(roles.split(","));
    }

    private BigDecimal approvedLeaveDays(UUID accountId, int year, UUID institutionId) {
        return leaveRequests.findAllByInstitutionIdAndAccountIdOrderByRequestedAtDesc(institutionId, accountId)
            .stream().filter(row -> row.getStatus() == LeaveRequestStatus.APPROVED
                && row.getStartsOn().getYear() == year)
            .map(StaffLeaveRequest::getRequestedDays).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private StaffDtos.WorkloadSummary workloadSummary(UUID institutionId, UUID accountId) {
        LocalDate asOf = LocalDate.now();
        List<StaffWorkloadAssignment> assignments =
            workloads.findAllByInstitutionIdAndAccountIdOrderByStartsOnDesc(institutionId, accountId);
        BigDecimal plannedTeachingHours = assignments.stream()
            .filter(StaffWorkloadAssignment::isActive)
            .filter(row -> !row.getStartsOn().isAfter(asOf)
                && (row.getEndsOn() == null || !row.getEndsOn().isBefore(asOf)))
            .filter(row -> row.getCourseUnitId() != null)
            .map(StaffWorkloadAssignment::getWorkloadHours)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal plannedServiceHours = assignments.stream()
            .filter(StaffWorkloadAssignment::isActive)
            .filter(row -> !row.getStartsOn().isAfter(asOf)
                && (row.getEndsOn() == null || !row.getEndsOn().isBefore(asOf)))
            .filter(row -> row.getAcademicUnitId() != null)
            .map(StaffWorkloadAssignment::getWorkloadHours)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        long activeCourseOfferings = offerings.findAllByInstitutionIdAndAssignedStaffId(institutionId, accountId)
            .stream().filter(CourseOffering::isActive).count();
        return new StaffDtos.WorkloadSummary(plannedTeachingHours, plannedServiceHours,
            plannedTeachingHours.add(plannedServiceHours), activeCourseOfferings);
    }

    private void validateLeaveDates(LocalDate startsOn, LocalDate endsOn, BigDecimal days) {
        if (endsOn.isBefore(startsOn)) throw new IllegalArgumentException("Leave end date cannot be before its start date");
        if (startsOn.getYear() != endsOn.getYear()) {
            throw new IllegalArgumentException("A leave request must fall within a single calendar year");
        }
        if (days.signum() <= 0) throw new IllegalArgumentException("Requested leave days must be greater than zero");
    }

    private StaffProfile requireStaff(UUID accountId, UUID institutionId) {
        return profiles.findByAccountIdAndInstitutionId(accountId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff profile not found"));
    }

    private AcademicUnit requireAcademicUnit(UUID unitId, UUID institutionId) {
        return academicUnits.findByIdAndInstitutionId(unitId, institutionId)
            .filter(AcademicUnit::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Active academic unit not found"));
    }

    private CourseUnit requireCourse(UUID courseId, UUID institutionId) {
        return courses.findByIdAndInstitutionId(courseId, institutionId)
            .filter(CourseUnit::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Active course not found"));
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private UUID actorId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TenantUserDetails user) {
            if (!TenantContext.requireInstitutionId().equals(user.getInstitutionId())) {
                throw new IllegalStateException("Authenticated user does not belong to the current institution");
            }
            return user.getUserId();
        }
        throw new IllegalStateException("Authenticated staff administrator is required");
    }
}
