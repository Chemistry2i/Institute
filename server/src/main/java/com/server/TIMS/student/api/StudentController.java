package com.server.TIMS.student.api;

import com.server.TIMS.student.application.StudentService;
import com.server.TIMS.student.domain.StudentStatus;
import com.server.TIMS.student.domain.StudentLifecycleStatus;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/students")
public class StudentController {
    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('student:write')")
    public StudentDtos.Response create(@Valid @RequestBody StudentDtos.CreateRequest request) {
        return studentService.create(request);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('student:read')")
    public Page<StudentDtos.Response> search(@RequestParam(required = false) String query,
                                             @RequestParam(required = false) StudentStatus status,
                                             @RequestParam(required = false) UUID programmeId,
                                             @RequestParam(required = false) UUID campusId,
                                             @RequestParam(required = false) Integer admissionYear,
                                             Pageable pageable) {
        if (pageable.getPageSize() > 100) {
            throw new IllegalArgumentException("Page size must not exceed 100");
        }
        return studentService.search(query, status, programmeId, campusId, admissionYear, pageable);
    }

    @GetMapping("/cursor")
    @PreAuthorize("hasAuthority('student:read')")
    public com.server.TIMS.common.api.CursorPageResponse<StudentDtos.Response> searchCursor(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) StudentStatus status,
            @RequestParam(required = false) UUID programmeId,
            @RequestParam(required = false) UUID campusId,
            @RequestParam(required = false) Integer admissionYear,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "25") int size) {
        return studentService.searchCursor(query, status, programmeId, campusId, admissionYear, cursor, size);
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAuthority('student:read')")
    public StudentDtos.OverviewResponse overview() {
        return studentService.overview();
    }

    @GetMapping("/me/profile")
    @PreAuthorize("hasAuthority('student:self:profile:read')")
    public StudentDtos.ProfileResponse ownProfile() {
        return studentService.ownProfile();
    }

    @PutMapping("/me/profile")
    @PreAuthorize("hasAuthority('student:self:profile:write')")
    public StudentDtos.ProfileResponse updateOwnProfile(
        @Valid @RequestBody StudentDtos.ProfileRequest request) {
        return studentService.updateOwnProfile(request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('student:write')")
    public StudentDtos.Response changeStatus(@PathVariable UUID id, @Valid @RequestBody StudentDtos.StatusRequest request) {
        return studentService.changeStatus(id, request.status(), request.reason());
    }

    @PatchMapping("/{id}/placement")
    @PreAuthorize("hasAuthority('student:write')")
    public StudentDtos.Response assignCampus(@PathVariable UUID id,
                                             @Valid @RequestBody StudentDtos.CampusPlacementRequest request) {
        return studentService.assignCampus(id, request.campusId());
    }

    @GetMapping("/{id}/account-candidates")
    @PreAuthorize("hasAuthority('student:account:link')")
    public java.util.List<StudentDtos.AccountCandidateResponse> accountCandidates(@PathVariable UUID id) {
        return studentService.accountCandidates(id);
    }

    @PatchMapping("/{id}/account")
    @PreAuthorize("hasAuthority('student:account:link')")
    public StudentDtos.AccountLinkResponse linkAccount(@PathVariable UUID id,
                                                       @Valid @RequestBody StudentDtos.AccountLinkRequest request) {
        return studentService.linkAccount(id, request);
    }

    @PostMapping("/{id}/account/unlink")
    @PreAuthorize("hasAuthority('student:account:link')")
    public StudentDtos.AccountLinkResponse unlinkAccount(@PathVariable UUID id,
                                                         @Valid @RequestBody StudentDtos.AccountUnlinkRequest request) {
        return studentService.unlinkAccount(id, request);
    }

    @GetMapping("/{id}/profile")
    @PreAuthorize("hasAuthority('student:read')")
    public StudentDtos.ProfileResponse profile(@PathVariable UUID id) {
        return studentService.profile(id);
    }

    @PutMapping("/{id}/profile")
    @PreAuthorize("hasAuthority('student:write')")
    public StudentDtos.ProfileResponse updateProfile(@PathVariable UUID id,
                                                     @Valid @RequestBody StudentDtos.ProfileRequest request) {
        return studentService.updateProfile(id, request);
    }

    @GetMapping("/{id}/status-history")
    @PreAuthorize("hasAuthority('student:read')")
    public java.util.List<StudentDtos.StatusHistoryResponse> statusHistory(@PathVariable UUID id) {
        return studentService.statusHistory(id);
    }

    @GetMapping("/lifecycle-requests")
    @PreAuthorize("hasAuthority('student:read')")
    public java.util.List<StudentDtos.LifecycleResponse> lifecycleRequests(
        @RequestParam(required = false) StudentLifecycleStatus status) {
        return studentService.lifecycleRequests(status);
    }

    @PostMapping("/lifecycle-requests")
    @PreAuthorize("hasAuthority('student:write')")
    public StudentDtos.LifecycleResponse createLifecycleRequest(
        @Valid @RequestBody StudentDtos.LifecycleCreateRequest request) {
        return studentService.createLifecycleRequest(request);
    }

    @PostMapping("/lifecycle-requests/{id}/decision")
    @PreAuthorize("hasAuthority('student:lifecycle:approve')")
    public StudentDtos.LifecycleResponse decideLifecycleRequest(
        @PathVariable UUID id, @Valid @RequestBody StudentDtos.LifecycleDecisionRequest request) {
        return studentService.decideLifecycleRequest(id, request.approved(), request.decisionNote());
    }
}
