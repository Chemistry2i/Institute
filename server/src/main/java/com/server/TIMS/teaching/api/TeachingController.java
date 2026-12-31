package com.server.TIMS.teaching.api;

import com.server.TIMS.teaching.application.TeachingService;
import com.server.TIMS.teaching.application.TeachingAssignmentService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/teaching")
public class TeachingController {
    private final TeachingService service;
    private final TeachingAssignmentService assignments;
    public TeachingController(TeachingService service, TeachingAssignmentService assignments){
        this.service=service;this.assignments=assignments;
    }
    @GetMapping("/me/offerings") @PreAuthorize("hasAuthority('teaching:lecturer:self:read')")
    public List<TeachingDtos.OfferingResponse> myOfferings(){return assignments.myOfferings();}
    @GetMapping("/me/sessions") @PreAuthorize("hasAuthority('teaching:lecturer:self:read')")
    public List<TeachingAssignmentDtos.LecturerSessionResponse> mySessions(@RequestParam LocalDate date){return assignments.mySessions(date);}
    @GetMapping("/me/sessions/{id}/attendance") @PreAuthorize("hasAuthority('teaching:lecturer:self:read')")
    public List<TeachingDtos.AttendanceResponse> myAttendance(@PathVariable UUID id){return assignments.myAttendance(id);}
    @PostMapping("/me/sessions/{id}/attendance") @PreAuthorize("hasAuthority('teaching:lecturer:self:write')")
    public TeachingDtos.AttendanceResponse recordMyAttendance(@PathVariable UUID id,@Valid @RequestBody TeachingDtos.AttendanceRequest request){return assignments.recordMyAttendance(id,request);}
    @GetMapping("/rooms") @PreAuthorize("hasAuthority('timetabling:read')") public List<TeachingDtos.RoomResponse> rooms(){return service.rooms();}
    @PostMapping("/rooms") @PreAuthorize("hasAuthority('timetabling:write')") public TeachingDtos.RoomResponse createRoom(@Valid @RequestBody TeachingDtos.RoomRequest request){return service.createRoom(request);}
    @PostMapping("/rooms/bulk") @PreAuthorize("hasAuthority('timetabling:write')") public TeachingDtos.BulkRoomResponse createRoomsBulk(@Valid @RequestBody TeachingDtos.BulkRoomRequest request){return service.createRoomsBulk(request);}
    @GetMapping("/offerings") @PreAuthorize("hasAnyAuthority('timetabling:read', 'teaching:assignment:manage')") public List<TeachingDtos.OfferingResponse> offerings(@RequestParam UUID academicPeriodId){return service.offerings(academicPeriodId);}
    @PostMapping("/offerings") @PreAuthorize("hasAuthority('timetabling:write')") public TeachingDtos.OfferingResponse createOffering(@Valid @RequestBody TeachingDtos.OfferingRequest request){return service.createOffering(request);}
    @GetMapping("/sessions") @PreAuthorize("hasAnyAuthority('timetabling:read', 'teaching:scope:read')") public List<TeachingDtos.SessionResponse> sessions(@RequestParam LocalDate date){return service.sessions(date);}
    @PostMapping("/sessions") @PreAuthorize("hasAuthority('timetabling:write')") public TeachingDtos.SessionResponse createSession(@Valid @RequestBody TeachingDtos.SessionRequest request){return service.createSession(request);}
    @PostMapping("/timetable/solve")
    @PreAuthorize("hasAuthority('timetabling:write')")
    public java.util.Map<String,Object> solveTimetable(@RequestParam UUID academicPeriodId,
                                                       @RequestParam LocalDate date,
                                                       @RequestParam java.time.LocalTime startsAt,
                                                       @RequestParam java.time.LocalTime endsAt,
                                                       @RequestParam(defaultValue = "LECTURE")
                                                           com.server.TIMS.teaching.domain.TeachingSessionType sessionType) {
        return service.solveTimetable(academicPeriodId, date, startsAt, endsAt, sessionType);
    }
    @GetMapping("/analytics/lecturer-workload") @PreAuthorize("hasAnyAuthority('timetabling:read', 'teaching:scope:read')")
    public List<TeachingDtos.LecturerWorkloadResponse> lecturerWorkload(@RequestParam UUID academicPeriodId){return service.lecturerWorkload(academicPeriodId);}
    @PutMapping("/analytics/lecturer-workload/contractual-target")
    @PreAuthorize("hasAuthority('timetabling:write')")
    public TeachingDtos.LecturerWorkloadResponse setContractualWorkload(
            @Valid @RequestBody TeachingDtos.ContractualWorkloadRequest request) {
        return service.setContractualWorkload(request);
    }
    @GetMapping("/analytics/room-utilization") @PreAuthorize("hasAuthority('timetabling:read')")
    public List<TeachingDtos.RoomUtilizationResponse> roomUtilization(@RequestParam UUID academicPeriodId){return service.roomUtilization(academicPeriodId);}
    @GetMapping("/sessions/{id}/attendance") @PreAuthorize("hasAuthority('attendance:read')") public List<TeachingDtos.AttendanceResponse> attendance(@PathVariable UUID id){return service.attendance(id);}
    @PostMapping("/sessions/{id}/attendance") @PreAuthorize("hasAuthority('attendance:write')") public TeachingDtos.AttendanceResponse recordAttendance(@PathVariable UUID id,@Valid @RequestBody TeachingDtos.AttendanceRequest request){return service.recordAttendance(id,request);}
    @GetMapping("/attendance/corrections") @PreAuthorize("hasAuthority('attendance:read')") public List<TeachingDtos.CorrectionResponse> corrections(){return service.corrections();}
    @PostMapping("/attendance/corrections") @PreAuthorize("hasAuthority('attendance:write')") public TeachingDtos.CorrectionResponse requestCorrection(@Valid @RequestBody TeachingDtos.CorrectionRequest request){return service.requestCorrection(request);}
    @PostMapping("/attendance/corrections/{id}/decision") @PreAuthorize("hasAuthority('attendance:write')") public TeachingDtos.CorrectionResponse decideCorrection(@PathVariable UUID id,@Valid @RequestBody TeachingDtos.CorrectionDecision request){return service.decideCorrection(id,request);}
}
