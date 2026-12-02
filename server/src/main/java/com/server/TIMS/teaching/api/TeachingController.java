package com.server.TIMS.teaching.api;

import com.server.TIMS.teaching.application.TeachingService;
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
    public TeachingController(TeachingService service){this.service=service;}
    @GetMapping("/rooms") @PreAuthorize("hasAuthority('timetabling:read')") public List<TeachingDtos.RoomResponse> rooms(){return service.rooms();}
    @PostMapping("/rooms") @PreAuthorize("hasAuthority('timetabling:write')") public TeachingDtos.RoomResponse createRoom(@Valid @RequestBody TeachingDtos.RoomRequest request){return service.createRoom(request);}
    @GetMapping("/offerings") @PreAuthorize("hasAuthority('timetabling:read')") public List<TeachingDtos.OfferingResponse> offerings(@RequestParam UUID academicPeriodId){return service.offerings(academicPeriodId);}
    @PostMapping("/offerings") @PreAuthorize("hasAuthority('timetabling:write')") public TeachingDtos.OfferingResponse createOffering(@Valid @RequestBody TeachingDtos.OfferingRequest request){return service.createOffering(request);}
    @GetMapping("/sessions") @PreAuthorize("hasAuthority('timetabling:read')") public List<TeachingDtos.SessionResponse> sessions(@RequestParam LocalDate date){return service.sessions(date);}
    @PostMapping("/sessions") @PreAuthorize("hasAuthority('timetabling:write')") public TeachingDtos.SessionResponse createSession(@Valid @RequestBody TeachingDtos.SessionRequest request){return service.createSession(request);}
    @GetMapping("/sessions/{id}/attendance") @PreAuthorize("hasAuthority('attendance:read')") public List<TeachingDtos.AttendanceResponse> attendance(@PathVariable UUID id){return service.attendance(id);}
    @PostMapping("/sessions/{id}/attendance") @PreAuthorize("hasAuthority('attendance:write')") public TeachingDtos.AttendanceResponse recordAttendance(@PathVariable UUID id,@Valid @RequestBody TeachingDtos.AttendanceRequest request){return service.recordAttendance(id,request);}
    @GetMapping("/attendance/corrections") @PreAuthorize("hasAuthority('attendance:read')") public List<TeachingDtos.CorrectionResponse> corrections(){return service.corrections();}
    @PostMapping("/attendance/corrections") @PreAuthorize("hasAuthority('attendance:write')") public TeachingDtos.CorrectionResponse requestCorrection(@Valid @RequestBody TeachingDtos.CorrectionRequest request){return service.requestCorrection(request);}
    @PostMapping("/attendance/corrections/{id}/decision") @PreAuthorize("hasAuthority('attendance:write')") public TeachingDtos.CorrectionResponse decideCorrection(@PathVariable UUID id,@Valid @RequestBody TeachingDtos.CorrectionDecision request){return service.decideCorrection(id,request);}
}
