package com.server.TIMS.identity.api;

import com.server.TIMS.identity.application.StaffHrService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/staff")
public class StaffHrController {
    private final StaffHrService service;

    public StaffHrController(StaffHrService service) {
        this.service = service;
    }

    @GetMapping("/{accountId}/detail")
    @PreAuthorize("hasAuthority('staff:read')")
    public StaffDtos.DetailResponse detail(@PathVariable UUID accountId) {
        return service.detail(accountId);
    }

    @GetMapping("/leadership-campuses")
    @PreAuthorize("hasAuthority('staff:write')")
    public List<StaffLeadershipDtos.CampusOption> leadershipCampuses() {
        return service.leadershipCampuses();
    }

    @PostMapping("/{accountId}/leadership-appointments")
    @PreAuthorize("hasAuthority('staff:write')")
    public StaffLeadershipDtos.Response appoint(@PathVariable UUID accountId,
        @Valid @RequestBody StaffLeadershipDtos.CreateRequest request) {
        return service.appoint(accountId, request);
    }

    @PatchMapping("/{accountId}/leadership-appointments/{appointmentId}/end")
    @PreAuthorize("hasAuthority('staff:write')")
    public StaffLeadershipDtos.Response endAppointment(@PathVariable UUID accountId,
        @PathVariable UUID appointmentId, @Valid @RequestBody StaffLeadershipDtos.EndRequest request) {
        return service.endAppointment(accountId, appointmentId, request);
    }

    @PostMapping("/{accountId}/contracts")
    @PreAuthorize("hasAuthority('staff:write')")
    public StaffDtos.ContractResponse addContract(@PathVariable UUID accountId,
        @Valid @RequestBody StaffDtos.ContractRequest request) {
        return service.addContract(accountId, request);
    }

    @PatchMapping("/contracts/{contractId}/close")
    @PreAuthorize("hasAuthority('staff:write')")
    public StaffDtos.ContractResponse closeContract(@PathVariable UUID contractId) {
        return service.closeContract(contractId);
    }

    @PostMapping("/{accountId}/qualifications")
    @PreAuthorize("hasAuthority('staff:write')")
    public StaffDtos.QualificationResponse addQualification(@PathVariable UUID accountId,
        @Valid @RequestBody StaffDtos.QualificationRequest request) {
        return service.addQualification(accountId, request);
    }

    @PutMapping("/{accountId}/qualifications/{qualificationId}")
    @PreAuthorize("hasAuthority('staff:write')")
    public StaffDtos.QualificationResponse updateQualification(@PathVariable UUID accountId,
        @PathVariable UUID qualificationId, @Valid @RequestBody StaffDtos.QualificationRequest request) {
        return service.updateQualification(accountId, qualificationId, request);
    }

    @PatchMapping("/qualifications/{qualificationId}/decision")
    @PreAuthorize("hasAuthority('staff:write')")
    public StaffDtos.QualificationResponse decideQualification(@PathVariable UUID qualificationId,
        @Valid @RequestBody StaffDtos.QualificationDecisionRequest request) {
        return service.decideQualification(qualificationId, request);
    }

    @PutMapping("/{accountId}/leave-balance")
    @PreAuthorize("hasAuthority('staff:write')")
    public StaffDtos.LeaveBalanceResponse setLeaveBalance(@PathVariable UUID accountId,
        @Valid @RequestBody StaffDtos.LeaveBalanceRequest request) {
        return service.setLeaveBalance(accountId, request);
    }

    @PostMapping("/{accountId}/leave-requests")
    @PreAuthorize("hasAuthority('staff:write')")
    public StaffDtos.LeaveRequestResponse createLeaveRequest(@PathVariable UUID accountId,
        @Valid @RequestBody StaffDtos.LeaveRequestCreate request) {
        return service.createLeaveRequest(accountId, request);
    }

    @GetMapping("/leave-requests/pending")
    @PreAuthorize("hasAnyAuthority('staff:read', 'approval:act')")
    public List<StaffDtos.LeaveRequestResponse> pendingLeaveRequests() {
        return service.pendingLeaveRequests();
    }

    @PatchMapping("/leave-requests/{requestId}/decision")
    @PreAuthorize("hasAnyAuthority('staff:write', 'approval:act')")
    public StaffDtos.LeaveRequestResponse decideLeaveRequest(@PathVariable UUID requestId,
        @Valid @RequestBody StaffDtos.LeaveDecisionRequest request) {
        return service.decideLeaveRequest(requestId, request);
    }

    @PostMapping("/{accountId}/workloads")
    @PreAuthorize("hasAuthority('staff:write')")
    public StaffDtos.WorkloadResponse addWorkload(@PathVariable UUID accountId,
        @Valid @RequestBody StaffDtos.WorkloadRequest request) {
        return service.addWorkload(accountId, request);
    }

    @DeleteMapping("/workloads/{assignmentId}")
    @PreAuthorize("hasAuthority('staff:write')")
    public StaffDtos.WorkloadResponse endWorkload(@PathVariable UUID assignmentId) {
        return service.endWorkload(assignmentId);
    }

    @PostMapping("/{accountId}/invitation/resend")
    @PreAuthorize("hasAuthority('staff:write')")
    public void resendInvitation(@PathVariable UUID accountId) {
        service.resendInvitation(accountId);
    }
}
