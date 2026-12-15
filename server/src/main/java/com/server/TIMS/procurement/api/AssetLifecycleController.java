package com.server.TIMS.procurement.api;

import com.server.TIMS.procurement.application.AssetLifecycleService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/procurement/assets")
public class AssetLifecycleController {
    private final AssetLifecycleService service;

    public AssetLifecycleController(AssetLifecycleService service) {
        this.service = service;
    }

    @GetMapping("/{assetId}/qr-tag")
    @PreAuthorize("hasAuthority('procurement:assets')")
    public AssetLifecycleService.QrTagResponse qrTag(@PathVariable UUID assetId) {
        return service.qrTag(assetId);
    }

    @GetMapping(value = "/{assetId}/qr-tag.png", produces = MediaType.IMAGE_PNG_VALUE)
    @PreAuthorize("hasAuthority('procurement:assets')")
    public ResponseEntity<byte[]> qrTagPng(@PathVariable UUID assetId) {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(service.qrPng(assetId));
    }

    @GetMapping("/{assetId}/maintenance")
    @PreAuthorize("hasAuthority('procurement:assets')")
    public List<AssetLifecycleService.MaintenanceResponse> maintenance(@PathVariable UUID assetId) {
        return service.maintenance(assetId);
    }

    @PostMapping("/{assetId}/maintenance")
    @PreAuthorize("hasAuthority('procurement:assets')")
    public AssetLifecycleService.MaintenanceResponse scheduleMaintenance(@PathVariable UUID assetId,
        @Valid @RequestBody MaintenanceRequest request) {
        return service.scheduleMaintenance(assetId, new AssetLifecycleService.MaintenanceRequest(
            request.type(), request.description(), request.dueOn(), request.cost()));
    }

    @PostMapping("/maintenance/{maintenanceId}/complete")
    @PreAuthorize("hasAuthority('procurement:assets')")
    public AssetLifecycleService.MaintenanceResponse completeMaintenance(@PathVariable UUID maintenanceId,
        @Valid @RequestBody CompletionRequest request) {
        return service.completeMaintenance(maintenanceId,
            new AssetLifecycleService.CompletionRequest(request.completedOn(), request.actualCost()));
    }

    @PostMapping("/{assetId}/depreciation")
    @PreAuthorize("hasAnyAuthority('procurement:assets', 'finance:manage')")
    public AssetLifecycleService.DepreciationResponse depreciation(@PathVariable UUID assetId,
        @Valid @RequestBody DepreciationRequest request) {
        return service.calculateDepreciation(assetId,
            new AssetLifecycleService.DepreciationRequest(request.usefulLifeYears(),
                request.residualValue(), request.calculatedThrough()));
    }

    @PostMapping("/{assetId}/handover")
    @PreAuthorize("hasAuthority('procurement:assets')")
    public AssetLifecycleService.HandoverResponse handover(@PathVariable UUID assetId,
        @Valid @RequestBody HandoverRequest request) {
        return service.handover(assetId, new AssetLifecycleService.HandoverRequest(
            request.toAccountId(), request.reason()));
    }

    @PostMapping("/{assetId}/disposals")
    @PreAuthorize("hasAuthority('procurement:assets')")
    public AssetLifecycleService.DisposalResponse requestDisposal(@PathVariable UUID assetId,
        @Valid @RequestBody DisposalRequest request) {
        return service.requestDisposal(assetId, request.reason());
    }

    @PostMapping("/disposals/{disposalId}/decision")
    @PreAuthorize("hasAuthority('procurement:approve')")
    public AssetLifecycleService.DisposalResponse decideDisposal(@PathVariable UUID disposalId,
        @RequestParam boolean approved) {
        return service.decideDisposal(disposalId, approved);
    }

    @PostMapping("/{assetId}/assignments")
    @PreAuthorize("hasAuthority('procurement:assets')")
    public AssetLifecycleService.AssignmentResponse assignAsset(@PathVariable UUID assetId,
        @Valid @RequestBody AssignRequest request) {
        return service.assignAsset(assetId, new AssetLifecycleService.AssignRequest(request.custodianId(), request.departmentId()));
    }

    @PostMapping("/assignments/{assignmentId}/return")
    @PreAuthorize("hasAuthority('procurement:assets')")
    public AssetLifecycleService.AssignmentResponse returnAsset(@PathVariable UUID assignmentId) {
        return service.returnAsset(assignmentId);
    }

    @GetMapping("/assignments")
    @PreAuthorize("hasAuthority('procurement:assets')")
    public java.util.List<AssetLifecycleService.AssignmentResponse> assignments(
            @RequestParam(required = false) UUID assetId) {
        return service.assignments(assetId);
    }

    public record MaintenanceRequest(@NotBlank @Size(max = 30) String type,
        @NotBlank @Size(max = 1000) String description, @NotNull LocalDate dueOn,
        @DecimalMin("0.00") BigDecimal cost) {}
    public record CompletionRequest(@NotNull LocalDate completedOn,
        @DecimalMin("0.00") BigDecimal actualCost) {}
    public record DepreciationRequest(@jakarta.validation.constraints.Min(1) int usefulLifeYears,
        @DecimalMin("0.00") BigDecimal residualValue, LocalDate calculatedThrough) {}
    public record HandoverRequest(@NotNull UUID toAccountId, @NotBlank @Size(max = 500) String reason) {}
    public record DisposalRequest(@NotBlank @Size(max = 500) String reason) {}
    public record AssignRequest(@NotNull UUID custodianId, UUID departmentId) {}
}
