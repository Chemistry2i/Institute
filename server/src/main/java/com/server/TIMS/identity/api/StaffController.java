package com.server.TIMS.identity.api;

import com.server.TIMS.identity.application.StaffService;
import com.server.TIMS.identity.application.StaffImportService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/staff")
public class StaffController {
    private final StaffService staffService;
    private final StaffImportService importService;

    public StaffController(StaffService staffService, StaffImportService importService) {
        this.staffService = staffService;
        this.importService = importService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('staff:read')")
    public Page<StaffDtos.Response> search(@RequestParam(required = false) String query,
                                            @RequestParam(required = false) UUID academicUnitId,
                                            @RequestParam(required = false) String employmentType,
                                            @RequestParam(required = false) com.server.TIMS.identity.domain.StaffEmploymentStatus employmentStatus,
                                            @RequestParam(required = false) String roleName,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "25") int size,
                                            @RequestParam(defaultValue = "name") String sort,
                                            @RequestParam(defaultValue = "asc") String direction) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page must be non-negative and size must be between 1 and 100");
        }
        Sort.Direction sortDirection = switch (direction.toLowerCase(java.util.Locale.ROOT)) {
            case "asc" -> Sort.Direction.ASC;
            case "desc" -> Sort.Direction.DESC;
            default -> throw new IllegalArgumentException("Sort direction must be asc or desc");
        };
        Sort sortOrder = switch (sort) {
            case "name" -> Sort.by(sortDirection, "firstName", "lastName");
            case "email" -> Sort.by(sortDirection, "email");
            case "account" -> Sort.by(sortDirection, "active");
            default -> throw new IllegalArgumentException("Unsupported staff sort field");
        };
        return staffService.search(query, academicUnitId, employmentType, employmentStatus, roleName,
            PageRequest.of(page, size, sortOrder));
    }

    @GetMapping("/available-roles")
    @PreAuthorize("hasRole('SUPER_ADMINISTRATOR') or hasAnyAuthority('staff:read', 'staff:write', 'staff:manage', 'administration:manage')")
    public List<StaffDtos.AccessRoleOption> availableRoles() {
        return staffService.availableRoles();
    }

    @PostMapping("/imports/preview")
    @PreAuthorize("hasAuthority('staff:write')")
    public ResponseEntity<StaffImportDtos.BatchResponse> previewImport(
        @RequestParam("file") MultipartFile file, @RequestParam("idempotencyKey") String idempotencyKey) {
        return ResponseEntity.status(201).body(importService.preview(file, idempotencyKey));
    }

    @PostMapping("/imports/{batchId}/commit")
    @PreAuthorize("hasAuthority('staff:write')")
    public StaffImportDtos.BatchResponse commitImport(@PathVariable UUID batchId) {
        return importService.commit(batchId);
    }

    @PostMapping("/imports/{batchId}/retry")
    @PreAuthorize("hasAuthority('staff:write')")
    public StaffImportDtos.BatchResponse retryImport(@PathVariable UUID batchId) {
        return importService.commit(batchId);
    }

    @GetMapping("/imports")
    @PreAuthorize("hasAuthority('staff:read')")
    public List<StaffImportDtos.BatchSummaryResponse> staffImportBatches() {
        return importService.list();
    }

    @GetMapping("/imports/{batchId}")
    @PreAuthorize("hasAuthority('staff:read')")
    public StaffImportDtos.BatchResponse staffImportBatch(@PathVariable UUID batchId) {
        return importService.get(batchId);
    }

    @GetMapping(value = "/export.csv", produces = "text/csv")
    @PreAuthorize("hasAuthority('staff:read')")
    public ResponseEntity<byte[]> exportCsv(@RequestParam(required = false) String query,
                                            @RequestParam(required = false) UUID academicUnitId,
                                            @RequestParam(required = false) String employmentType,
                                            @RequestParam(required = false) com.server.TIMS.identity.domain.StaffEmploymentStatus employmentStatus,
                                            @RequestParam(required = false) String roleName) {
        byte[] content = staffService.exportCsv(query, academicUnitId, employmentType, employmentStatus, roleName)
            .getBytes(java.nio.charset.StandardCharsets.UTF_8);
        return ResponseEntity.ok()
            .contentType(new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8))
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"staff-directory.csv\"")
            .body(content);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('staff:write')")
    public StaffDtos.Response create(@Valid @RequestBody StaffDtos.CreateRequest request) {
        return staffService.create(request);
    }

    @PutMapping("/{accountId}")
    @PreAuthorize("hasAuthority('staff:write')")
    public StaffDtos.Response update(@PathVariable UUID accountId,
                                     @Valid @RequestBody StaffDtos.UpdateRequest request) {
        return staffService.update(accountId, request);
    }

    @PatchMapping("/{accountId}/status")
    @PreAuthorize("hasAuthority('staff:write')")
    public StaffDtos.Response changeStatus(@PathVariable UUID accountId,
                                           @Valid @RequestBody StaffDtos.AccountStatusRequest request) {
        return staffService.changeStatus(accountId, request);
    }

    @GetMapping("/{accountId}/status-history")
    @PreAuthorize("hasAuthority('staff:read')")
    public List<StaffDtos.HistoryResponse> statusHistory(@PathVariable UUID accountId) {
        return staffService.statusHistory(accountId);
    }
}
