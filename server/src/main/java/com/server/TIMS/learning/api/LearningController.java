package com.server.TIMS.learning.api;

import com.server.TIMS.learning.application.LearningService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/learning")
public class LearningController {
    private final LearningService service;

    public LearningController(LearningService service) {
        this.service = service;
    }

    @GetMapping("/courses")
    @PreAuthorize("hasAuthority('learning:read')")
    public List<LearningDtos.CourseSpaceResponse> courseSpaces() {
        return service.courseSpaces();
    }

    @GetMapping("/resources")
    @PreAuthorize("hasAuthority('learning:read')")
    public List<LearningDtos.ResourceResponse> resources() {
        return service.resources();
    }

    @PostMapping("/resources")
    @PreAuthorize("hasAuthority('learning:write')")
    public LearningDtos.ResourceResponse createResource(@Valid @RequestBody LearningDtos.ResourceRequest request) {
        return service.createResource(request);
    }

    @PutMapping("/resources/{resourceId}")
    @PreAuthorize("hasAuthority('learning:write')")
    public LearningDtos.ResourceResponse updateResource(@PathVariable UUID resourceId,
        @Valid @RequestBody LearningDtos.ResourceRequest request) {
        return service.updateResource(resourceId, request);
    }

    @GetMapping("/assignments")
    @PreAuthorize("hasAuthority('learning:read')")
    public List<LearningDtos.AssignmentResponse> assignments() {
        return service.assignments();
    }

    @PostMapping("/assignments")
    @PreAuthorize("hasAuthority('learning:write')")
    public LearningDtos.AssignmentResponse createAssignment(
        @Valid @RequestBody LearningDtos.AssignmentRequest request) {
        return service.createAssignment(request);
    }

    @PutMapping("/assignments/{assignmentId}")
    @PreAuthorize("hasAuthority('learning:write')")
    public LearningDtos.AssignmentResponse updateAssignment(@PathVariable UUID assignmentId,
        @Valid @RequestBody LearningDtos.AssignmentRequest request) {
        return service.updateAssignment(assignmentId, request);
    }

    @GetMapping("/assignments/{assignmentId}/submissions")
    @PreAuthorize("hasAuthority('learning:grade')")
    public List<LearningDtos.SubmissionResponse> submissions(@PathVariable UUID assignmentId) {
        return service.submissions(assignmentId);
    }

    @PatchMapping("/submissions/{submissionId}/grade")
    @PreAuthorize("hasAuthority('learning:grade')")
    public LearningDtos.SubmissionResponse gradeSubmission(@PathVariable UUID submissionId,
        @Valid @RequestBody LearningDtos.GradeRequest request) {
        return service.gradeSubmission(submissionId, request);
    }

    @GetMapping("/student/courses")
    @PreAuthorize("hasAuthority('student:self:read')")
    public List<LearningDtos.CourseSpaceResponse> studentCourseSpaces() {
        return service.studentCourseSpaces();
    }

    @GetMapping("/student/resources")
    @PreAuthorize("hasAuthority('student:self:read')")
    public List<LearningDtos.ResourceResponse> studentResources() {
        return service.studentResources();
    }

    @GetMapping("/student/assignments")
    @PreAuthorize("hasAuthority('student:self:read')")
    public List<LearningDtos.StudentAssignmentResponse> studentAssignments() {
        return service.studentAssignments();
    }

    @PostMapping("/student/assignments/{assignmentId}/submission")
    @PreAuthorize("hasAuthority('student:self:learning:write')")
    public LearningDtos.StudentAssignmentResponse submitAssignment(@PathVariable UUID assignmentId,
        @Valid @RequestBody LearningDtos.SubmissionRequest request) {
        return service.submitAssignment(assignmentId, request);
    }
}
