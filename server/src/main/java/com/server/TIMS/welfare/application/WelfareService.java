package com.server.TIMS.welfare.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.StaffEmploymentStatus;
import com.server.TIMS.identity.domain.StaffProfile;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.StaffProfileRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.application.CurrentStudentProvider;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentStatus;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.welfare.api.WelfareDtos;
import com.server.TIMS.welfare.domain.WelfareAppointment;
import com.server.TIMS.welfare.domain.WelfareAppointmentStatus;
import com.server.TIMS.welfare.domain.WelfareCase;
import com.server.TIMS.welfare.domain.WelfareCaseCategory;
import com.server.TIMS.welfare.domain.WelfareCaseStatus;
import com.server.TIMS.welfare.domain.WelfareFollowUp;
import com.server.TIMS.welfare.domain.WelfareFollowUpStatus;
import com.server.TIMS.welfare.domain.WelfarePriority;
import com.server.TIMS.welfare.domain.WelfareReferral;
import com.server.TIMS.welfare.domain.WelfareReferralStatus;
import com.server.TIMS.welfare.repository.WelfareAppointmentRepository;
import com.server.TIMS.welfare.repository.WelfareCaseRepository;
import com.server.TIMS.welfare.repository.WelfareFollowUpRepository;
import com.server.TIMS.welfare.repository.WelfareReferralRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

@Service
public class WelfareService {
    private static final String ENCRYPTED_PREFIX = "enc:v1:";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final WelfareCaseRepository cases;
    private final WelfareAppointmentRepository appointments;
    private final WelfareReferralRepository referrals;
    private final WelfareFollowUpRepository followUps;
    private final StudentRepository students;
    private final StaffProfileRepository staffProfiles;
    private final UserAccountRepository accounts;
    private final CurrentStudentProvider currentStudent;
    private final AuditService audit;

    @Value("${tims.welfare.encryption-key:}")
    private String welfareEncryptionKey;

    @Value("${tims.welfare.escalation-sla-hours:48}")
    private int escalationSlaHours;

    public WelfareService(WelfareCaseRepository cases, WelfareAppointmentRepository appointments,
                          WelfareReferralRepository referrals, WelfareFollowUpRepository followUps,
                          StudentRepository students, StaffProfileRepository staffProfiles,
                          UserAccountRepository accounts, CurrentStudentProvider currentStudent,
                          AuditService audit) {
        this.cases = cases;
        this.appointments = appointments;
        this.referrals = referrals;
        this.followUps = followUps;
        this.students = students;
        this.staffProfiles = staffProfiles;
        this.accounts = accounts;
        this.currentStudent = currentStudent;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public WelfareDtos.OverviewResponse overview() {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<WelfareCase> visible = visibleCases(institutionId);
        List<UUID> caseIds = visible.stream().map(WelfareCase::getId).toList();
        if (caseIds.isEmpty()) return new WelfareDtos.OverviewResponse(0, 0, 0, 0, 0);
        List<WelfareAppointment> appointmentRows =
            appointments.findAllByInstitutionIdAndCaseIdInOrderByStartsAtDesc(institutionId, caseIds);
        List<WelfareReferral> referralRows =
            referrals.findAllByInstitutionIdAndCaseIdInOrderByCreatedAtDesc(institutionId, caseIds);
        List<WelfareFollowUp> followUpRows =
            followUps.findAllByInstitutionIdAndCaseIdInOrderByDueOnAsc(institutionId, caseIds);
        long openCases = visible.stream().filter(row -> row.getStatus() != WelfareCaseStatus.CLOSED
            && row.getStatus() != WelfareCaseStatus.RESOLVED).count();
        long urgentCases = visible.stream().filter(row -> row.getPriority() == WelfarePriority.URGENT
            && row.getStatus() != WelfareCaseStatus.CLOSED && row.getStatus() != WelfareCaseStatus.RESOLVED).count();
        long upcoming = appointmentRows.stream().filter(row -> row.getStartsAt().isAfter(Instant.now()))
            .filter(row -> row.getStatus() == WelfareAppointmentStatus.REQUESTED
                || row.getStatus() == WelfareAppointmentStatus.CONFIRMED).count();
        long pendingReferrals = referralRows.stream().filter(row -> row.getStatus() == WelfareReferralStatus.PENDING
            || row.getStatus() == WelfareReferralStatus.ACCEPTED).count();
        long openFollowUps = followUpRows.stream().filter(row -> row.getStatus() == WelfareFollowUpStatus.OPEN).count();
        return new WelfareDtos.OverviewResponse(openCases, urgentCases, upcoming, pendingReferrals, openFollowUps);
    }

    @Transactional(readOnly = true)
    public List<WelfareDtos.StaffOption> staffOptions() {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<StaffProfile> profiles = staffProfiles
            .findAllByInstitutionIdAndEmploymentStatusOrderByEmployeeNumberAsc(
                institutionId, StaffEmploymentStatus.ACTIVE);
        if (profiles.isEmpty()) return List.of();
        return accounts.findAllByInstitutionIdAndIdIn(institutionId,
                profiles.stream().map(StaffProfile::getAccountId).toList())
            .stream().filter(UserAccount::isActive)
            .map(account -> {
                StaffProfile profile = profiles.stream()
                    .filter(row -> row.getAccountId().equals(account.getId())).findFirst()
                    .orElseThrow(() -> new IllegalStateException("Active staff profile was not mapped"));
                return new WelfareDtos.StaffOption(account.getId(), profile.getEmployeeNumber(),
                    account.getFirstName() + " " + account.getLastName(), profile.getJobTitle());
            }).toList();
    }

    @Transactional(readOnly = true)
    public List<WelfareDtos.CaseResponse> cases() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return visibleCases(institutionId).stream().map(row -> caseResponse(row, institutionId)).toList();
    }

