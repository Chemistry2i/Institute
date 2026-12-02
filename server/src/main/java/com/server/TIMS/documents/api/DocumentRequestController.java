package com.server.TIMS.documents.api;

import com.server.TIMS.documents.application.DocumentRequestService;
import com.server.TIMS.documents.domain.DocumentRequestStatus;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/documents/requests")
public class DocumentRequestController {
    private final DocumentRequestService service;

    public DocumentRequestController(DocumentRequestService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('documents:read')")
    public Page<DocumentRequestDtos.Response> reviewQueue(
        @RequestParam(required = false) DocumentRequestStatus status, Pageable pageable) {
        return service.reviewQueue(status, pageable);
    }

    @PostMapping("/{id}/decision")
    @PreAuthorize("hasAuthority('documents:write')")
    public DocumentRequestDtos.Response decide(@PathVariable UUID id,
                                               @Valid @RequestBody DocumentRequestDtos.DecisionRequest request) {
        return service.decide(id, request);
    }
}
