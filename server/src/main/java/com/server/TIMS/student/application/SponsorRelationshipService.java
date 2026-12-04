package com.server.TIMS.student.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.notifications.application.NotificationService;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.api.SponsorRelationshipDtos;
import com.server.TIMS.student.api.StudentAttendanceDtos;
import com.server.TIMS.student.domain.SponsorConsentStatus;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentSponsorRelationship;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.student.repository.StudentSponsorRelationshipRepository;
import com.server.TIMS.teaching.repository.AttendanceRecordRepository;
import com.server.TIMS.teaching.domain.AttendanceStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class SponsorRelationshipService {
    private final StudentRepository students;
    private final StudentSponsorRelationshipRepository relationships;
    private final UserAccountRepository userAccounts;
    private final AuditService auditService;
    private final StudentAcademicSelfService academicSelfService;
    private final StudentFinanceSelfService financeSelfService;
    private final NotificationService notifications;
    private final AttendanceRecordRepository attendance;

    @Autowired
    public SponsorRelationshipService(StudentRepository students,
                                      StudentSponsorRelationshipRepository relationships,
                                      UserAccountRepository userAccounts, AuditService auditService,
                                      StudentAcademicSelfService academicSelfService,
                                      StudentFinanceSelfService financeSelfService,
                                      NotificationService notifications,
                                      AttendanceRecordRepository attendance) {
        this.students = students;
        this.relationships = relationships;
        this.userAccounts = userAccounts;
        this.auditService = auditService;
        this.academicSelfService = academicSelfService;
        this.financeSelfService = financeSelfService;
        this.notifications = notifications;
        this.attendance = attendance;
    }

    public SponsorRelationshipService(StudentRepository students,
                                      StudentSponsorRelationshipRepository relationships,
                                      UserAccountRepository userAccounts, AuditService auditService,
                                      StudentAcademicSelfService academicSelfService,
                                      StudentFinanceSelfService financeSelfService,
                                      NotificationService notifications) {
        this(students, relationships, userAccounts, auditService, academicSelfService,
            financeSelfService, notifications, null);
    }

    @Transactional
    public SponsorRelationshipDtos.RelationshipResponse requestConsent(
        UUID studentId, SponsorRelationshipDtos.Request request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        TenantUserDetails actor = actor();
        Student student = students.findByIdAndInstitutionIdForUpdate(studentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        if (student.getAccountId() == null) {
            throw new IllegalArgumentException("Link the student's verified account before requesting sponsor consent");
        }

        UserAccount sponsor = userAccounts.findByEmailIgnoreCaseAndInstitutionId(
                request.sponsorEmail().trim(), institutionId)
            .filter(UserAccount::isActive)
            .filter(UserAccount::isEmailVerified)
            .orElseThrow(() -> new IllegalArgumentException("No active, verified sponsor account matches that email"));
        if (sponsor.getId().equals(student.getAccountId())) {
            throw new IllegalArgumentException("A student cannot be their own sponsor");
        }

        StudentSponsorRelationship relationship = relationships
            .findByInstitutionIdAndStudentIdAndSponsorAccountId(institutionId, studentId, sponsor.getId())
            .map(existing -> {
                if (existing.getConsentStatus() != SponsorConsentStatus.DECLINED
                    && existing.getConsentStatus() != SponsorConsentStatus.REVOKED) {
                    throw new IllegalArgumentException("Sponsor relationship is already pending or consented");
                }
                existing.requestAgain(actor.getUserId(), request.relationshipType());
                return existing;
            })
            .orElseGet(() -> {
                StudentSponsorRelationship created = new StudentSponsorRelationship(
                    studentId, sponsor.getId(), actor.getUserId(), request.relationshipType());
                created.assignInstitutionId(institutionId);
                return created;
            });
        relationships.save(relationship);
        auditService.record(actor.getUserId(), "SPONSOR_CONSENT_REQUESTED", "STUDENT_SPONSOR_RELATIONSHIP",
            relationship.getId().toString(), request.reason().trim());
        notifications.queueStudentSponsorConsentRequest(institutionId, student.getAccountId(),
            student.getId(), (student.getFirstName() + " " + student.getLastName()).trim());
        return toRelationshipResponse(relationship, student, sponsor);
    }

    @Transactional
    public SponsorRelationshipDtos.RelationshipResponse requestConsentForCurrentStudent(
        SponsorRelationshipDtos.Request request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = currentStudent(institutionId);
        return requestConsent(student.getId(), request);
    }

    @Transactional(readOnly = true)
    public List<SponsorRelationshipDtos.RelationshipResponse> forStudent(UUID studentId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = students.findByIdAndInstitutionId(studentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        return relationships.findAllByInstitutionIdAndStudentIdOrderByRequestedAtDesc(institutionId, studentId)
            .stream()
            .map(relationship -> toRelationshipResponse(relationship, student,
                sponsorAccount(relationship.getSponsorAccountId(), institutionId)))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<SponsorRelationshipDtos.RelationshipResponse> forCurrentStudent() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = currentStudent(institutionId);
        return relationships.findAllByInstitutionIdAndStudentIdOrderByRequestedAtDesc(institutionId, student.getId())
            .stream()
            .map(relationship -> toRelationshipResponse(relationship, student,
                sponsorAccount(relationship.getSponsorAccountId(), institutionId)))
            .toList();
    }

    @Transactional
    public SponsorRelationshipDtos.RelationshipResponse decide(
        UUID relationshipId, SponsorRelationshipDtos.DecisionRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        TenantUserDetails actor = actor();
        Student student = currentStudent(institutionId);
        StudentSponsorRelationship relationship = relationships
            .findByIdAndInstitutionIdAndStudentIdForUpdate(relationshipId, institutionId, student.getId())
            .orElseThrow(() -> new IllegalArgumentException("Sponsor request not found"));

        switch (request.decision()) {
            case CONSENT -> {
                requirePending(relationship);
                relationship.consent();
            }
            case DECLINE -> {
                requirePending(relationship);
                requireReason(request.reason(), "A reason is required to decline sponsor access");
                relationship.decline();
            }
            case REVOKE -> {
                if (relationship.getConsentStatus() != SponsorConsentStatus.CONSENTED) {
                    throw new IllegalArgumentException("Only consented sponsor access can be revoked");
                }
                requireReason(request.reason(), "A reason is required to revoke sponsor access");
                relationship.revoke();
            }
        }
        String details = request.reason() == null ? "" : request.reason().trim();
        auditService.record(actor.getUserId(), "SPONSOR_" + request.decision().name(),
            "STUDENT_SPONSOR_RELATIONSHIP", relationship.getId().toString(), details);
        UserAccount sponsor = sponsorAccount(relationship.getSponsorAccountId(), institutionId);
        return toRelationshipResponse(relationship, student, sponsor);
    }

    @Transactional(readOnly = true)
    public List<SponsorRelationshipDtos.SponsoredStudentResponse> forCurrentSponsor() {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID sponsorId = actor().getUserId();
        return relationships.findAllByInstitutionIdAndSponsorAccountIdAndConsentStatusOrderByRequestedAtDesc(
                institutionId, sponsorId, SponsorConsentStatus.CONSENTED)
            .stream()
            .map(relationship -> {
                Student student = students.findByIdAndInstitutionId(relationship.getStudentId(), institutionId)
                    .orElseThrow(() -> new IllegalStateException("Sponsor relationship references a missing student"));
                return new SponsorRelationshipDtos.SponsoredStudentResponse(
                    relationship.getId(), student.getId(), student.getStudentNumber(), student.getFirstName(),
                    student.getLastName(), student.getProgrammeId(), relationship.getRelationshipType(),
                    relationship.getConsentedAt());
            })
            .toList();
    }

    @Transactional(readOnly = true)
    public SponsorRelationshipDtos.AcademicSummaryResponse academicSummaryForCurrentSponsor(UUID studentId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        StudentSponsorRelationship relationship = currentSponsorRelationship(studentId, institutionId);
        Student student = students.findByIdAndInstitutionId(studentId, institutionId)
            .orElseThrow(() -> new IllegalStateException("Sponsor relationship references a missing student"));

        return new SponsorRelationshipDtos.AcademicSummaryResponse(
            student.getId(), student.getStudentNumber(), student.getFirstName(), student.getLastName(),
            relationship.getRelationshipType(), relationship.getConsentedAt(),
            academicSelfService.registrationHistoryForStudent(studentId),
            academicSelfService.transcriptForStudent(studentId));
    }

    @Transactional(readOnly = true)
    public SponsorRelationshipDtos.FinanceSummaryResponse financeSummaryForCurrentSponsor(
        UUID studentId, String currency) {
        UUID institutionId = TenantContext.requireInstitutionId();
        StudentSponsorRelationship relationship = currentSponsorRelationship(studentId, institutionId);
        Student student = students.findByIdAndInstitutionId(studentId, institutionId)
            .orElseThrow(() -> new IllegalStateException("Sponsor relationship references a missing student"));

        return new SponsorRelationshipDtos.FinanceSummaryResponse(
            student.getId(), student.getStudentNumber(), student.getFirstName(), student.getLastName(),
            relationship.getRelationshipType(), relationship.getConsentedAt(),
            financeSelfService.statementForStudent(studentId, currency),
            financeSelfService.receiptsForStudent(studentId));
    }

    @Transactional(readOnly = true)
    public SponsorRelationshipDtos.SponsorshipLedgerResponse sponsorshipLedgerForCurrentSponsor(UUID studentId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        StudentSponsorRelationship relationship = currentSponsorRelationship(studentId, institutionId);
        Student student = students.findByIdAndInstitutionId(studentId, institutionId)
            .orElseThrow(() -> new IllegalStateException("Sponsor relationship references a missing student"));

        return new SponsorRelationshipDtos.SponsorshipLedgerResponse(
            student.getId(), student.getStudentNumber(), student.getFirstName(), student.getLastName(),
            relationship.getRelationshipType(), relationship.getConsentedAt(),
            financeSelfService.sponsorReceiptsForStudent(studentId, actor().getUserId()));
    }

    @Transactional(readOnly = true)
    public StudentAttendanceDtos.Summary attendanceSummaryForCurrentSponsor(UUID studentId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        currentSponsorRelationship(studentId, institutionId);
        return new StudentAttendanceDtos.Summary(
            attendance.countByInstitutionIdAndStudentIdAndStatus(institutionId, studentId, AttendanceStatus.PRESENT),
            attendance.countByInstitutionIdAndStudentIdAndStatus(institutionId, studentId, AttendanceStatus.ABSENT),
            attendance.countByInstitutionIdAndStudentIdAndStatus(institutionId, studentId, AttendanceStatus.EXCUSED),
            attendance.countByInstitutionIdAndStudentIdAndStatus(institutionId, studentId, AttendanceStatus.LATE));
    }

    private StudentSponsorRelationship currentSponsorRelationship(UUID studentId, UUID institutionId) {
        UUID sponsorId = actor().getUserId();
        return relationships.findByInstitutionIdAndStudentIdAndSponsorAccountId(
                institutionId, studentId, sponsorId)
            .filter(row -> row.getConsentStatus() == SponsorConsentStatus.CONSENTED)
            .orElseThrow(() -> new IllegalArgumentException("Consented sponsor relationship not found"));
    }

    private Student currentStudent(UUID institutionId) {
        TenantUserDetails actor = actor();
        return students.findByInstitutionIdAndAccountId(institutionId, actor.getUserId())
            .orElseThrow(() -> new IllegalArgumentException("Authenticated account is not linked to a student record"));
    }

    private UserAccount sponsorAccount(UUID accountId, UUID institutionId) {
        return userAccounts.findByIdAndInstitutionId(accountId, institutionId)
            .orElseThrow(() -> new IllegalStateException("Sponsor relationship references a missing account"));
    }

    private SponsorRelationshipDtos.RelationshipResponse toRelationshipResponse(
        StudentSponsorRelationship relationship, Student student, UserAccount sponsor) {
        return new SponsorRelationshipDtos.RelationshipResponse(
            relationship.getId(), student.getId(), student.getFirstName() + " " + student.getLastName(),
            sponsor.getId(), sponsor.getFirstName() + " " + sponsor.getLastName(), sponsor.getEmail(),
            relationship.getRelationshipType(), relationship.getConsentStatus(),
            relationship.getRequestedAt(), relationship.getConsentedAt());
    }

    private TenantUserDetails actor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof TenantUserDetails details)) {
            throw new IllegalStateException("An authenticated tenant user is required");
        }
        if (!details.getInstitutionId().equals(TenantContext.requireInstitutionId())) {
            throw new IllegalStateException("Authenticated user does not belong to the current institution");
        }
        return details;
    }

    private void requireReason(String reason, String message) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }

    private void requirePending(StudentSponsorRelationship relationship) {
        if (relationship.getConsentStatus() != SponsorConsentStatus.PENDING) {
            throw new IllegalArgumentException("Only pending sponsor requests can be decided");
        }
    }
}