    @Transactional
    public WelfareDtos.CaseResponse createCase(WelfareDtos.CaseRequest request) {
        requireAuthority("welfare:manage");
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        Student student = activeStudent(request.studentId(), institutionId);
        UUID assignedStaffId = request.assignedStaffId();
        if (assignedStaffId != null) activeStaff(assignedStaffId, institutionId);
        WelfareCase welfareCase = new WelfareCase(reference(), student.getId(), cleanRequired(request.title()),
            request.category(), request.priority(),
            encryptInternalNotes(request.studentDescription(), institutionId),
            encryptInternalNotes(request.internalNotes(), institutionId), assignedStaffId, actorId);
        welfareCase.assignInstitutionId(institutionId);
        cases.save(welfareCase);
        audit.record(actorId, "CREATE", "WELFARE_CASE", welfareCase.getId().toString(),
            "Confidential welfare case created: " + welfareCase.getReference());
        return caseResponse(welfareCase, institutionId);
    }

    @Transactional(readOnly = true)
    public WelfareDtos.CaseResponse caseDetails(UUID caseId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return caseResponse(visibleCase(caseId, institutionId), institutionId);
    }

    @Transactional
    public WelfareDtos.CaseResponse updateCase(UUID caseId, WelfareDtos.CaseRequest request) {
        requireAuthority("welfare:manage");
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        WelfareCase welfareCase = cases.findByIdAndInstitutionIdForUpdate(caseId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Welfare case not found"));
        Student student = activeStudent(welfareCase.getStudentId(), institutionId);
        UUID assignedStaffId = request.assignedStaffId();
        if (assignedStaffId != null) activeStaff(assignedStaffId, institutionId);
        String internalNotes = request.internalNotes() == null
            ? welfareCase.getInternalNotes() : encryptInternalNotes(request.internalNotes(), institutionId);
        welfareCase.update(cleanRequired(request.title()), request.category(), request.priority(),
            encryptInternalNotes(request.studentDescription(), institutionId), internalNotes, assignedStaffId);
        audit.record(actorId, "UPDATE", "WELFARE_CASE", caseId.toString(),
            "Confidential welfare case details or assignment updated");
        return caseResponse(welfareCase, institutionId);
    }

    @Transactional
    public WelfareDtos.CaseResponse escalateCase(UUID caseId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        requireAuthority("welfare:manage");
        WelfareCase welfareCase = cases.findByIdAndInstitutionIdForUpdate(caseId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Welfare case not found"));
        welfareCase.escalate();
        audit.record(actorId, "ESCALATE", "WELFARE_CASE", caseId.toString(),
            "Welfare case escalated to " + welfareCase.getPriority());
        return caseResponse(welfareCase, institutionId);
    }

    @Scheduled(fixedDelayString = "${tims.welfare.escalation-poll-ms:3600000}")
    @Transactional
    public void escalateOverdueCases() {
        int slaHours = Math.max(1, escalationSlaHours);
        List<WelfareCase> candidates = cases.findEscalationCandidates(
            List.of(WelfareCaseStatus.OPEN, WelfareCaseStatus.IN_PROGRESS),
            WelfarePriority.URGENT, Instant.now().minus(slaHours, ChronoUnit.HOURS),
            PageRequest.of(0, 100));
        for (WelfareCase welfareCase : candidates) {
            welfareCase.escalate();
            audit.recordForInstitution(welfareCase.getInstitutionId(), null, "AUTO_ESCALATE",
                "WELFARE_CASE", welfareCase.getId().toString(),
                "Unresolved welfare case exceeded " + slaHours + " hour(s); escalated to "
                    + welfareCase.getPriority());
        }
    }

    @Transactional
    public WelfareDtos.CaseResponse changeCaseStatus(UUID caseId, WelfareDtos.CaseStatusRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        WelfareCase welfareCase = visibleCaseForUpdate(caseId, institutionId);
        welfareCase.changeStatus(request.status(), clean(request.resolutionNote()));
        audit.record(actorId, "STATUS_" + request.status().name(), "WELFARE_CASE", caseId.toString(),
            "Confidential welfare case status changed");
        return caseResponse(welfareCase, institutionId);
    }

    @Transactional(readOnly = true)
    public List<WelfareDtos.AppointmentResponse> appointments() {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<UUID> caseIds = visibleCases(institutionId).stream().map(WelfareCase::getId).toList();
        if (caseIds.isEmpty()) return List.of();
        return appointments.findAllByInstitutionIdAndCaseIdInOrderByStartsAtDesc(institutionId, caseIds)
            .stream().map(row -> appointmentResponse(row, institutionId)).toList();
    }

    @Transactional
    public WelfareDtos.AppointmentResponse createAppointment(UUID caseId, WelfareDtos.AppointmentRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        WelfareCase welfareCase = visibleCaseForUpdate(caseId, institutionId);
        ensureOpen(welfareCase);
        validateAppointment(request.appointmentType(), request.startsAt(), request.endsAt());
        UUID staffAccountId = hasAuthority("welfare:manage") ? request.staffAccountId() : actorId;
        if (staffAccountId != null) activeStaff(staffAccountId, institutionId);
        WelfareAppointment appointment = new WelfareAppointment(caseId,
            request.appointmentType().trim().toUpperCase(), request.startsAt(), request.endsAt(),
            staffAccountId, clean(request.studentNote()), actorId);
        appointment.assignInstitutionId(institutionId);
        if (staffAccountId != null) {
            appointment.update(request.startsAt(), request.endsAt(), staffAccountId,
                WelfareAppointmentStatus.CONFIRMED, "");
        }
        appointments.save(appointment);
        audit.record(actorId, "CREATE", "WELFARE_APPOINTMENT", appointment.getId().toString(),
            "Appointment created for case " + welfareCase.getReference());
        return appointmentResponse(appointment, institutionId);
    }

    @Transactional
    public WelfareDtos.AppointmentResponse updateAppointment(UUID appointmentId,
        WelfareDtos.AppointmentUpdateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        WelfareAppointment appointment = appointments.findByIdAndInstitutionIdForUpdate(appointmentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Welfare appointment not found"));
        WelfareCase welfareCase = visibleCaseForUpdate(appointment.getCaseId(), institutionId);
        validateAppointmentWindow(request.startsAt(), request.endsAt());
        if (request.status() == WelfareAppointmentStatus.REQUESTED
            || request.status() == WelfareAppointmentStatus.CONFIRMED) {
            validateAppointment(appointment.getAppointmentType(), request.startsAt(), request.endsAt());
        }
        UUID staffAccountId = hasAuthority("welfare:manage") ? request.staffAccountId() : actorId;
        if (staffAccountId != null) activeStaff(staffAccountId, institutionId);
        if (!hasAuthority("welfare:manage") && request.staffAccountId() != null
            && !request.staffAccountId().equals(actorId)) {
            throw new AccessDeniedException("Assigned welfare staff can only assign appointments to themselves");
        }
        appointment.update(request.startsAt(), request.endsAt(), staffAccountId, request.status(),
            clean(request.staffNote()));
        audit.record(actorId, "STATUS_" + request.status().name(), "WELFARE_APPOINTMENT",
            appointmentId.toString(), "Appointment status changed for case " + welfareCase.getReference());
        return appointmentResponse(appointment, institutionId);
    }

    @Transactional(readOnly = true)
    public List<WelfareDtos.ReferralResponse> referrals() {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<UUID> caseIds = visibleCases(institutionId).stream().map(WelfareCase::getId).toList();
        if (caseIds.isEmpty()) return List.of();
        return referrals.findAllByInstitutionIdAndCaseIdInOrderByCreatedAtDesc(institutionId, caseIds)
            .stream().map(row -> referralResponse(row, institutionId)).toList();
    }

    @Transactional
    public WelfareDtos.ReferralResponse createReferral(UUID caseId, WelfareDtos.ReferralRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        WelfareCase welfareCase = visibleCaseForUpdate(caseId, institutionId);
        ensureOpen(welfareCase);
        WelfareReferral referral = new WelfareReferral(caseId, cleanRequired(request.serviceName()),
            cleanRequired(request.reason()), actorId);
        referral.assignInstitutionId(institutionId);
        referrals.save(referral);
        audit.record(actorId, "CREATE", "WELFARE_REFERRAL", referral.getId().toString(),
            "Confidential referral created for case " + welfareCase.getReference());
        return referralResponse(referral, institutionId);
    }

    @Transactional
    public WelfareDtos.ReferralResponse updateReferral(UUID referralId,
        WelfareDtos.ReferralDecisionRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        WelfareReferral referral = referrals.findByIdAndInstitutionIdForUpdate(referralId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Welfare referral not found"));
        WelfareCase welfareCase = visibleCaseForUpdate(referral.getCaseId(), institutionId);
        referral.decide(request.status(), clean(request.resolutionNote()));
        audit.record(actorId, "STATUS_" + request.status().name(), "WELFARE_REFERRAL",
            referralId.toString(), "Referral status changed for case " + welfareCase.getReference());
        return referralResponse(referral, institutionId);
    }

    @Transactional(readOnly = true)
    public List<WelfareDtos.FollowUpResponse> followUps() {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<UUID> caseIds = visibleCases(institutionId).stream().map(WelfareCase::getId).toList();
        if (caseIds.isEmpty()) return List.of();
        return followUps.findAllByInstitutionIdAndCaseIdInOrderByDueOnAsc(institutionId, caseIds)
            .stream().map(row -> followUpResponse(row, institutionId)).toList();
    }

    @Transactional
    public WelfareDtos.FollowUpResponse createFollowUp(UUID caseId, WelfareDtos.FollowUpRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        WelfareCase welfareCase = visibleCaseForUpdate(caseId, institutionId);
        ensureOpen(welfareCase);
        UUID assignedStaffId = hasAuthority("welfare:manage") ? request.assignedStaffId() : actorId;
        if (!hasAuthority("welfare:manage") && request.assignedStaffId() != null
            && !request.assignedStaffId().equals(actorId)) {
            throw new AccessDeniedException("Assigned welfare staff can only assign follow-ups to themselves");
        }
        if (assignedStaffId == null) {
            throw new IllegalArgumentException("Select a staff member for the follow-up");
        }
        activeStaff(assignedStaffId, institutionId);
        WelfareFollowUp followUp = new WelfareFollowUp(caseId, cleanRequired(request.title()),
            cleanRequired(request.description()), request.dueOn(), assignedStaffId, actorId);
        followUp.assignInstitutionId(institutionId);
        followUps.save(followUp);
        audit.record(actorId, "CREATE", "WELFARE_FOLLOW_UP", followUp.getId().toString(),
            "Follow-up created for case " + welfareCase.getReference());
        return followUpResponse(followUp, institutionId);
    }

    @Transactional
    public WelfareDtos.FollowUpResponse updateFollowUp(UUID followUpId,
        WelfareDtos.FollowUpStatusRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        WelfareFollowUp followUp = followUps.findByIdAndInstitutionIdForUpdate(followUpId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Welfare follow-up not found"));
        WelfareCase welfareCase = visibleCaseForUpdate(followUp.getCaseId(), institutionId);
        if (!hasAuthority("welfare:manage") && !followUp.getAssignedStaffId().equals(actorId)) {
            throw new AccessDeniedException("Only the assigned welfare worker can update this follow-up");
        }
        if (request.status() == WelfareFollowUpStatus.COMPLETED) {
            followUp.complete(cleanRequired(request.completionNote()));
        } else if (request.status() == WelfareFollowUpStatus.CANCELLED && hasAuthority("welfare:manage")) {
            followUp.cancel();
        } else {
            throw new IllegalArgumentException("Follow-up status must be completed, or cancelled by a welfare manager");
        }
        audit.record(actorId, "STATUS_" + request.status().name(), "WELFARE_FOLLOW_UP",
            followUpId.toString(), "Follow-up status changed for case " + welfareCase.getReference());
        return followUpResponse(followUp, institutionId);
    }

    @Transactional(readOnly = true)
    public List<WelfareDtos.StudentCaseResponse> studentCases() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        return cases.findAllByInstitutionIdAndStudentIdOrderByCreatedAtDesc(institutionId, student.getId())
            .stream().map(this::studentCaseResponse).toList();
    }

    @Transactional
    public WelfareDtos.StudentCaseResponse createStudentCase(WelfareDtos.StudentCaseRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        Student linkedStudent = currentStudent.currentStudent();
        Student student = activeStudent(linkedStudent.getId(), institutionId);
        WelfareCase welfareCase = new WelfareCase(reference(), student.getId(), cleanRequired(request.title()),
            request.category(), WelfarePriority.NORMAL,
            encryptInternalNotes(request.description(), institutionId), "", null, actorId);
        welfareCase.assignInstitutionId(institutionId);
        cases.save(welfareCase);
        audit.record(actorId, "STUDENT_SUBMISSION", "WELFARE_CASE", welfareCase.getId().toString(),
            "Student submitted a confidential welfare request");
        return studentCaseResponse(welfareCase);
    }

    @Transactional(readOnly = true)
    public List<WelfareDtos.StudentAppointmentResponse> studentAppointments(UUID caseId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        WelfareCase welfareCase = cases.findByIdAndInstitutionId(caseId, institutionId)
            .filter(row -> row.getStudentId().equals(student.getId()))
            .orElseThrow(() -> new IllegalArgumentException("Welfare case not found"));
        return appointments.findAllByInstitutionIdAndCaseIdInOrderByStartsAtDesc(institutionId, List.of(caseId))
            .stream().map(row -> studentAppointmentResponse(row, institutionId)).toList();
    }

    @Transactional
    public WelfareDtos.StudentAppointmentResponse requestStudentAppointment(UUID caseId,
        WelfareDtos.AppointmentRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        Student student = currentStudent.currentStudent();
        WelfareCase welfareCase = cases.findByIdAndInstitutionIdForUpdate(caseId, institutionId)
            .filter(row -> row.getStudentId().equals(student.getId()))
            .orElseThrow(() -> new IllegalArgumentException("Welfare case not found"));
        ensureOpen(welfareCase);
        validateAppointment(request.appointmentType(), request.startsAt(), request.endsAt());
        WelfareAppointment appointment = new WelfareAppointment(caseId,
            request.appointmentType().trim().toUpperCase(), request.startsAt(), request.endsAt(),
            null,             clean(request.studentNote()), actorId);
        appointment.assignInstitutionId(institutionId);
        appointments.save(appointment);
        audit.record(actorId, "STUDENT_REQUEST", "WELFARE_APPOINTMENT", appointment.getId().toString(),
            "Student requested a support appointment for case " + welfareCase.getReference());
        return studentAppointmentResponse(appointment, institutionId);
    }

    private List<WelfareCase> visibleCases(UUID institutionId) {
        if (hasAuthority("welfare:read") || hasAuthority("welfare:manage")) {
            return cases.findAllByInstitutionIdOrderByUpdatedAtDesc(institutionId);
        }
        if (hasAuthority("welfare:assigned:read")) {
            return cases.findAllByInstitutionIdAndAssignedStaffIdOrderByUpdatedAtDesc(institutionId, actorId());
        }
        throw new AccessDeniedException("Confidential welfare case access is not available");
    }

    private WelfareCase visibleCase(UUID caseId, UUID institutionId) {
        WelfareCase welfareCase = cases.findByIdAndInstitutionId(caseId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Welfare case not found"));
        if ((hasAuthority("welfare:read") || hasAuthority("welfare:manage"))
            || (hasAuthority("welfare:assigned:read") && actorId().equals(welfareCase.getAssignedStaffId()))) {
            return welfareCase;
        }
        throw new AccessDeniedException("This welfare case is not assigned to your support queue");
    }

    private WelfareCase visibleCaseForUpdate(UUID caseId, UUID institutionId) {
        WelfareCase welfareCase = visibleCaseForUpdateLock(caseId, institutionId);
        if (!hasAuthority("welfare:manage")
            && (!hasAuthority("welfare:assigned:read") || !actorId().equals(welfareCase.getAssignedStaffId()))) {
            throw new AccessDeniedException("Only the case manager or assigned welfare worker can update this case");
        }
        return welfareCase;
    }

    private WelfareCase visibleCaseForUpdateLock(UUID caseId, UUID institutionId) {
        WelfareCase welfareCase = cases.findByIdAndInstitutionIdForUpdate(caseId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Welfare case not found"));
        if ((hasAuthority("welfare:read") || hasAuthority("welfare:manage"))
            || (hasAuthority("welfare:assigned:read") && actorId().equals(welfareCase.getAssignedStaffId()))) {
            return welfareCase;
        }
        throw new AccessDeniedException("This welfare case is not assigned to your support queue");
    }

    private WelfareDtos.CaseResponse caseResponse(WelfareCase welfareCase, UUID institutionId) {
        Student student = students.findByIdAndInstitutionId(welfareCase.getStudentId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Welfare case references a missing student"));
        String assignedName = welfareCase.getAssignedStaffId() == null ? null
            : accountName(welfareCase.getAssignedStaffId(), institutionId);
        return new WelfareDtos.CaseResponse(welfareCase.getId(), welfareCase.getReference(), student.getId(),
            student.getStudentNumber(), student.getFirstName() + " " + student.getLastName(),
            welfareCase.getTitle(), welfareCase.getCategory(), welfareCase.getPriority(), welfareCase.getStatus(),
            decryptInternalNotes(welfareCase.getStudentDescription(), institutionId), canReadSensitiveNotes()
                ? decryptInternalNotes(welfareCase.getInternalNotes(), institutionId) : "",
            welfareCase.getResolutionNote(), welfareCase.getAssignedStaffId(), assignedName,
            welfareCase.getCreatedAt(), welfareCase.getUpdatedAt(),
            welfareCase.getEscalationCount(), welfareCase.getLastEscalatedAt());
    }

    private WelfareDtos.StudentCaseResponse studentCaseResponse(WelfareCase welfareCase) {
        return new WelfareDtos.StudentCaseResponse(welfareCase.getId(), welfareCase.getReference(),
            welfareCase.getTitle(), welfareCase.getCategory(), welfareCase.getPriority(), welfareCase.getStatus(),
            decryptInternalNotes(welfareCase.getStudentDescription(), welfareCase.getInstitutionId()),
            welfareCase.getCreatedAt(), welfareCase.getUpdatedAt());
    }

    private WelfareDtos.AppointmentResponse appointmentResponse(WelfareAppointment appointment, UUID institutionId) {
        WelfareCase welfareCase = cases.findByIdAndInstitutionId(appointment.getCaseId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Appointment references a missing welfare case"));
        Student student = students.findByIdAndInstitutionId(welfareCase.getStudentId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Welfare case references a missing student"));
        return new WelfareDtos.AppointmentResponse(appointment.getId(), welfareCase.getId(),
            welfareCase.getReference(), student.getId(), student.getStudentNumber(),
            student.getFirstName() + " " + student.getLastName(), appointment.getAppointmentType(),
            appointment.getStartsAt(), appointment.getEndsAt(), appointment.getStaffAccountId(),
            appointment.getStaffAccountId() == null ? null : accountName(appointment.getStaffAccountId(), institutionId),
            appointment.getStudentNote(), appointment.getStaffNote(), appointment.getStatus(),
            appointment.getCreatedAt());
    }

    private WelfareDtos.StudentAppointmentResponse studentAppointmentResponse(
        WelfareAppointment appointment, UUID institutionId) {
        return new WelfareDtos.StudentAppointmentResponse(appointment.getId(), appointment.getCaseId(),
            appointment.getAppointmentType(), appointment.getStartsAt(), appointment.getEndsAt(),
            appointment.getStatus(), appointment.getStaffAccountId() == null ? null
                : accountName(appointment.getStaffAccountId(), institutionId));
    }

    private WelfareDtos.ReferralResponse referralResponse(WelfareReferral referral, UUID institutionId) {
        WelfareCase welfareCase = cases.findByIdAndInstitutionId(referral.getCaseId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Referral references a missing welfare case"));
        Student student = students.findByIdAndInstitutionId(welfareCase.getStudentId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Welfare case references a missing student"));
        return new WelfareDtos.ReferralResponse(referral.getId(), welfareCase.getId(), welfareCase.getReference(),
            student.getStudentNumber(), student.getFirstName() + " " + student.getLastName(),
            referral.getServiceName(), referral.getReason(), referral.getResolutionNote(), referral.getStatus(),
            referral.getCreatedAt());
    }

    private WelfareDtos.FollowUpResponse followUpResponse(WelfareFollowUp followUp, UUID institutionId) {
        WelfareCase welfareCase = cases.findByIdAndInstitutionId(followUp.getCaseId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Follow-up references a missing welfare case"));
        Student student = students.findByIdAndInstitutionId(welfareCase.getStudentId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Welfare case references a missing student"));
        return new WelfareDtos.FollowUpResponse(followUp.getId(), welfareCase.getId(), welfareCase.getReference(),
            student.getStudentNumber(), student.getFirstName() + " " + student.getLastName(),
            followUp.getTitle(), followUp.getDescription(), followUp.getDueOn(), followUp.getAssignedStaffId(),
            accountName(followUp.getAssignedStaffId(), institutionId), followUp.getStatus(),
            followUp.getCompletionNote(), followUp.getCompletedAt(), followUp.getCreatedAt());
    }

    private Student activeStudent(UUID studentId, UUID institutionId) {
        return students.findByIdAndInstitutionId(studentId, institutionId)
            .filter(row -> row.getStatus() == StudentStatus.ACTIVE)
            .orElseThrow(() -> new IllegalArgumentException("Active student not found"));
    }

    private void activeStaff(UUID staffId, UUID institutionId) {
        StaffProfile profile = staffProfiles.findByAccountIdAndInstitutionId(staffId, institutionId)
            .filter(row -> row.getEmploymentStatus() == StaffEmploymentStatus.ACTIVE)
            .orElseThrow(() -> new IllegalArgumentException("Active staff profile not found"));
        accounts.findByIdAndInstitutionId(profile.getAccountId(), institutionId)
            .filter(UserAccount::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Active staff account not found"));
    }

    private String accountName(UUID accountId, UUID institutionId) {
        UserAccount account = accounts.findByIdAndInstitutionId(accountId, institutionId)
            .orElseThrow(() -> new IllegalStateException("Welfare assignment references a missing staff account"));
        return account.getFirstName() + " " + account.getLastName();
    }

    private void validateAppointment(String type, Instant startsAt, Instant endsAt) {
        if (!List.of("COUNSELLING", "ADVISING", "CHECK_IN", "OTHER").contains(type.trim().toUpperCase())) {
            throw new IllegalArgumentException("Unsupported welfare appointment type");
        }
        validateAppointmentWindow(startsAt, endsAt);
        if (startsAt.isBefore(Instant.now())) {
            throw new IllegalArgumentException("Appointment cannot be scheduled in the past");
        }
    }

    private void validateAppointmentWindow(Instant startsAt, Instant endsAt) {
        if (!endsAt.isAfter(startsAt)) {
            throw new IllegalArgumentException("Appointment end time must be after its start time");
        }
    }

    private void ensureOpen(WelfareCase welfareCase) {
        if (welfareCase.getStatus() == WelfareCaseStatus.CLOSED
            || welfareCase.getStatus() == WelfareCaseStatus.RESOLVED) {
            throw new IllegalArgumentException("Resolved or closed cases cannot receive new welfare activities");
        }
    }

    private void requireAuthority(String authority) {
        if (!hasAuthority(authority)) throw new AccessDeniedException("Welfare management permission is required");
    }

    private boolean canReadSensitiveNotes() {
        return hasAuthority("welfare:sensitive:read") || hasAuthority("welfare:manage");
    }

    private String encryptInternalNotes(String value, UUID institutionId) {
        String notes = clean(value);
        if (notes.isEmpty()) return "";
        if (welfareEncryptionKey == null || welfareEncryptionKey.length() < 32) {
            throw new IllegalStateException("TIMS_WELFARE_ENCRYPTION_KEY must be at least 32 characters to store confidential welfare notes");
        }
        try {
            byte[] iv = new byte[12];
            SECURE_RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, welfareKey(), new GCMParameterSpec(128, iv));
            cipher.updateAAD(institutionId.toString().getBytes(StandardCharsets.UTF_8));
            byte[] encrypted = cipher.doFinal(notes.getBytes(StandardCharsets.UTF_8));
            ByteBuffer payload = ByteBuffer.allocate(iv.length + encrypted.length).put(iv).put(encrypted);
            return ENCRYPTED_PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(payload.array());
        } catch (Exception ex) {
            throw new IllegalStateException("Could not encrypt welfare notes", ex);
        }
    }

    private String decryptInternalNotes(String value, UUID institutionId) {
        if (value == null || value.isEmpty() || !value.startsWith(ENCRYPTED_PREFIX)) return clean(value);
        if (welfareEncryptionKey == null || welfareEncryptionKey.length() < 32) {
            throw new IllegalStateException("TIMS_WELFARE_ENCRYPTION_KEY must be at least 32 characters to read confidential welfare notes");
        }
        try {
            byte[] payload = Base64.getUrlDecoder().decode(value.substring(ENCRYPTED_PREFIX.length()));
            ByteBuffer buffer = ByteBuffer.wrap(payload);
            byte[] iv = new byte[12];
            buffer.get(iv);
            byte[] encrypted = new byte[buffer.remaining()];
            buffer.get(encrypted);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, welfareKey(), new GCMParameterSpec(128, iv));
            cipher.updateAAD(institutionId.toString().getBytes(StandardCharsets.UTF_8));
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (Exception ex) {
            throw new IllegalStateException("Could not decrypt welfare notes; verify the encryption key", ex);
        }
    }

    private SecretKeySpec welfareKey() throws Exception {
        byte[] key = MessageDigest.getInstance("SHA-256")
            .digest(welfareEncryptionKey.getBytes(StandardCharsets.UTF_8));
        return new SecretKeySpec(key, "AES");
    }

    private boolean hasAuthority(String authority) {
        return SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
            .anyMatch(granted -> granted.getAuthority().equals(authority));
    }

    private UUID actorId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TenantUserDetails user) {
            return user.getUserId();
        }
        throw new IllegalStateException("Authenticated account is required");
    }

    private String reference() {
        return "WEL-" + java.time.LocalDate.now().getYear() + "-"
            + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? "" : value.trim();
    }

    private String cleanRequired(String value) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Required welfare field is missing");
        return value.trim();
    }
}
