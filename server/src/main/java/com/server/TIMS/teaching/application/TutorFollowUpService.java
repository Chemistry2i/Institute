package com.server.TIMS.teaching.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.teaching.api.TutorFollowUpDtos;
import com.server.TIMS.teaching.domain.AttendanceRecord;
import com.server.TIMS.teaching.domain.CourseOffering;
import com.server.TIMS.teaching.domain.TutorGroupAssignment;
import com.server.TIMS.teaching.domain.TutorFollowUpStatus;
import com.server.TIMS.teaching.domain.TutorSupportFollowUp;
import com.server.TIMS.teaching.domain.TeachingSession;
import com.server.TIMS.teaching.repository.AttendanceRecordRepository;
import com.server.TIMS.teaching.repository.CourseOfferingRepository;
import com.server.TIMS.teaching.repository.TutorGroupAssignmentRepository;
import com.server.TIMS.teaching.repository.TutorSupportFollowUpRepository;
import com.server.TIMS.teaching.repository.TeachingSessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class TutorFollowUpService {
    private final TutorGroupAssignmentRepository assignments;
    private final TutorSupportFollowUpRepository followUps;
    private final AttendanceRecordRepository attendance;
    private final TeachingSessionRepository sessions;
    private final CourseOfferingRepository offerings;
    private final StudentRepository students;
    private final TeachingStaffAuthorization staffAuthorization;
    private final AuditService audit;

    public TutorFollowUpService(TutorGroupAssignmentRepository assignments,
                                TutorSupportFollowUpRepository followUps, AttendanceRecordRepository attendance,
                                TeachingSessionRepository sessions, CourseOfferingRepository offerings,
                                StudentRepository students,
                                TeachingStaffAuthorization staffAuthorization, AuditService audit) {
        this.assignments = assignments;
        this.followUps = followUps;
        this.attendance = attendance;
        this.sessions = sessions;
        this.offerings = offerings;
        this.students = students;
        this.staffAuthorization = staffAuthorization;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<TutorFollowUpDtos.Response> myFollowUps() {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID tutorId = currentTutor(institutionId).getUserId();
        Map<UUID, TutorGroupAssignment> activeAssignments = assignments
            .findAllByInstitutionIdAndTutorAccountIdAndActiveTrueOrderByGroupCodeAscGroupNameAsc(institutionId, tutorId)
            .stream()
            .collect(Collectors.toMap(TutorGroupAssignment::getId, Function.identity()));
        if (activeAssignments.isEmpty()) {
            return List.of();
        }
        return followUps
            .findAllByInstitutionIdAndTutorAccountIdAndGroupAssignmentIdInOrderByCreatedAtDesc(
                institutionId, tutorId, List.copyOf(activeAssignments.keySet()))
            .stream()
            .map(followUp -> response(followUp,
                activeAssignments.get(followUp.getGroupAssignmentId()),
                student(followUp.getStudentId(), institutionId)))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<TutorFollowUpDtos.AttendanceResponse> myAttendance() {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID tutorId = currentTutor(institutionId).getUserId();
        List<UUID> studentIds = assignments
            .findAllByInstitutionIdAndTutorAccountIdAndActiveTrueOrderByGroupCodeAscGroupNameAsc(institutionId, tutorId)
            .stream()
            .map(TutorGroupAssignment::getStudentId)
            .distinct()
            .toList();
        if (studentIds.isEmpty()) {
            return List.of();
        }

        List<AttendanceRecord> records = attendance
            .findAllByInstitutionIdAndStudentIdInOrderByRecordedAtDesc(institutionId, studentIds);
        List<UUID> sessionIds = records.stream()
            .map(AttendanceRecord::getTeachingSessionId)
            .distinct()
            .toList();
        List<TeachingSession> assignedSessions = sessionIds.isEmpty()
            ? List.of()
            : sessions.findAllByInstitutionIdAndIdIn(institutionId, sessionIds);
        Map<UUID, TeachingSession> sessionsById = assignedSessions.stream()
            .collect(Collectors.toMap(TeachingSession::getId, Function.identity()));
        List<UUID> offeringIds = assignedSessions.stream()
            .map(TeachingSession::getOfferingId)
            .distinct()
            .toList();
        Map<UUID, CourseOffering> offeringsById = offeringIds.isEmpty()
            ? Map.of()
            : offerings.findAllByInstitutionIdAndIdIn(institutionId, offeringIds).stream()
                .collect(Collectors.toMap(CourseOffering::getId, Function.identity()));
        Map<UUID, Student> studentsById = students.findAllByInstitutionIdAndIdIn(institutionId, studentIds).stream()
            .collect(Collectors.toMap(Student::getId, Function.identity()));

        return records.stream()
            .map(record -> {
                TeachingSession session = sessionsById.get(record.getTeachingSessionId());
                if (session == null) {
                    throw new IllegalStateException("Attendance record references a missing teaching session");
                }
                CourseOffering offering = offeringsById.get(session.getOfferingId());
                Student student = studentsById.get(record.getStudentId());
                if (offering == null || student == null) {
                    throw new IllegalStateException("Attendance record references a missing offering or student");
                }
                return new TutorFollowUpDtos.AttendanceResponse(
                    student.getId(), student.getStudentNumber(), student.getFirstName() + " " + student.getLastName(),
                    session.getId(), session.getSessionDate(), offering.getId(), offering.getCourseUnitId(),
                    record.getStatus());
            })
            .toList();
    }

    @Transactional
    public TutorFollowUpDtos.Response create(TutorFollowUpDtos.CreateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        TenantUserDetails tutor = currentTutor(institutionId);
        TutorGroupAssignment assignment = assignments.findActiveByIdForTutorUpdate(
                request.groupAssignmentId(), institutionId, tutor.getUserId())
            .orElseThrow(() -> new IllegalArgumentException("Active tutor assignment not found"));
        TutorSupportFollowUp followUp = new TutorSupportFollowUp(
            assignment.getId(), tutor.getUserId(), assignment.getStudentId(),
            request.subject().trim(), request.summary().trim(), request.dueDate(), tutor.getUserId());
        followUp.assignInstitutionId(institutionId);
        followUps.save(followUp);
        audit.record(tutor.getUserId(), "CREATE_TUTOR_FOLLOWUP", "TUTOR_SUPPORT_FOLLOWUP",
            followUp.getId().toString(), "Tutor follow-up created for group " + assignment.getGroupCode());
        return response(followUp, assignment, student(assignment.getStudentId(), institutionId));
    }

    @Transactional
    public TutorFollowUpDtos.Response complete(UUID followUpId, TutorFollowUpDtos.CompleteRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        TenantUserDetails tutor = currentTutor(institutionId);
        TutorSupportFollowUp followUp = followUps.findByIdForTutorUpdate(
                followUpId, institutionId, tutor.getUserId())
            .orElseThrow(() -> new IllegalArgumentException("Tutor follow-up not found"));
        TutorGroupAssignment assignment = assignments.findActiveByIdForTutorUpdate(
                followUp.getGroupAssignmentId(), institutionId, tutor.getUserId())
            .filter(row -> row.getStudentId().equals(followUp.getStudentId()))
            .orElseThrow(() -> new IllegalArgumentException("Active tutor assignment not found"));
        if (followUp.getStatus() != TutorFollowUpStatus.OPEN) {
            throw new IllegalArgumentException("Tutor follow-up is already complete");
        }
        followUp.complete(tutor.getUserId(), request.note().trim());
        audit.record(tutor.getUserId(), "COMPLETE_TUTOR_FOLLOWUP", "TUTOR_SUPPORT_FOLLOWUP",
            followUp.getId().toString(), "Tutor follow-up completed for group " + assignment.getGroupCode());
        return response(followUp, assignment, student(followUp.getStudentId(), institutionId));
    }

    private TenantUserDetails currentTutor(UUID institutionId) {
        staffAuthorization.requireCurrentStaffRole(institutionId, "CLASS_TUTOR");
        return staffAuthorization.currentUser(institutionId);
    }

    private Student student(UUID studentId, UUID institutionId) {
        return students.findByIdAndInstitutionId(studentId, institutionId)
            .orElseThrow(() -> new IllegalStateException("Tutor follow-up references a missing student"));
    }

    private TutorFollowUpDtos.Response response(
        TutorSupportFollowUp followUp, TutorGroupAssignment assignment, Student student) {
        return new TutorFollowUpDtos.Response(
            followUp.getId(), assignment.getId(), assignment.getGroupCode(), assignment.getGroupName(),
            student.getId(), student.getStudentNumber(), student.getFirstName() + " " + student.getLastName(),
            followUp.getSubject(), followUp.getSummary(), followUp.getDueDate(), followUp.getStatus(),
            followUp.getCreatedAt(), followUp.getCompletedAt(), followUp.getCompletionNote());
    }
}
