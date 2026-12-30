package com.server.TIMS.teaching.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.registration.domain.RegistrationStatus;
import com.server.TIMS.registration.repository.CourseRegistrationRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentStatus;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.teaching.api.TeachingAssignmentDtos;
import com.server.TIMS.teaching.api.TeachingDtos;
import com.server.TIMS.teaching.domain.CourseOffering;
import com.server.TIMS.teaching.domain.AttendanceRecord;
import com.server.TIMS.teaching.domain.TeachingSession;
import com.server.TIMS.teaching.domain.TeachingSessionStatus;
import com.server.TIMS.teaching.domain.TutorGroupAssignment;
import com.server.TIMS.teaching.repository.AttendanceRecordRepository;
import com.server.TIMS.teaching.repository.CourseOfferingRepository;
import com.server.TIMS.teaching.repository.TeachingSessionRepository;
import com.server.TIMS.teaching.repository.TutorGroupAssignmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class TeachingAssignmentService {
    private final CourseOfferingRepository offerings;
    private final TeachingSessionRepository sessions;
    private final TutorGroupAssignmentRepository tutorAssignments;
    private final AttendanceRecordRepository attendance;
    private final UserAccountRepository userAccounts;
    private final StudentRepository students;
    private final CourseRegistrationRepository registrations;
    private final TeachingStaffAuthorization staffAuthorization;
    private com.server.TIMS.governance.application.OrganisationalScopeService scopeService;
    private final AuditService audit;

    public TeachingAssignmentService(CourseOfferingRepository offerings, TeachingSessionRepository sessions,
                                    TutorGroupAssignmentRepository tutorAssignments,
                                    AttendanceRecordRepository attendance, UserAccountRepository userAccounts,
                                    StudentRepository students, CourseRegistrationRepository registrations,
                                    TeachingStaffAuthorization staffAuthorization, AuditService audit) {
        this.offerings = offerings;
        this.sessions = sessions;
        this.tutorAssignments = tutorAssignments;
        this.attendance = attendance;
        this.userAccounts = userAccounts;
        this.students = students;
        this.registrations = registrations;
        this.staffAuthorization = staffAuthorization;
        this.audit = audit;
    }

    @org.springframework.beans.factory.annotation.Autowired(required=false)
    public void setOrganisationalScopeService(
            com.server.TIMS.governance.application.OrganisationalScopeService scopeService) {
        this.scopeService = scopeService;
    }

    @Transactional(readOnly = true)
    public List<TeachingDtos.OfferingResponse> myOfferings() {
        UUID institutionId = TenantContext.requireInstitutionId();
        staffAuthorization.requireCurrentStaffRole(institutionId, "LECTURER");
        UUID lecturerId = staffAuthorization.currentUser(institutionId).getUserId();
        return offerings.findAllByInstitutionIdAndAssignedStaffIdAndActiveTrue(institutionId, lecturerId)
            .stream()
            .map(this::offering)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<TeachingAssignmentDtos.LecturerSessionResponse> mySessions(java.time.LocalDate date) {
        UUID institutionId = TenantContext.requireInstitutionId();
        staffAuthorization.requireCurrentStaffRole(institutionId, "LECTURER");
        UUID lecturerId = staffAuthorization.currentUser(institutionId).getUserId();
        List<UUID> offeringIds = offerings.findAllByInstitutionIdAndAssignedStaffIdAndActiveTrue(institutionId, lecturerId)
            .stream()
            .map(CourseOffering::getId)
            .toList();
        Map<UUID, TeachingSession> assignedSessions = new LinkedHashMap<>();
        sessions.findAllByInstitutionIdAndLecturerIdAndSessionDate(institutionId, lecturerId, date)
            .forEach(row -> assignedSessions.put(row.getId(), row));
        if (!offeringIds.isEmpty()) {
            sessions.findAllByInstitutionIdAndOfferingIdInAndSessionDate(institutionId, offeringIds, date)
                .forEach(row -> assignedSessions.putIfAbsent(row.getId(), row));
        }
        return assignedSessions.values().stream()
            .sorted(java.util.Comparator.comparing(TeachingSession::getStartsAt))
            .map(this::session)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<TeachingDtos.AttendanceResponse> myAttendance(UUID sessionId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        staffAuthorization.requireCurrentStaffRole(institutionId, "LECTURER");
        UUID lecturerId = staffAuthorization.currentUser(institutionId).getUserId();
        requireAssignedSession(sessionId, institutionId, lecturerId, false);
        return attendance.findAllByInstitutionIdAndTeachingSessionId(institutionId, sessionId)
            .stream()
            .map(row -> new TeachingDtos.AttendanceResponse(
                row.getId(), row.getTeachingSessionId(), row.getStudentId(), row.getStatus()))
            .toList();
    }

    @Transactional
    public TeachingDtos.AttendanceResponse recordMyAttendance(
        UUID sessionId, TeachingDtos.AttendanceRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        staffAuthorization.requireCurrentStaffRole(institutionId, "LECTURER");
        TenantUserDetails lecturer = staffAuthorization.currentUser(institutionId);
        TeachingSession session = requireAssignedSession(sessionId, institutionId, lecturer.getUserId(), true);
        if (session.getStatus() == TeachingSessionStatus.CANCELLED) {
            throw new IllegalArgumentException("Cancelled sessions do not accept attendance");
        }
        CourseOffering offering = offerings.findByIdAndInstitutionId(session.getOfferingId(), institutionId)
            .filter(CourseOffering::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Active course offering not found"));
        requireRegisteredStudent(request.studentId(), offering, institutionId);

        AttendanceRecord record = attendance
            .findByInstitutionIdAndTeachingSessionIdAndStudentId(institutionId, sessionId, request.studentId())
            .orElse(null);
        if (record == null) {
            record = new AttendanceRecord(sessionId, request.studentId(), request.status(), lecturer.getUserId());
            record.assignInstitutionId(institutionId);
            attendance.save(record);
        } else {
            record.setStatus(request.status(), lecturer.getUserId());
        }
        audit.record(lecturer.getUserId(), "RECORD", "ATTENDANCE", record.getId().toString(),
            "Assigned lecturer recorded attendance");
        return new TeachingDtos.AttendanceResponse(
            record.getId(), record.getTeachingSessionId(), record.getStudentId(), record.getStatus());
    }

    @Transactional
    public TeachingDtos.OfferingResponse assignLecturer(
        UUID offeringId, TeachingAssignmentDtos.LecturerAssignmentRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        TenantUserDetails actor = staffAuthorization.currentUser(institutionId);
        CourseOffering offering = offerings.findByIdAndInstitutionIdForUpdate(offeringId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Course offering not found"));
        if (scopeService == null) {
            throw new IllegalStateException("Organisational scope service is unavailable");
        }
        scopeService.assertCanAccessProgramme(offering.getProgrammeId());
        if (!offering.isActive()) {
            throw new IllegalArgumentException("Inactive course offerings cannot be assigned");
        }
        if (request.assignedStaffId() != null) {
            staffAuthorization.requireActiveStaffRole(request.assignedStaffId(), institutionId, "LECTURER");
        }
        offering.assignStaff(request.assignedStaffId());
        audit.record(actor.getUserId(), request.assignedStaffId() == null ? "UNASSIGN_LECTURER" : "ASSIGN_LECTURER",
            "COURSE_OFFERING", offering.getId().toString(), request.reason().trim());
        return offering(offering);
    }

    @Transactional
    public TeachingAssignmentDtos.TutorAssignmentResponse assignTutor(
        TeachingAssignmentDtos.TutorAssignmentRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        TenantUserDetails actor = staffAuthorization.currentUser(institutionId);
        staffAuthorization.requireActiveStaffRole(request.tutorAccountId(), institutionId, "CLASS_TUTOR");
        Student student = students.findByIdAndInstitutionId(request.studentId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        String groupCode = request.groupCode().trim().toUpperCase(Locale.ROOT);
        String groupName = request.groupName().trim();
        if (tutorAssignments.findAllByInstitutionIdAndGroupCode(institutionId, groupCode).stream()
            .anyMatch(existing -> !existing.getGroupName().equalsIgnoreCase(groupName))) {
            throw new IllegalArgumentException("Tutor group code already has a different name");
        }

        TutorGroupAssignment assignment = tutorAssignments
            .findByInstitutionIdAndGroupCodeAndTutorAccountIdAndStudentId(
                institutionId, groupCode, request.tutorAccountId(), student.getId())
            .map(existing -> {
                if (existing.isActive()) {
                    throw new IllegalArgumentException("Student is already assigned to this tutor group");
                }
                existing.reactivate(groupName, actor.getUserId());
                return existing;
            })
            .orElseGet(() -> {
                TutorGroupAssignment created = new TutorGroupAssignment(
                    groupCode, groupName, request.tutorAccountId(), student.getId(), actor.getUserId());
                created.assignInstitutionId(institutionId);
                return created;
            });
        tutorAssignments.save(assignment);
        audit.record(actor.getUserId(), "ASSIGN_TUTOR_GROUP", "TUTOR_GROUP_ASSIGNMENT",
            assignment.getId().toString(), request.reason().trim());
        return tutorAssignment(assignment, userAccount(assignment.getTutorAccountId(), institutionId), student);
    }

    @Transactional(readOnly = true)
    public List<TeachingAssignmentDtos.TutorAssignmentResponse> tutorAssignments() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return tutorAssignments.findAllByInstitutionIdOrderByGroupCodeAscGroupNameAsc(institutionId)
            .stream()
            .map(assignment -> tutorAssignment(assignment,
                userAccount(assignment.getTutorAccountId(), institutionId),
                student(assignment.getStudentId(), institutionId)))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<TeachingAssignmentDtos.TutorAssignmentResponse> myTutorAssignments() {
        UUID institutionId = TenantContext.requireInstitutionId();
        staffAuthorization.requireCurrentStaffRole(institutionId, "CLASS_TUTOR");
        UUID tutorId = staffAuthorization.currentUser(institutionId).getUserId();
        return tutorAssignments
            .findAllByInstitutionIdAndTutorAccountIdAndActiveTrueOrderByGroupCodeAscGroupNameAsc(institutionId, tutorId)
            .stream()
            .map(assignment -> tutorAssignment(assignment,
                userAccount(tutorId, institutionId), student(assignment.getStudentId(), institutionId)))
            .toList();
    }

    @Transactional
    public TeachingAssignmentDtos.TutorAssignmentResponse revokeTutorAssignment(
        UUID assignmentId, TeachingAssignmentDtos.RevokeRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        TenantUserDetails actor = staffAuthorization.currentUser(institutionId);
        TutorGroupAssignment assignment = tutorAssignments.findByIdAndInstitutionIdForUpdate(assignmentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Tutor assignment not found"));
        if (!assignment.isActive()) {
            throw new IllegalArgumentException("Tutor assignment is already inactive");
        }
        assignment.revoke();
        audit.record(actor.getUserId(), "REVOKE_TUTOR_GROUP", "TUTOR_GROUP_ASSIGNMENT",
            assignment.getId().toString(), request.reason().trim());
        return tutorAssignment(assignment,
            userAccount(assignment.getTutorAccountId(), institutionId),
            student(assignment.getStudentId(), institutionId));
    }

    private TeachingDtos.OfferingResponse offering(CourseOffering row) {
        return new TeachingDtos.OfferingResponse(row.getId(), row.getCourseUnitId(), row.getAcademicPeriodId(),
            row.getProgrammeId(), row.getCohort(), row.getCapacity(), row.getAssignedStaffId(), row.isActive(), row.getCampusId());
    }

    private TeachingAssignmentDtos.LecturerSessionResponse session(TeachingSession row) {
        return new TeachingAssignmentDtos.LecturerSessionResponse(row.getId(), row.getOfferingId(), row.getRoomId(),
            row.getLecturerId(), row.getSessionDate(), row.getStartsAt(), row.getEndsAt(),
            row.getSessionType(), row.getStatus());
    }

    private TeachingAssignmentDtos.TutorAssignmentResponse tutorAssignment(
        TutorGroupAssignment assignment, UserAccount tutor, Student student) {
        return new TeachingAssignmentDtos.TutorAssignmentResponse(
            assignment.getId(), assignment.getGroupCode(), assignment.getGroupName(), tutor.getId(),
            tutor.getFirstName() + " " + tutor.getLastName(), student.getId(), student.getStudentNumber(),
            student.getFirstName() + " " + student.getLastName(), assignment.isActive(),
            assignment.getAssignedAt(), assignment.getRevokedAt());
    }

    private UserAccount userAccount(UUID id, UUID institutionId) {
        return userAccounts.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalStateException("Tutor assignment references a missing account"));
    }

    private Student student(UUID id, UUID institutionId) {
        return students.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalStateException("Tutor assignment references a missing student"));
    }

    private TeachingSession requireAssignedSession(
        UUID sessionId, UUID institutionId, UUID lecturerId, boolean forUpdate) {
        TeachingSession session = sessions.findByIdAndInstitutionId(sessionId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Teaching session not found"));
        CourseOffering offering = (forUpdate
                ? offerings.findByIdAndInstitutionIdForUpdate(session.getOfferingId(), institutionId)
                : offerings.findByIdAndInstitutionId(session.getOfferingId(), institutionId))
            .filter(CourseOffering::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Active course offering not found"));
        if (!lecturerId.equals(session.getLecturerId()) && !lecturerId.equals(offering.getAssignedStaffId())) {
            throw new IllegalArgumentException("Teaching session is not assigned to this lecturer");
        }
        return session;
    }

    private void requireRegisteredStudent(UUID studentId, CourseOffering offering, UUID institutionId) {
        Student student = students.findByIdAndInstitutionId(studentId, institutionId)
            .filter(row -> row.getStatus() == StudentStatus.ACTIVE || row.getStatus() == StudentStatus.GRADUATING)
            .orElseThrow(() -> new IllegalArgumentException("Active student not found"));
        if (!student.getProgrammeId().equals(offering.getProgrammeId())
            || !registrations.existsByInstitutionIdAndStudentIdAndOfferingIdAndStatus(
                institutionId, studentId, offering.getId(),
                RegistrationStatus.REGISTERED)) {
            throw new IllegalArgumentException("Student is not registered for this course offering");
        }
    }
}
