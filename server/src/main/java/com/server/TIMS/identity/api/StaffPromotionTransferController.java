package com.server.TIMS.identity.api;

import com.server.TIMS.identity.application.StaffPromotionTransferService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/identity/staff/promotion-transfers")
public class StaffPromotionTransferController {
    private static final String WRITE = "hasAnyAuthority('staff:write', 'administration:manage')";
    private final StaffPromotionTransferService service;

    public StaffPromotionTransferController(StaffPromotionTransferService service) { this.service = service; }

    @GetMapping @PreAuthorize("hasAuthority('staff:read')")
    public List<StaffPromotionTransferService.Response> list(@RequestParam(required = false) String status) {
        return service.list(status);
    }

    @PostMapping @PreAuthorize(WRITE)
    public StaffPromotionTransferService.Response create(@Valid @RequestBody StaffPromotionTransferService.CreateRequest request) {
        return service.create(request);
    }

    @PostMapping("/{id}/endorse") @PreAuthorize(WRITE)
    public StaffPromotionTransferService.Response endorse(@PathVariable UUID id) { return service.endorse(id); }

    @PostMapping("/{id}/approve") @PreAuthorize(WRITE)
    public StaffPromotionTransferService.Response approve(@PathVariable UUID id) { return service.approve(id); }

    @PostMapping("/{id}/reject") @PreAuthorize(WRITE)
    public StaffPromotionTransferService.Response reject(@PathVariable UUID id,
                                                         @RequestBody(required = false) StaffPromotionTransferService.DecisionRequest request) {
        return service.reject(id, request);
    }

    @PostMapping("/{id}/implement") @PreAuthorize(WRITE)
    public StaffPromotionTransferService.Response implement(@PathVariable UUID id) { return service.implement(id); }
}
