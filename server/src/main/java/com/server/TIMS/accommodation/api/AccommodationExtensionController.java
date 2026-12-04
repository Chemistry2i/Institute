package com.server.TIMS.accommodation.api;

import com.server.TIMS.accommodation.application.AccommodationExtensionService;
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
@RequestMapping("/accommodation/allocations/{allocationId}/inventory")
public class AccommodationExtensionController {
    private final AccommodationExtensionService service;

    public AccommodationExtensionController(AccommodationExtensionService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('accommodation:manage')")
    public AccommodationExtensionDtos.InspectionResponse inspect(@PathVariable UUID allocationId,
        @Valid @RequestBody AccommodationExtensionDtos.InspectionRequest request) {
        return service.inspect(allocationId, request);
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('accommodation:read','accommodation:manage')")
    public List<AccommodationExtensionDtos.InspectionResponse> inspections(@PathVariable UUID allocationId) {
        return service.inspections(allocationId);
    }
}
