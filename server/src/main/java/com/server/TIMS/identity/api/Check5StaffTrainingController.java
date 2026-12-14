package com.server.TIMS.identity.api;

import com.server.TIMS.identity.application.Check5StaffTrainingService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/staff/training")
public class Check5StaffTrainingController {
    private final Check5StaffTrainingService service;

    public Check5StaffTrainingController(Check5StaffTrainingService service) {
        this.service = service;
    }

    @PostMapping("/{accountId}/requests")
    @PreAuthorize("hasAuthority('staff:write')")
    public StaffTrainingDtos.TrainingRequestResponse createRequest(@PathVariable UUID accountId,
            @Valid @RequestBody StaffTrainingDtos.TrainingRequestCreate request) {
        return service.createTrainingRequest(accountId, request);
    }

    @GetMapping("/{accountId}/requests")
    @PreAuthorize("hasAuthority('staff:read')")
    public List<StaffTrainingDtos.TrainingRequestResponse> listRequests(@PathVariable UUID accountId) {
        return service.listTrainingRequests(accountId);
    }

    @PatchMapping("/requests/{requestId}/decision")
    @PreAuthorize("hasAuthority('staff:write')")
    public StaffTrainingDtos.TrainingRequestResponse decideRequest(@PathVariable UUID requestId,
            @Valid @RequestBody StaffTrainingDtos.TrainingRequestDecision decision) {
        return service.decideTrainingRequest(requestId, decision);
    }

    @PostMapping("/{accountId}/records")
    @PreAuthorize("hasAuthority('staff:write')")
    public StaffTrainingDtos.TrainingRecordResponse createRecord(@PathVariable UUID accountId,
            @Valid @RequestBody StaffTrainingDtos.TrainingRecordCreate request) {
        return service.createTrainingRecord(accountId, request);
    }

    @PostMapping("/requests/{requestId}/records")
    @PreAuthorize("hasAuthority('staff:write')")
    public StaffTrainingDtos.TrainingRecordResponse createRecordFromRequest(@PathVariable UUID requestId,
            @Valid @RequestBody StaffTrainingDtos.TrainingRecordCreate request) {
        return service.createTrainingRecordFromRequest(requestId, request);
    }

    @GetMapping("/{accountId}/records")
    @PreAuthorize("hasAuthority('staff:read')")
    public List<StaffTrainingDtos.TrainingRecordResponse> listRecords(@PathVariable UUID accountId) {
        return service.listTrainingRecords(accountId);
    }
}
