package com.server.TIMS.teaching.api;

import com.server.TIMS.teaching.application.TutorFollowUpService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/teaching/me/tutor-followups")
public class TutorFollowUpController {
    private final TutorFollowUpService followUps;

    public TutorFollowUpController(TutorFollowUpService followUps) {
        this.followUps = followUps;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('teaching:tutor:self:read')")
    public List<TutorFollowUpDtos.Response> myFollowUps() {
        return followUps.myFollowUps();
    }

    @GetMapping("/attendance")
    @PreAuthorize("hasAuthority('teaching:tutor:self:read')")
    public List<TutorFollowUpDtos.AttendanceResponse> myAttendance() {
        return followUps.myAttendance();
    }

    @PostMapping
    @PreAuthorize("hasAuthority('teaching:tutor:self:write')")
    public TutorFollowUpDtos.Response create(@Valid @RequestBody TutorFollowUpDtos.CreateRequest request) {
        return followUps.create(request);
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('teaching:tutor:self:write')")
    public TutorFollowUpDtos.Response complete(
        @PathVariable UUID id, @Valid @RequestBody TutorFollowUpDtos.CompleteRequest request) {
        return followUps.complete(id, request);
    }
}
