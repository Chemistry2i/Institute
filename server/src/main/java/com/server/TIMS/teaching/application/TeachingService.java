package com.server.TIMS.teaching.application;

import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.CourseUnitRepository;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.teaching.api.TeachingDtos;
import com.server.TIMS.teaching.domain.*;
import com.server.TIMS.teaching.repository.*;
import com.server.TIMS.security.TenantUserDetails;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class TeachingService {
    private final RoomRepository rooms;
    private final CourseOfferingRepository offerings;
    private final TeachingSessionRepository sessions;
    private final AttendanceRecordRepository attendance;
    private final AttendanceCorrectionRepository corrections;
    private final CourseUnitRepository courses;
    private final AcademicPeriodRepository periods;
    private final ProgrammeRepository programmes;
    private final AuditService audit;
    private final TeachingStaffAuthorization staffAuthorization;

    public TeachingService(RoomRepository rooms,CourseOfferingRepository offerings,TeachingSessionRepository sessions,
                           AttendanceRecordRepository attendance,AttendanceCorrectionRepository corrections,
                           CourseUnitRepository courses,AcademicPeriodRepository periods,ProgrammeRepository programmes,
                           AuditService audit, TeachingStaffAuthorization staffAuthorization){
        this.rooms=rooms;this.offerings=offerings;this.sessions=sessions;this.attendance=attendance;this.corrections=corrections;
        this.courses=courses;this.periods=periods;this.programmes=programmes;this.audit=audit;this.staffAuthorization=staffAuthorization;
    }

    @Transactional(readOnly=true)
    public List<TeachingDtos.RoomResponse> rooms(){UUID institution=TenantContext.requireInstitutionId();return rooms.findAllByInstitutionId(institution).stream().map(this::room).toList();}
    @Transactional
    public TeachingDtos.RoomResponse createRoom(TeachingDtos.RoomRequest request){
        UUID institution=TenantContext.requireInstitutionId();
        if(request.capacity()<1)throw new IllegalArgumentException("Room capacity must be positive");
        if(rooms.existsByInstitutionIdAndCodeIgnoreCase(institution,request.code().trim()))throw new IllegalArgumentException("Room code is already in use");
        Room room=new Room(request.code().trim(),request.name().trim(),request.location(),request.capacity());room.assignInstitutionId(institution);rooms.save(room);
        audit.record(null,"CREATE","ROOM",room.getId().toString(),"Teaching room created");return room(room);
    }
    @Transactional(readOnly=true)
    public List<TeachingDtos.OfferingResponse> offerings(UUID periodId){UUID institution=TenantContext.requireInstitutionId();return offerings.findAllByInstitutionIdAndAcademicPeriodId(institution,periodId).stream().map(this::offering).toList();}
    @Transactional
    public TeachingDtos.OfferingResponse createOffering(TeachingDtos.OfferingRequest request){
        UUID institution=TenantContext.requireInstitutionId();
        courses.findByIdAndInstitutionId(request.courseUnitId(),institution).filter(row->row.isActive()).orElseThrow(()->new IllegalArgumentException("Course unit not found or inactive"));
        periods.findByIdAndInstitutionId(request.academicPeriodId(),institution).orElseThrow(()->new IllegalArgumentException("Academic period not found"));
        programmes.findByIdAndInstitutionId(request.programmeId(),institution).filter(row->row.isActive()).orElseThrow(()->new IllegalArgumentException("Programme not found or inactive"));
        if(request.assignedStaffId()!=null)staffAuthorization.requireActiveStaffRole(request.assignedStaffId(),institution,"LECTURER");
        if(offerings.existsByInstitutionIdAndCourseUnitIdAndAcademicPeriodIdAndCohort(institution,request.courseUnitId(),request.academicPeriodId(),request.cohort()))throw new IllegalArgumentException("An offering already exists for this course, period, and cohort");
        CourseOffering row=new CourseOffering(request.courseUnitId(),request.academicPeriodId(),request.programmeId(),request.cohort(),request.capacity(),request.assignedStaffId());
        row.assignInstitutionId(institution);offerings.save(row);audit.record(null,"CREATE","COURSE_OFFERING",row.getId().toString(),"Course offering created");return offering(row);
    }
    @Transactional(readOnly=true)
    public List<TeachingDtos.SessionResponse> sessions(java.time.LocalDate date){UUID institution=TenantContext.requireInstitutionId();return sessions.findAllByInstitutionIdAndSessionDate(institution,date).stream().map(this::session).toList();}
    @Transactional
    public TeachingDtos.SessionResponse createSession(TeachingDtos.SessionRequest request){
        UUID institution=TenantContext.requireInstitutionId();
        if(!request.endsAt().isAfter(request.startsAt()))throw new IllegalArgumentException("Session end time must be after start time");
        Room room=rooms.findByIdAndInstitutionId(request.roomId(),institution).filter(Room::isActive).orElseThrow(()->new IllegalArgumentException("Room not found or inactive"));
        CourseOffering offering=offerings.findByIdAndInstitutionId(request.offeringId(),institution).filter(CourseOffering::isActive).orElseThrow(()->new IllegalArgumentException("Course offering not found or inactive"));
        if(request.lecturerId()!=null)staffAuthorization.requireActiveStaffRole(request.lecturerId(),institution,"LECTURER");
        for(TeachingSession existing:sessions.findAllByInstitutionIdAndSessionDate(institution,request.sessionDate())){
            if(existing.getStatus()==TeachingSessionStatus.CANCELLED)continue;
            boolean overlap=request.startsAt().isBefore(existing.getEndsAt())&&request.endsAt().isAfter(existing.getStartsAt());
            if(!overlap)continue;
            if(existing.getRoomId().equals(request.roomId()))throw new IllegalArgumentException("Room conflict: the room is already scheduled");
            if(request.lecturerId()!=null&&request.lecturerId().equals(existing.getLecturerId()))throw new IllegalArgumentException("Lecturer conflict: the lecturer is already scheduled");
            CourseOffering existingOffering=offerings.findByIdAndInstitutionId(existing.getOfferingId(),institution).orElse(null);
            if(existingOffering!=null&&Objects.equals(existingOffering.getCohort(),offering.getCohort())&&
                Objects.equals(existingOffering.getProgrammeId(),offering.getProgrammeId()))throw new IllegalArgumentException("Cohort conflict: the cohort is already scheduled");
        }
        TeachingSession row=new TeachingSession(request.offeringId(),room.getId(),request.lecturerId(),request.sessionDate(),request.startsAt(),request.endsAt(),request.sessionType());
        row.assignInstitutionId(institution);sessions.save(row);audit.record(null,"CREATE","TEACHING_SESSION",row.getId().toString(),"Teaching session scheduled");return session(row);
    }
    @Transactional
    public TeachingDtos.AttendanceResponse recordAttendance(UUID sessionId,TeachingDtos.AttendanceRequest request){
        UUID institution=TenantContext.requireInstitutionId();
        TeachingSession session=sessions.findByIdAndInstitutionId(sessionId,institution).orElseThrow(()->new IllegalArgumentException("Teaching session not found"));
        AttendanceRecord existing=attendance.findByInstitutionIdAndTeachingSessionIdAndStudentId(institution,session.getId(),request.studentId()).orElse(null);
        if(existing!=null){existing.setStatus(request.status());return attendance(existing);}
        AttendanceRecord row=new AttendanceRecord(session.getId(),request.studentId(),request.status(),null);row.assignInstitutionId(institution);attendance.save(row);
        audit.record(null,"RECORD","ATTENDANCE",row.getId().toString(),"Attendance recorded");return attendance(row);
    }
    @Transactional(readOnly=true)
    public List<TeachingDtos.AttendanceResponse> attendance(UUID sessionId){UUID institution=TenantContext.requireInstitutionId();return attendance.findAllByInstitutionIdAndTeachingSessionId(institution,sessionId).stream().map(this::attendance).toList();}
    @Transactional
    public TeachingDtos.CorrectionResponse requestCorrection(TeachingDtos.CorrectionRequest request){
        UUID institution=TenantContext.requireInstitutionId();
        AttendanceRecord record=attendance.findByIdAndInstitutionId(request.attendanceRecordId(),institution).orElseThrow(()->new IllegalArgumentException("Attendance record not found"));
        AttendanceCorrection row=new AttendanceCorrection(record.getId(),request.requestedStatus(),request.reason().trim(),null);row.assignInstitutionId(institution);corrections.save(row);
        audit.record(null,"REQUEST_CORRECTION","ATTENDANCE",row.getId().toString(),"Attendance correction requested");return correction(row);
    }
    @Transactional(readOnly=true)
    public List<TeachingDtos.CorrectionResponse> corrections(){UUID institution=TenantContext.requireInstitutionId();return corrections.findAllByInstitutionId(institution).stream().map(this::correction).toList();}
    @Transactional
    public TeachingDtos.CorrectionResponse decideCorrection(UUID id,TeachingDtos.CorrectionDecision decision){
        UUID institution=TenantContext.requireInstitutionId();
        AttendanceCorrection row=corrections.findByIdAndInstitutionId(id,institution).orElseThrow(()->new IllegalArgumentException("Correction request not found"));
        UUID reviewer=actorId();
        if(decision.approved()){AttendanceRecord record=attendance.findByIdAndInstitutionId(row.getAttendanceRecordId(),institution).orElseThrow(()->new IllegalArgumentException("Attendance record not found"));record.setStatus(row.getRequestedStatus());row.approve(reviewer,decision.note().trim());}
        else row.reject(reviewer,decision.note().trim());
        audit.record(reviewer,decision.approved()?"APPROVE_CORRECTION":"REJECT_CORRECTION","ATTENDANCE_CORRECTION",id.toString(),"Attendance correction reviewed: "+decision.note().trim());return correction(row);
    }
    private TeachingDtos.RoomResponse room(Room r){return new TeachingDtos.RoomResponse(r.getId(),r.getCode(),r.getName(),r.getLocation(),r.getCapacity(),r.isActive());}
    private TeachingDtos.OfferingResponse offering(CourseOffering r){return new TeachingDtos.OfferingResponse(r.getId(),r.getCourseUnitId(),r.getAcademicPeriodId(),r.getProgrammeId(),r.getCohort(),r.getCapacity(),r.getAssignedStaffId(),r.isActive());}
    private TeachingDtos.SessionResponse session(TeachingSession r){return new TeachingDtos.SessionResponse(r.getId(),r.getOfferingId(),r.getRoomId(),r.getLecturerId(),r.getSessionDate(),r.getStartsAt(),r.getEndsAt(),r.getSessionType(),r.getStatus());}
    private TeachingDtos.AttendanceResponse attendance(AttendanceRecord r){return new TeachingDtos.AttendanceResponse(r.getId(),r.getTeachingSessionId(),r.getStudentId(),r.getStatus());}
    private TeachingDtos.CorrectionResponse correction(AttendanceCorrection r){return new TeachingDtos.CorrectionResponse(r.getId(),r.getAttendanceRecordId(),r.getRequestedStatus(),r.getReason(),r.getStatus(),r.getReviewedBy(),r.getReviewedAt(),r.getReviewNote());}
    private UUID actorId(){
        Object principal=SecurityContextHolder.getContext().getAuthentication()==null?null:SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if(principal instanceof TenantUserDetails user)return user.getUserId();
        throw new IllegalStateException("Authenticated attendance reviewer is required");
    }
}
