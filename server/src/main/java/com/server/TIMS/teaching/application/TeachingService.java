package com.server.TIMS.teaching.application;

import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.CourseUnitRepository;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.teaching.api.TeachingDtos;
import com.server.TIMS.teaching.domain.*;
import com.server.TIMS.teaching.repository.*;
import com.server.TIMS.registration.domain.RegistrationStatus;
import com.server.TIMS.registration.repository.CourseRegistrationRepository;
import com.server.TIMS.security.TenantUserDetails;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.access.AccessDeniedException;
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
    private com.server.TIMS.governance.application.OrganisationalScopeService scopeService;
    private final CourseRegistrationRepository registrations;
    private com.server.TIMS.teaching.repository.LecturerContractualLoadRepository contractualLoads;

    public TeachingService(RoomRepository rooms,CourseOfferingRepository offerings,TeachingSessionRepository sessions,
                           AttendanceRecordRepository attendance,AttendanceCorrectionRepository corrections,
                           CourseUnitRepository courses,AcademicPeriodRepository periods,ProgrammeRepository programmes,
                           AuditService audit, TeachingStaffAuthorization staffAuthorization,
                           CourseRegistrationRepository registrations){
        this.rooms=rooms;this.offerings=offerings;this.sessions=sessions;this.attendance=attendance;this.corrections=corrections;
        this.courses=courses;this.periods=periods;this.programmes=programmes;this.audit=audit;
        this.staffAuthorization=staffAuthorization;this.registrations=registrations;
    }

    @org.springframework.beans.factory.annotation.Autowired(required=false)
    public void setContractualLoadRepository(
            com.server.TIMS.teaching.repository.LecturerContractualLoadRepository contractualLoads) {
        this.contractualLoads = contractualLoads;
    }

    @org.springframework.beans.factory.annotation.Autowired(required=false)
    public void setOrganisationalScopeService(
            com.server.TIMS.governance.application.OrganisationalScopeService scopeService) {
        this.scopeService = scopeService;
    }

    @Transactional(readOnly=true)
    public List<TeachingDtos.RoomResponse> rooms(){UUID institution=TenantContext.requireInstitutionId();return rooms.findAllByInstitutionId(institution).stream().map(this::room).toList();}
    @Transactional
    public TeachingDtos.RoomResponse createRoom(TeachingDtos.RoomRequest request){
        UUID institution=TenantContext.requireInstitutionId();
        requireInstitutionWideTimetableScope();
        if(request.capacity()<1)throw new IllegalArgumentException("Room capacity must be positive");
        if(rooms.existsByInstitutionIdAndCodeIgnoreCase(institution,request.code().trim()))throw new IllegalArgumentException("Room code is already in use");
        Room room=new Room(request.code().trim(),request.name().trim(),request.location(),request.capacity());room.assignInstitutionId(institution);rooms.save(room);
        audit.record(null,"CREATE","ROOM",room.getId().toString(),"Teaching room created");return room(room);
    }
    @Transactional
    public TeachingDtos.BulkRoomResponse createRoomsBulk(TeachingDtos.BulkRoomRequest request){
        UUID institution=TenantContext.requireInstitutionId();
        requireInstitutionWideTimetableScope();
        if(request.endNumber()<request.startNumber())throw new IllegalArgumentException("End number must be greater than or equal to start number");
        int requested=request.endNumber()-request.startNumber()+1;
        if(requested>2000)throw new IllegalArgumentException("Generate at most 2,000 rooms per batch");
        String prefix=request.wingPrefix()==null?"":request.wingPrefix().trim();
        String sep=request.separator()==null?"":request.separator();
        String namePrefix=request.namePrefix()==null||request.namePrefix().isBlank()?"Room ":request.namePrefix().trim()+" ";
        String location=request.location()==null?"":request.location().trim();
        int pad=Math.max(0,Math.min(6,request.zeroPad()));
        int created=0,skipped=0;
        java.util.List<String> samples=new java.util.ArrayList<>();
        java.util.List<Room> toSave=new java.util.ArrayList<>();
        java.util.Set<String> existing=new java.util.HashSet<>();
        rooms.findAllByInstitutionId(institution).forEach(r->existing.add(r.getCode().toUpperCase()));
        for(int n=request.startNumber();n<=request.endNumber();n++){
            String num=pad>0?String.format("%0"+pad+"d",n):String.valueOf(n);
            String code=(prefix.isEmpty()?num:prefix+sep+num).trim();
            if(code.length()>24)throw new IllegalArgumentException("Generated room code exceeds 24 characters: "+code);
            if(samples.size()<8)samples.add(code);
            if(!existing.add(code.toUpperCase())){skipped++;continue;}
            String name=namePrefix+code;
            if(name.length()>150)name=name.substring(0,150);
            Room room=new Room(code,name,location.isEmpty()?null:location,request.capacity());
            room.assignInstitutionId(institution);
            toSave.add(room);
            created++;
        }
        if(!toSave.isEmpty())rooms.saveAll(toSave);
        audit.record(null,"BULK_CREATE","ROOM",institution.toString(),"Bulk created "+created+" rooms (skipped "+skipped+")");
        return new TeachingDtos.BulkRoomResponse(requested,created,skipped,samples);
    }
    @Transactional(readOnly=true)
    public List<TeachingDtos.OfferingResponse> offerings(UUID periodId){UUID institution=TenantContext.requireInstitutionId();Set<UUID> accessible=accessibleProgrammeIds();return offerings.findAllByInstitutionIdAndAcademicPeriodId(institution,periodId).stream().filter(row->accessible==null||accessible.contains(row.getProgrammeId())).map(this::offering).toList();}
    @Transactional
    public TeachingDtos.OfferingResponse createOffering(TeachingDtos.OfferingRequest request){
        UUID institution=TenantContext.requireInstitutionId();
        requireProgrammeScope(request.programmeId());
        var course = courses.findByIdAndInstitutionId(request.courseUnitId(),institution).filter(row->row.isActive()).orElseThrow(()->new IllegalArgumentException("Course unit not found or inactive"));
        if (!request.programmeId().equals(course.getProgrammeId())) {
            throw new IllegalArgumentException("Course unit does not belong to the selected programme");
        }
        periods.findByIdAndInstitutionId(request.academicPeriodId(),institution).orElseThrow(()->new IllegalArgumentException("Academic period not found"));
        programmes.findByIdAndInstitutionId(request.programmeId(),institution).filter(row->row.isActive()).orElseThrow(()->new IllegalArgumentException("Programme not found or inactive"));
        if(request.assignedStaffId()!=null)staffAuthorization.requireActiveStaffRole(request.assignedStaffId(),institution,"LECTURER");
        if(offerings.existsByInstitutionIdAndCourseUnitIdAndAcademicPeriodIdAndCohort(institution,request.courseUnitId(),request.academicPeriodId(),request.cohort()))throw new IllegalArgumentException("An offering already exists for this course, period, and cohort");
        CourseOffering row=new CourseOffering(request.courseUnitId(),request.academicPeriodId(),request.programmeId(),request.cohort(),request.capacity(),request.assignedStaffId());
        row.assignCampus(request.campusId());
        row.assignInstitutionId(institution);offerings.save(row);audit.record(null,"CREATE","COURSE_OFFERING",row.getId().toString(),"Course offering created");return offering(row);
    }
    @Transactional(readOnly=true)
    public List<TeachingDtos.SessionResponse> sessions(java.time.LocalDate date){UUID institution=TenantContext.requireInstitutionId();Set<UUID> accessible=accessibleProgrammeIds();Map<UUID,CourseOffering> offeringById=offerings.findAllByInstitutionId(institution).stream().collect(java.util.stream.Collectors.toMap(CourseOffering::getId,row->row));return sessions.findAllByInstitutionIdAndSessionDate(institution,date).stream().filter(session->{CourseOffering offering=offeringById.get(session.getOfferingId());return offering!=null&&(accessible==null||accessible.contains(offering.getProgrammeId()));}).map(this::session).toList();}
    @Transactional
    public java.util.Map<String,Object> solveTimetable(UUID academicPeriodId, java.time.LocalDate date,
                                                       java.time.LocalTime startsAt, java.time.LocalTime endsAt) {
        return solveTimetable(academicPeriodId, date, startsAt, endsAt, TeachingSessionType.LECTURE);
    }

    @Transactional
    public java.util.Map<String,Object> solveTimetable(UUID academicPeriodId, java.time.LocalDate date,
                                                       java.time.LocalTime startsAt, java.time.LocalTime endsAt,
                                                       TeachingSessionType sessionType) {
        UUID institution = TenantContext.requireInstitutionId();
        Set<UUID> accessibleProgrammeIds = accessibleProgrammeIds();
        var period = periods.findByIdAndInstitutionId(academicPeriodId, institution)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        if (date.isBefore(period.getStartsOn()) || date.isAfter(period.getEndsOn())) {
            throw new IllegalArgumentException("Timetable date must be within its academic period");
        }
        java.util.List<CourseOffering> allOfferingRows = offerings.findAllByInstitutionIdAndAcademicPeriodId(institution, academicPeriodId);
        java.util.List<CourseOffering> offeringRows = allOfferingRows.stream()
            .filter(offering -> accessibleProgrammeIds == null || accessibleProgrammeIds.contains(offering.getProgrammeId()))
            .toList();
        Map<UUID, CourseOffering> offeringById = offerings.findAllByInstitutionId(institution).stream()
            .collect(java.util.stream.Collectors.toMap(CourseOffering::getId, row -> row));
        java.util.List<Room> availableRooms = rooms.findAllByInstitutionIdAndActiveTrue(institution);
        java.util.List<TeachingSession> scheduled = sessions.findAllByInstitutionIdAndSessionDate(institution, date);
        int created = 0;
        java.util.List<String> conflicts = new java.util.ArrayList<>();
        java.time.Duration duration = java.time.Duration.between(startsAt, endsAt);
        if (duration.isNegative() || duration.isZero()) throw new IllegalArgumentException("Invalid timetable window");
        for (CourseOffering offering : offeringRows) {
            if (!offering.isActive()) continue;
            boolean alreadyScheduled = scheduled.stream().anyMatch(row ->
                row.getOfferingId().equals(offering.getId()) && row.getStatus() != TeachingSessionStatus.CANCELLED);
            if (alreadyScheduled) continue;
            boolean cohortConflict = scheduled.stream()
                .filter(row -> row.getStatus() != TeachingSessionStatus.CANCELLED)
                .filter(row -> startsAt.isBefore(row.getEndsAt()) && endsAt.isAfter(row.getStartsAt()))
                .anyMatch(row -> {
                    CourseOffering existing = offeringById.get(row.getOfferingId());
                    return existing != null
                        && java.util.Objects.equals(existing.getProgrammeId(), offering.getProgrammeId())
                        && java.util.Objects.equals(existing.getCohort(), offering.getCohort());
                });
            if (cohortConflict) {
                conflicts.add(offering.getId().toString());
                continue;
            }
            Room room = availableRooms.stream()
                .filter(candidate -> candidate.getCapacity() >= offering.getCapacity())
                .filter(candidate -> scheduled.stream().filter(row ->
                        row.getStatus() != TeachingSessionStatus.CANCELLED
                            && row.getRoomId().equals(candidate.getId()))
                    .noneMatch(row -> startsAt.isBefore(row.getEndsAt()) && endsAt.isAfter(row.getStartsAt())))
                .filter(candidate -> offering.getAssignedStaffId() == null || scheduled.stream()
                    .filter(row -> row.getStatus() != TeachingSessionStatus.CANCELLED)
                    .noneMatch(row -> java.util.Objects.equals(row.getLecturerId(),
                        offering.getAssignedStaffId())
                        && startsAt.isBefore(row.getEndsAt()) && endsAt.isAfter(row.getStartsAt())))
                .findFirst().orElse(null);
            if (room == null) {
                conflicts.add(offering.getId().toString());
                continue;
            }
            TeachingSession solved = new TeachingSession(offering.getId(), room.getId(),
                offering.getAssignedStaffId(), date, startsAt, endsAt, sessionType);
            solved.assignInstitutionId(institution);
            sessions.save(solved);
            scheduled.add(solved);
            created++;
        }
        audit.record(null, "SOLVE_TIMETABLE", "TIMETABLE", academicPeriodId.toString(),
            "Clash-aware timetable solver created " + created + " sessions");
        return java.util.Map.of("createdSessions", created, "conflictOfferingIds", conflicts);
    }
    @Transactional
    public TeachingDtos.SessionResponse createSession(TeachingDtos.SessionRequest request){
        UUID institution=TenantContext.requireInstitutionId();
        if(!request.endsAt().isAfter(request.startsAt()))throw new IllegalArgumentException("Session end time must be after start time");
        Room room=rooms.findByIdAndInstitutionId(request.roomId(),institution).filter(Room::isActive).orElseThrow(()->new IllegalArgumentException("Room not found or inactive"));
        CourseOffering offering=offerings.findByIdAndInstitutionId(request.offeringId(),institution).filter(CourseOffering::isActive).orElseThrow(()->new IllegalArgumentException("Course offering not found or inactive"));
        requireProgrammeScope(offering.getProgrammeId());
        var period = periods.findByIdAndInstitutionId(offering.getAcademicPeriodId(), institution)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        if (request.sessionDate().isBefore(period.getStartsOn()) || request.sessionDate().isAfter(period.getEndsOn())) {
            throw new IllegalArgumentException("Teaching session must be scheduled within its academic period");
        }
        if (room.getCapacity() < offering.getCapacity()) {
            throw new IllegalArgumentException("Room capacity is below the course offering capacity");
        }
        UUID lecturerId = request.lecturerId() == null ? offering.getAssignedStaffId() : request.lecturerId();
        if(lecturerId!=null)staffAuthorization.requireActiveStaffRole(lecturerId,institution,"LECTURER");
        Map<UUID, CourseOffering> offeringById = offerings.findAllByInstitutionId(institution).stream()
            .collect(java.util.stream.Collectors.toMap(CourseOffering::getId, row -> row));
        for(TeachingSession existing:sessions.findAllByInstitutionIdAndSessionDate(institution,request.sessionDate())){
            if(existing.getStatus()==TeachingSessionStatus.CANCELLED)continue;
            boolean overlap=request.startsAt().isBefore(existing.getEndsAt())&&request.endsAt().isAfter(existing.getStartsAt());
            if(!overlap)continue;
            if(existing.getRoomId().equals(request.roomId()))throw new IllegalArgumentException("Room conflict: the room is already scheduled");
            if(lecturerId!=null&&lecturerId.equals(existing.getLecturerId()))throw new IllegalArgumentException("Lecturer conflict: the lecturer is already scheduled");
            CourseOffering existingOffering=offeringById.get(existing.getOfferingId());
            if(existingOffering!=null&&Objects.equals(existingOffering.getCohort(),offering.getCohort())&&
                Objects.equals(existingOffering.getProgrammeId(),offering.getProgrammeId()))throw new IllegalArgumentException("Cohort conflict: the cohort is already scheduled");
        }
        TeachingSession row=new TeachingSession(request.offeringId(),room.getId(),lecturerId,request.sessionDate(),request.startsAt(),request.endsAt(),request.sessionType());
        row.assignInstitutionId(institution);sessions.save(row);audit.record(null,"CREATE","TEACHING_SESSION",row.getId().toString(),"Teaching session scheduled");return session(row);
    }

    @Transactional(readOnly=true)
    public List<TeachingDtos.LecturerWorkloadResponse> lecturerWorkload(UUID periodId) {
        UUID institution = TenantContext.requireInstitutionId();
        var period = periods.findByIdAndInstitutionId(periodId, institution)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        Set<UUID> accessibleProgrammeIds = accessibleProgrammeIds();
        List<CourseOffering> periodOfferings = offerings.findAllByInstitutionIdAndAcademicPeriodId(institution, periodId).stream()
            .filter(offering -> accessibleProgrammeIds == null || accessibleProgrammeIds.contains(offering.getProgrammeId()))
            .toList();
        List<UUID> offeringIds = periodOfferings.stream()
            .map(CourseOffering::getId).toList();
        Set<UUID> scopedIds = new HashSet<>(offeringIds);
        Set<UUID> scopedLecturerIds = periodOfferings.stream().map(CourseOffering::getAssignedStaffId)
            .filter(Objects::nonNull).collect(java.util.stream.Collectors.toSet());
        Map<UUID, Long> minutesByLecturer = new HashMap<>();
        for (TeachingSession session : sessions.findAllByInstitutionId(institution)) {
            if (session.getStatus() == TeachingSessionStatus.CANCELLED || session.getLecturerId() == null
                || !scopedIds.contains(session.getOfferingId())
                || session.getSessionDate().isBefore(period.getStartsOn())
                || session.getSessionDate().isAfter(period.getEndsOn())) continue;
            long minutes = java.time.Duration.between(session.getStartsAt(), session.getEndsAt()).toMinutes();
            minutesByLecturer.merge(session.getLecturerId(), minutes, Long::sum);
        }
        Map<UUID, java.math.BigDecimal> contractualHoursByLecturer = new HashMap<>();
        if (contractualLoads != null) {
            contractualLoads.findAllByInstitutionIdAndAcademicPeriodId(institution, periodId)
                .stream().filter(row -> accessibleProgrammeIds == null || scopedLecturerIds.contains(row.getLecturerId()))
                .forEach(row -> contractualHoursByLecturer.put(row.getLecturerId(), row.getContractualContactHours()));
        }
        Set<UUID> lecturerIds = new HashSet<>(minutesByLecturer.keySet());
        lecturerIds.addAll(contractualHoursByLecturer.keySet());
        return lecturerIds.stream().sorted()
            .map(lecturerId -> {
                long minutes = minutesByLecturer.getOrDefault(lecturerId, 0L);
                double scheduledHours = minutes / 60.0;
                java.math.BigDecimal target = contractualHoursByLecturer.get(lecturerId);
                String status = "CONTRACTUAL_PLAN_UNAVAILABLE";
                if (target != null) {
                    java.math.BigDecimal actual = java.math.BigDecimal.valueOf(minutes)
                        .divide(java.math.BigDecimal.valueOf(60), 2, java.math.RoundingMode.HALF_UP);
                    int comparison = actual.compareTo(target);
                    status = comparison < 0 ? "UNDER_ALLOCATED"
                        : comparison > 0 ? "OVER_ALLOCATED" : "ON_TARGET";
                }
                return new TeachingDtos.LecturerWorkloadResponse(lecturerId, scheduledHours,
                    target == null ? null : target.doubleValue(), status);
            }).toList();
    }

    @Transactional
    public TeachingDtos.LecturerWorkloadResponse setContractualWorkload(
            TeachingDtos.ContractualWorkloadRequest request) {
        UUID institution = TenantContext.requireInstitutionId();
        if (contractualLoads == null) {
            throw new IllegalStateException("Contractual workload storage is unavailable");
        }
        periods.findByIdAndInstitutionId(request.academicPeriodId(), institution)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        Set<UUID> accessible = accessibleProgrammeIds();
        boolean hasScopedAssignment = offerings.findAllByInstitutionIdAndAcademicPeriodId(institution, request.academicPeriodId())
            .stream().anyMatch(offering -> request.lecturerId().equals(offering.getAssignedStaffId())
                && (accessible == null || accessible.contains(offering.getProgrammeId())));
        if (!hasScopedAssignment) {
            throw new AccessDeniedException("You can only set workload targets for lecturers assigned within your scope");
        }
        staffAuthorization.requireActiveStaffRole(request.lecturerId(), institution, "LECTURER");
        UUID actor = actorId();
        LecturerContractualLoad load = contractualLoads
            .findByInstitutionIdAndAcademicPeriodIdAndLecturerId(
                institution, request.academicPeriodId(), request.lecturerId())
            .orElse(null);
        if (load == null) {
            load = new LecturerContractualLoad(
                request.academicPeriodId(), request.lecturerId(), request.contractualHours(), actor);
            load.assignInstitutionId(institution);
        } else {
            load.update(request.contractualHours(), actor);
        }
        contractualLoads.save(load);
        audit.record(actor, "SET_CONTRACTUAL_WORKLOAD", "LECTURER_WORKLOAD",
            request.lecturerId().toString(), "Contractual contact hours updated for period "
                + request.academicPeriodId());
        return lecturerWorkload(request.academicPeriodId()).stream()
            .filter(row -> row.lecturerId().equals(request.lecturerId()))
            .findFirst().orElseThrow();
    }

    @Transactional(readOnly=true)
    public List<TeachingDtos.RoomUtilizationResponse> roomUtilization(UUID periodId) {
        UUID institution = TenantContext.requireInstitutionId();
        var period = periods.findByIdAndInstitutionId(periodId, institution)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        Set<UUID> accessible = accessibleProgrammeIds();
        List<CourseOffering> periodOfferings = offerings.findAllByInstitutionIdAndAcademicPeriodId(institution, periodId).stream()
            .filter(offering -> accessible == null || accessible.contains(offering.getProgrammeId()))
            .toList();
        Map<UUID, CourseOffering> byId = new HashMap<>();
        periodOfferings.forEach(row -> byId.put(row.getId(), row));
        Map<UUID, Room> roomsById = rooms.findAllByInstitutionId(institution).stream()
            .collect(java.util.stream.Collectors.toMap(Room::getId, row -> row));
        Map<UUID, long[]> totals = new HashMap<>();
        for (TeachingSession session : sessions.findAllByInstitutionId(institution)) {
            if (session.getStatus() == TeachingSessionStatus.CANCELLED
                || session.getSessionDate().isBefore(period.getStartsOn())
                || session.getSessionDate().isAfter(period.getEndsOn())
                || !byId.containsKey(session.getOfferingId())) continue;
            Room room = roomsById.get(session.getRoomId());
            if (room == null) continue;
            long enrolled = registrations.countByInstitutionIdAndOfferingIdAndStatus(
                institution, session.getOfferingId(), RegistrationStatus.REGISTERED);
            long[] row = totals.computeIfAbsent(room.getId(), ignored -> new long[3]);
            row[0]++;
            row[1] += Math.min(room.getCapacity(), byId.get(session.getOfferingId()).getCapacity());
            row[2] += Math.min(enrolled, room.getCapacity());
        }
        roomsById.values().stream().filter(Room::isActive)
            .forEach(room -> totals.putIfAbsent(room.getId(), new long[3]));
        return totals.entrySet().stream().map(entry -> {
            Room room = Objects.requireNonNull(roomsById.get(entry.getKey()));
            long[] values = entry.getValue();
            double utilization = values[1] == 0 ? 0 : values[2] * 100.0 / values[1];
            return new TeachingDtos.RoomUtilizationResponse(room.getId(), room.getCode(), room.getCapacity(),
                values[0], values[1], values[2], utilization);
        }).toList();
    }
    @Transactional
    public TeachingDtos.AttendanceResponse recordAttendance(UUID sessionId,TeachingDtos.AttendanceRequest request){
        UUID institution=TenantContext.requireInstitutionId();
        TeachingSession session=sessions.findByIdAndInstitutionId(sessionId,institution).orElseThrow(()->new IllegalArgumentException("Teaching session not found"));
        assertSessionScope(session, institution);
        AttendanceRecord existing=attendance.findByInstitutionIdAndTeachingSessionIdAndStudentId(institution,session.getId(),request.studentId()).orElse(null);
        if(existing!=null){existing.setStatus(request.status());return attendance(existing);}
        AttendanceRecord row=new AttendanceRecord(session.getId(),request.studentId(),request.status(),null);row.assignInstitutionId(institution);attendance.save(row);
        audit.record(null,"RECORD","ATTENDANCE",row.getId().toString(),"Attendance recorded");return attendance(row);
    }
    @Transactional(readOnly=true)
    public List<TeachingDtos.AttendanceResponse> attendance(UUID sessionId){UUID institution=TenantContext.requireInstitutionId();TeachingSession session=sessions.findByIdAndInstitutionId(sessionId,institution).orElseThrow(()->new IllegalArgumentException("Teaching session not found"));assertSessionScope(session,institution);return attendance.findAllByInstitutionIdAndTeachingSessionId(institution,sessionId).stream().map(this::attendance).toList();}
    @Transactional
    public TeachingDtos.CorrectionResponse requestCorrection(TeachingDtos.CorrectionRequest request){
        UUID institution=TenantContext.requireInstitutionId();
        AttendanceRecord record=attendance.findByIdAndInstitutionId(request.attendanceRecordId(),institution).orElseThrow(()->new IllegalArgumentException("Attendance record not found"));
        TeachingSession session=sessions.findByIdAndInstitutionId(record.getTeachingSessionId(),institution).orElseThrow(()->new IllegalArgumentException("Teaching session not found"));
        assertSessionScope(session, institution);
        AttendanceCorrection row=new AttendanceCorrection(record.getId(),request.requestedStatus(),request.reason().trim(),null);row.assignInstitutionId(institution);corrections.save(row);
        audit.record(null,"REQUEST_CORRECTION","ATTENDANCE",row.getId().toString(),"Attendance correction requested");return correction(row);
    }
    @Transactional(readOnly=true)
    public List<TeachingDtos.CorrectionResponse> corrections(){UUID institution=TenantContext.requireInstitutionId();Set<UUID> accessible=accessibleProgrammeIds();List<AttendanceCorrection> rows=corrections.findAllByInstitutionId(institution);if(accessible==null)return rows.stream().map(this::correction).toList();Map<UUID,AttendanceRecord> recordById=attendance.findAllByInstitutionId(institution).stream().collect(java.util.stream.Collectors.toMap(AttendanceRecord::getId,row->row));Map<UUID,TeachingSession> sessionById=sessions.findAllByInstitutionId(institution).stream().collect(java.util.stream.Collectors.toMap(TeachingSession::getId,row->row));Map<UUID,CourseOffering> offeringById=offerings.findAllByInstitutionId(institution).stream().collect(java.util.stream.Collectors.toMap(CourseOffering::getId,row->row));return rows.stream().filter(correction->{AttendanceRecord record=recordById.get(correction.getAttendanceRecordId());TeachingSession session=record==null?null:sessionById.get(record.getTeachingSessionId());CourseOffering offering=session==null?null:offeringById.get(session.getOfferingId());return offering!=null&&accessible.contains(offering.getProgrammeId());}).map(this::correction).toList();}
    @Transactional
    public TeachingDtos.CorrectionResponse decideCorrection(UUID id,TeachingDtos.CorrectionDecision decision){
        UUID institution=TenantContext.requireInstitutionId();
        AttendanceCorrection row=corrections.findByIdAndInstitutionId(id,institution).orElseThrow(()->new IllegalArgumentException("Correction request not found"));
        AttendanceRecord correctionRecord = attendance.findByIdAndInstitutionId(row.getAttendanceRecordId(), institution)
            .orElseThrow(() -> new IllegalArgumentException("Attendance record not found"));
        TeachingSession correctionSession = sessions.findByIdAndInstitutionId(correctionRecord.getTeachingSessionId(), institution)
            .orElseThrow(() -> new IllegalArgumentException("Teaching session not found"));
        assertSessionScope(correctionSession, institution);
        UUID reviewer=actorId();
        if(decision.approved()){AttendanceRecord record=attendance.findByIdAndInstitutionId(row.getAttendanceRecordId(),institution).orElseThrow(()->new IllegalArgumentException("Attendance record not found"));record.setStatus(row.getRequestedStatus());row.approve(reviewer,decision.note().trim());}
        else row.reject(reviewer,decision.note().trim());
        audit.record(reviewer,decision.approved()?"APPROVE_CORRECTION":"REJECT_CORRECTION","ATTENDANCE_CORRECTION",id.toString(),"Attendance correction reviewed: "+decision.note().trim());return correction(row);
    }
    private TeachingDtos.RoomResponse room(Room r){return new TeachingDtos.RoomResponse(r.getId(),r.getCode(),r.getName(),r.getLocation(),r.getCapacity(),r.isActive());}
    private TeachingDtos.OfferingResponse offering(CourseOffering r){return new TeachingDtos.OfferingResponse(r.getId(),r.getCourseUnitId(),r.getAcademicPeriodId(),r.getProgrammeId(),r.getCohort(),r.getCapacity(),r.getAssignedStaffId(),r.isActive(),r.getCampusId());}
    private TeachingDtos.SessionResponse session(TeachingSession r){return new TeachingDtos.SessionResponse(r.getId(),r.getOfferingId(),r.getRoomId(),r.getLecturerId(),r.getSessionDate(),r.getStartsAt(),r.getEndsAt(),r.getSessionType(),r.getStatus());}
    private TeachingDtos.AttendanceResponse attendance(AttendanceRecord r){return new TeachingDtos.AttendanceResponse(r.getId(),r.getTeachingSessionId(),r.getStudentId(),r.getStatus());}
    private TeachingDtos.CorrectionResponse correction(AttendanceCorrection r){return new TeachingDtos.CorrectionResponse(r.getId(),r.getAttendanceRecordId(),r.getRequestedStatus(),r.getReason(),r.getStatus(),r.getReviewedBy(),r.getReviewedAt(),r.getReviewNote());}
    private Set<UUID> accessibleProgrammeIds() {
        if (scopeService == null) throw new IllegalStateException("Organisational scope service is unavailable");
        var scope = scopeService.currentScope();
        return scope.unrestricted() ? null : scope.accessibleProgrammes();
    }
    private void requireProgrammeScope(UUID programmeId) {
        if (scopeService == null) throw new IllegalStateException("Organisational scope service is unavailable");
        scopeService.assertCanAccessProgramme(programmeId);
    }
    private void requireInstitutionWideTimetableScope() {
        if (scopeService == null) throw new IllegalStateException("Organisational scope service is unavailable");
        if (!scopeService.currentScope().unrestricted()) {
            throw new AccessDeniedException("Room inventory changes require institution-wide timetable authority");
        }
    }
    private void assertSessionScope(TeachingSession session, UUID institutionId) {
        CourseOffering offering = offerings.findByIdAndInstitutionId(session.getOfferingId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Course offering not found"));
        requireProgrammeScope(offering.getProgrammeId());
    }
    private UUID actorId(){
        Object principal=SecurityContextHolder.getContext().getAuthentication()==null?null:SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if(principal instanceof TenantUserDetails user)return user.getUserId();
        throw new IllegalStateException("Authenticated attendance reviewer is required");
    }
}
