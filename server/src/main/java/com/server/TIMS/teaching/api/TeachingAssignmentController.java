package com.server.TIMS.teaching.api;

import com.server.TIMS.teaching.application.TeachingAssignmentService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/teaching")
public class TeachingAssignmentController {
    private final TeachingAssignmentService assignments;

    public TeachingAssignmentController(TeachingAssignmentService assignments) {
        this.assignments = assignments;
    }

    @PatchMapping("/offerings/{id}/lecturer")
    @PreAuthorize("hasAnyAuthority('timetabling:write', 'teaching:assignment:manage')")
    public TeachingDtos.OfferingResponse assignLecturer(
        @PathVariable UUID id, @Valid @RequestBody TeachingAssignmentDtos.LecturerAssignmentRequest request) {
        return assignments.assignLecturer(id, request);
    }

    @GetMapping("/tutor-assignments")
    @PreAuthorize("hasAuthority('teaching:assignment:manage')")
    public List<TeachingAssignmentDtos.TutorAssignmentResponse> tutorAssignments() {
        return assignments.tutorAssignments();
    }

    @PostMapping("/tutor-assignments")
    @PreAuthorize("hasAuthority('teaching:assignment:manage')")
    public TeachingAssignmentDtos.TutorAssignmentResponse assignTutor(
        @Valid @RequestBody TeachingAssignmentDtos.TutorAssignmentRequest request) {
        return assignments.assignTutor(request);
    }

    @PostMapping("/tutor-assignments/{id}/revoke")
    @PreAuthorize("hasAuthority('teaching:assignment:manage')")
    public TeachingAssignmentDtos.TutorAssignmentResponse revokeTutorAssignment(
        @PathVariable UUID id, @Valid @RequestBody TeachingAssignmentDtos.RevokeRequest request) {
        return assignments.revokeTutorAssignment(id, request);
    }

    @GetMapping("/me/tutor-assignments")
    @PreAuthorize("hasAuthority('teaching:tutor:self:read')")
    public List<TeachingAssignmentDtos.TutorAssignmentResponse> myTutorAssignments() {
        return assignments.myTutorAssignments();
    }
}
