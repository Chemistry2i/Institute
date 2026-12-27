package com.server.TIMS.accommodation.api;

import com.server.TIMS.accommodation.application.AccommodationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/accommodation")
public class AccommodationController {
    private final AccommodationService service;

    public AccommodationController(AccommodationService service) {
        this.service = service;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAuthority('accommodation:read')")
    public AccommodationDtos.OverviewResponse overview() {
        return service.overview();
    }

    @GetMapping("/residences")
    @PreAuthorize("hasAuthority('accommodation:read')")
    public List<AccommodationDtos.ResidenceResponse> residences() {
        return service.residences();
    }

    @PostMapping("/residences")
    @PreAuthorize("hasAuthority('accommodation:write')")
    public AccommodationDtos.ResidenceResponse createResidence(
        @Valid @RequestBody AccommodationDtos.ResidenceRequest request) {
        return service.createResidence(request);
    }

    @PutMapping("/residences/{residenceId}")
    @PreAuthorize("hasAuthority('accommodation:write')")
    public AccommodationDtos.ResidenceResponse updateResidence(@PathVariable UUID residenceId,
        @Valid @RequestBody AccommodationDtos.ResidenceRequest request) {
        return service.updateResidence(residenceId, request);
    }

    @GetMapping("/rooms")
    @PreAuthorize("hasAuthority('accommodation:read')")
    public List<AccommodationDtos.RoomResponse> rooms() {
        return service.rooms();
    }

    @PostMapping("/rooms")
    @PreAuthorize("hasAuthority('accommodation:write')")
    public AccommodationDtos.RoomResponse createRoom(@Valid @RequestBody AccommodationDtos.RoomRequest request) {
        return service.createRoom(request);
    }

    @PostMapping("/rooms/bulk")
    @PreAuthorize("hasAuthority('accommodation:write')")
    public AccommodationDtos.BulkRoomResponse createRoomsBulk(
        @Valid @RequestBody AccommodationDtos.BulkRoomRequest request) {
        return service.createRoomsBulk(request);
    }

    @PutMapping("/rooms/{roomId}")
    @PreAuthorize("hasAuthority('accommodation:write')")
    public AccommodationDtos.RoomResponse updateRoom(@PathVariable UUID roomId,
        @Valid @RequestBody AccommodationDtos.RoomRequest request) {
        return service.updateRoom(roomId, request);
    }

    @GetMapping("/applications")
    @PreAuthorize("hasAuthority('accommodation:read')")
    public List<AccommodationDtos.ApplicationResponse> applications() {
        return service.applications();
    }

    @PostMapping("/applications")
    @PreAuthorize("hasAuthority('accommodation:write')")
    public AccommodationDtos.ApplicationResponse createApplication(
        @Valid @RequestBody AccommodationDtos.ApplicationRequest request) {
        return service.createApplication(request);
    }

    @PostMapping("/applications/{applicationId}/reject")
    @PreAuthorize("hasAuthority('accommodation:write')")
    public AccommodationDtos.ApplicationResponse rejectApplication(@PathVariable UUID applicationId,
        @Valid @RequestBody AccommodationDtos.DecisionRequest request) {
        return service.rejectApplication(applicationId, request);
    }

    @PostMapping("/applications/{applicationId}/allocation")
    @PreAuthorize("hasAuthority('accommodation:write')")
    public AccommodationDtos.AllocationResponse allocate(@PathVariable UUID applicationId,
        @Valid @RequestBody AccommodationDtos.AllocationRequest request) {
        return service.allocate(applicationId, request);
    }

    @GetMapping("/allocations")
    @PreAuthorize("hasAuthority('accommodation:read')")
    public List<AccommodationDtos.AllocationResponse> allocations() {
        return service.allocations();
    }

    @GetMapping("/allocations/{allocationId}/history")
    @PreAuthorize("hasAuthority('accommodation:read')")
    public List<AccommodationDtos.AllocationHistoryResponse> allocationHistory(@PathVariable UUID allocationId) {
        return service.allocationHistory(allocationId);
    }

    @GetMapping("/allocations/{allocationId}/invoice")
    @PreAuthorize("hasAuthority('accommodation:read') and hasAuthority('finance:read')")
    public AccommodationDtos.AllocationInvoiceResponse allocationInvoice(@PathVariable UUID allocationId) {
        return service.allocationInvoice(allocationId);
    }

    @PutMapping("/allocations/{allocationId}/invoice")
    @PreAuthorize("hasAuthority('accommodation:read') and hasAuthority('finance:read') and hasAuthority('finance:write')")
    public AccommodationDtos.AllocationInvoiceResponse linkAllocationInvoice(@PathVariable UUID allocationId,
        @Valid @RequestBody AccommodationDtos.LinkInvoiceRequest request) {
        return service.linkAllocationInvoice(allocationId, request.invoiceId());
    }

    @PatchMapping("/allocations/{allocationId}/check-in")
    @PreAuthorize("hasAuthority('accommodation:manage')")
    public AccommodationDtos.AllocationResponse checkIn(@PathVariable UUID allocationId) {
        return service.checkIn(allocationId);
    }

    @PatchMapping("/allocations/{allocationId}/check-out")
    @PreAuthorize("hasAuthority('accommodation:manage')")
    public AccommodationDtos.AllocationResponse checkOut(@PathVariable UUID allocationId) {
        return service.checkOut(allocationId);
    }

    @GetMapping("/maintenance")
    @PreAuthorize("hasAuthority('accommodation:read')")
    public List<AccommodationDtos.MaintenanceResponse> maintenanceRequests() {
        return service.maintenanceRequests();
    }

    @PostMapping("/maintenance")
    @PreAuthorize("hasAuthority('accommodation:write')")
    public AccommodationDtos.MaintenanceResponse createMaintenanceRequest(
        @Valid @RequestBody AccommodationDtos.MaintenanceRequest request) {
        return service.createMaintenanceRequest(request);
    }

    @PatchMapping("/maintenance/{requestId}/status")
    @PreAuthorize("hasAuthority('accommodation:write')")
    public AccommodationDtos.MaintenanceResponse updateMaintenanceStatus(@PathVariable UUID requestId,
        @Valid @RequestBody AccommodationDtos.MaintenanceStatusRequest request) {
        return service.updateMaintenanceStatus(requestId, request);
    }

    @GetMapping("/student/applications")
    @PreAuthorize("hasAuthority('student:self:read')")
    public List<AccommodationDtos.ApplicationResponse> studentApplications() {
        return service.studentApplications();
    }

    @GetMapping("/student/residences")
    @PreAuthorize("hasAuthority('student:self:read')")
    public List<AccommodationDtos.ResidenceResponse> studentResidences() {
        return service.studentResidences();
    }

    @GetMapping("/student/periods")
    @PreAuthorize("hasAuthority('student:self:read')")
    public List<AccommodationDtos.AcademicPeriodOption> studentPeriods() {
        return service.studentPeriods();
    }

    @PostMapping("/student/applications")
    @PreAuthorize("hasAuthority('student:self:accommodation:write')")
    public AccommodationDtos.ApplicationResponse createStudentApplication(
        @Valid @RequestBody AccommodationDtos.StudentApplicationRequest request) {
        return service.createStudentApplication(request);
    }

    @PostMapping("/student/applications/{applicationId}/withdraw")
    @PreAuthorize("hasAuthority('student:self:accommodation:write')")
    public ResponseEntity<Void> withdrawStudentApplication(@PathVariable UUID applicationId) {
        service.withdrawStudentApplication(applicationId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/student/allocations")
    @PreAuthorize("hasAuthority('student:self:read')")
    public List<AccommodationDtos.AllocationResponse> studentAllocations() {
        return service.studentAllocations();
    }
}
